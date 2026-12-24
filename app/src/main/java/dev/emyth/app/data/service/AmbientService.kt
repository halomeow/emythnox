/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.data.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import dev.emyth.app.R
import dev.emyth.app.data.ambient.AmbientPlayer

/**
 * 雾室的前台服务：只干一件事——让那根 AudioTrack 在息屏后不被系统收走。
 *
 * 声音本身不在这里，播放器是 Koin 里的单例（[AmbientPlayer]），
 * 所以页面、工具、通知栏拧的是同一个旋钮。
 */
class AmbientService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        NotificationManagerCompat.from(this).createNotificationChannel(channel())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val player = runCatching {
            org.koin.java.KoinJavaComponent.getKoin().get<AmbientPlayer>()
        }.getOrNull()
        val recipe = player?.currentRecipe()?.name ?: "雾室"
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.small_icon)
            .setContentTitle("雾室 · $recipe")
            .setContentText(if (player?.state?.value?.playing == true) "氛围声在响" else "等着开始")
            .setContentIntent(
                android.app.PendingIntent.getActivity(
                    this,
                    0,
                    packageManager.getLaunchIntentForPackage(packageName),
                    android.app.PendingIntent.FLAG_IMMUTABLE or
                        android.app.PendingIntent.FLAG_UPDATE_CURRENT
                )
            )
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setShowWhen(false)
            .build()

        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notification,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            else 0
        )
        return START_NOT_STICKY
    }

    private fun channel(): NotificationChannelCompat =
        NotificationChannelCompat
            .Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_LOW)
            .setName("雾室")
            .setVibrationEnabled(false)
            .setShowBadge(false)
            .build()

    companion object {
        private const val CHANNEL_ID = "ambient_room"
        private const val NOTIFICATION_ID = 8891

        /** 开始响的时候把服务提起来 */
        fun hold(context: Context) {
            runCatching {
                ContextCompat.startForegroundService(
                    context,
                    Intent(context, AmbientService::class.java)
                )
            }
        }

        /** 停了就把服务撤掉，别在通知栏留一条静音 */
        fun release(context: Context) {
            runCatching {
                context.stopService(Intent(context, AmbientService::class.java))
            }
        }
    }
}
