/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.data.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import dev.emyth.app.R
import dev.emyth.app.XINCHAO_KEEPALIVE_NOTIFICATION_CHANNEL_ID
import dev.emyth.app.data.datastore.SettingsStore
import dev.emyth.app.data.xinchao.XinchaoClient
import org.koin.core.context.GlobalContext

private const val TAG = "XinchaoKeepAlive"

/**
 * 心潮守护：只做三件事，全在手机本地。
 *
 * 1. 每 30 秒摸一次 `/health`，知道它还在不在。
 * 2. 在的时候每 12 分钟替它按一次心跳——心潮的「此刻」三小时不刷新就作废，
 *    心跳能让它一直算「在场」。
 * 3. 连续三次摸不到，提醒一次（半小时最多一次），并且如果用户给了拉起命令，
 *    每 5 分钟最多尝试执行一次。
 *
 * 它不猜、不解释、不改状态：心潮该怎么活，设置里那条命令说了算。
 */
class XinchaoKeepAliveService : Service() {

    companion object {
        const val NOTIFICATION_ID = 20012
        private const val DOWN_NOTIFICATION_ID = 20013
        private const val CHECK_INTERVAL_MS = 30_000L
        private const val HEARTBEAT_INTERVAL_MS = 12 * 60_000L
        private const val RESTART_COOLDOWN_MS = 5 * 60_000L
        private const val NOTIFY_COOLDOWN_MS = 30 * 60_000L
        private const val FAILS_BEFORE_ALARM = 3

        const val ACTION_START = "dev.emyth.app.xinchao.keepalive.START"
        const val ACTION_STOP = "dev.emyth.app.xinchao.keepalive.STOP"

        fun start(context: Context) {
            val intent = Intent(context, XinchaoKeepAliveService::class.java).apply {
                action = ACTION_START
            }
            runCatching { context.startForegroundService(intent) }
                .onFailure { Log.w(TAG, "start failed", it) }
        }

        fun stop(context: Context) {
            runCatching {
                context.startService(
                    Intent(context, XinchaoKeepAliveService::class.java).apply {
                        action = ACTION_STOP
                    }
                )
            }.onFailure { Log.w(TAG, "stop failed", it) }
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var loopJob: Job? = null

    private val settingsStore: SettingsStore by lazy { GlobalContext.get().get() }
    private val xinchaoClient: XinchaoClient by lazy { GlobalContext.get().get() }

    private var disabledHits = 0
    private var fails = 0
    private var lastHeartbeatAt = 0L
    private var lastRestartAt = 0L
    private var lastAlarmAt = 0L

    override fun onCreate() {
        super.onCreate()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                Log.i(TAG, "stop requested")
                runCatching { serviceScope.cancel() }
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
        }

        runCatching { startForegroundCompat() }
            .onFailure { Log.e(TAG, "startForeground failed", it) }
        if (loopJob?.isActive != true) loopJob = startLoop()
        return START_STICKY
    }

    override fun onDestroy() {
        loopJob?.cancel()
        loopJob = null
        runCatching { serviceScope.cancel() }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startLoop(): Job = serviceScope.launch {
        while (true) {
            val setting = runCatching { settingsStore.settingsFlow.first().xinchaoSetting }
                .getOrNull()

            // 开关刚被拨到「开」时，设置落盘和服务启动是有先后的：
            // 连续读到关闭才当真，免得刚起来就自己退了。
            if (setting == null || !setting.enabled || !setting.keepAlive) {
                disabledHits += 1
                if (disabledHits >= 3) {
                    Log.i(TAG, "keepAlive disabled, stopping")
                    runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
                    stopSelf()
                    return@launch
                }
                delay(5_000)
                continue
            }
            disabledHits = 0

            val alive = xinchaoClient.health()
            if (alive) {
                if (fails > 0) Log.i(TAG, "recovered after $fails failed checks")
                fails = 0
                val now = System.currentTimeMillis()
                if (now - lastHeartbeatAt >= HEARTBEAT_INTERVAL_MS) {
                    lastHeartbeatAt = now
                    xinchaoClient.heartbeat()
                }
            } else {
                fails += 1
                Log.w(TAG, "health check failed ($fails)")
                if (fails >= FAILS_BEFORE_ALARM) {
                    val now = System.currentTimeMillis()
                    if (now - lastAlarmAt >= NOTIFY_COOLDOWN_MS) {
                        lastAlarmAt = now
                        notifyDown()
                    }
                    if (setting.keepAliveCommand.isNotBlank() && now - lastRestartAt >= RESTART_COOLDOWN_MS) {
                        lastRestartAt = now
                        tryRestart(setting.keepAliveCommand)
                    }
                }
            }

            delay(CHECK_INTERVAL_MS)
        }
    }

    /** 拉起命令交给 sh 跑；本应用没有 root，能拉起来的方式由用户在命令里自己写（如 am / termux 脚本） */
    private fun tryRestart(command: String) {
        runCatching {
            Log.i(TAG, "trying restart: $command")
            val process = Runtime.getRuntime().exec(arrayOf("sh", "-c", command))
            process.waitFor()
        }.onFailure { Log.w(TAG, "restart command failed", it) }
    }

    private fun notifyDown() {
        val launchPendingIntent = PendingIntent.getActivity(
            this,
            0,
            packageManager.getLaunchIntentForPackage(packageName),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(this, XINCHAO_KEEPALIVE_NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.small_icon)
            .setContentTitle("心潮掉线了")
            .setContentText("连着几次都没摸到它，去设置里看一眼命令")
            .setContentIntent(launchPendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        runCatching {
            NotificationManagerCompat.from(this).notify(DOWN_NOTIFICATION_ID, notification)
        }.onFailure { Log.w(TAG, "notify failed", it) }
    }

    private fun startForegroundCompat() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                buildNotification(),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, buildNotification())
        }
    }

    private fun buildNotification(): Notification {
        val launchPendingIntent = PendingIntent.getActivity(
            this,
            0,
            packageManager.getLaunchIntentForPackage(packageName),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, XINCHAO_KEEPALIVE_NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.small_icon)
            .setContentTitle("守着心潮")
            .setContentText("每 30 秒摸一次，还替它续在场")
            .setContentIntent(launchPendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .build()
    }
}
