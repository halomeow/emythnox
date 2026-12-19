/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package me.rerere.tts.live

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat as AndroidAudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import me.rerere.asr.calculateRmsAmplitude
import me.rerere.tts.controller.pcmToWav
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import okio.ByteString.Companion.toByteString
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.math.max

private const val TAG = "MossLiveController"
private const val IN_SAMPLE_RATE = 16000
private const val OUT_SAMPLE_RATE = 48000
private const val BYTES_PER_MS_OUT = OUT_SAMPLE_RATE * 2 / 1000   // 96 bytes / ms
private const val FRAMES_PER_MS_OUT = OUT_SAMPLE_RATE / 1000L      // 48 frames / ms

/**
 * MOSS-Live 实时对话（WebSocket）控制器。
 *
 * 协议要点（WSS /v1/realtime）：
 * - 握手：wss://api.mosi.cn/v1/realtime?model=moss-live-1.1，Authorization: Bearer <key>
 * - 连接后先发 attach_session；收到 session_attached 后配置 change_voice / session.update，
 *   session.updated 无 error 后发 mic_state 开启麦克风。
 * - 上行：16kHz 单声道 PCM S16LE 二进制帧；下行：48kHz 单声道 PCM S16LE 二进制帧。
 * - 每个二进制帧前有 response.audio.context 携带 run_id/turn_id/chunk_id；
 *   按顺序播放，每个片段播完回 playback.chunk.completed，整轮播完回 playback.completed。
 * - 收到 response.audio.stop 立即停止该轮播放、清空队列，并回 playback.stopped。
 */
class MossLiveController(
    private val context: Context,
    private val httpClient: OkHttpClient,
    private val apiKey: String,
    private val baseUrl: String,
    private val model: String,
    private val voiceId: String,
    private val instructions: String,
    private val replyLanguage: String = "zh",
    private val onStatus: (String) -> Unit,
    private val onAmplitude: (Float) -> Unit,
    private val onUserTranscript: (text: String, final: Boolean) -> Unit,
    private val onAssistantTranscript: (text: String, final: Boolean) -> Unit,
    private val onError: (String) -> Unit,
    private val onTurnCompleted: (userText: String, assistantText: String, wav: ByteArray?, durationMs: Long) -> Unit,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    @Volatile private var webSocket: WebSocket? = null
    @Volatile private var sessionId: String? = null
    @Volatile private var closing = false
    @Volatile private var micEnabled = false

    private var recJob: Job? = null
    private var playerJob: Job? = null
    @Volatile private var recorder: AudioRecord? = null
    @Volatile private var track: AudioTrack? = null

    private val playQueue = LinkedBlockingQueue<PcmChunk>()
    @Volatile private var currentChunk: PcmChunk? = null
    private val stopKeys = java.util.Collections.synchronizedSet(mutableSetOf<String>())

    // 当前轮次的文本与音频（用于同步到聊天页）
    private val turnAudio = ByteArrayOutputStream()
    private var turnAudioMs = 0L
    private var turnUserText = ""
    private var turnAssistantText = ""
    private var turnFinalized = false
    private var turnHasAudio = false
    private val audioDoneKeys = java.util.Collections.synchronizedSet(mutableSetOf<String>())

    private data class AudioContext(val runId: String, val turnId: String, val chunkId: String, val durationMs: Long)

    private data class PcmChunk(
        val runId: String,
        val turnId: String,
        val chunkId: String,
        val bytes: ByteArray,
        val durationMs: Long,
    ) {
        val runKey: String get() = runId + "|" + turnId
    }

    private fun wsUrl(): String {
        val origin = baseUrl.trimEnd('/')
            .replaceFirst("https://", "wss://")
            .replaceFirst("http://", "ws://")
            .replaceFirst("wss://", "wss://")
        val base = if (origin.endsWith("/v1")) origin else origin + "/v1"
        return base + "/realtime?model=" + model
    }

    fun connect() {
        closing = false
        emitStatus("connecting")
        val request = Request.Builder()
            .url(wsUrl())
            .addHeader("Authorization", "Bearer $apiKey")
            .build()
        webSocket = httpClient.newWebSocket(request, listener)
    }

    private val listener = object : WebSocketListener() {
        override fun onOpen(webSocket: WebSocket, response: Response) {
            Log.i(TAG, "connected ${wsUrl()}")
            webSocket.send(JSONObject().put("action", "attach_session").put("session_id", JSONObject.NULL).toString())
        }

        override fun onMessage(webSocket: WebSocket, text: String) {
            try {
                handleText(text)
            } catch (e: Exception) {
                Log.e(TAG, "handleText failed: $text", e)
            }
        }

        override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
            handleBinary(bytes.toByteArray())
        }

        override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
            webSocket.close(code, null)
        }

        override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
            Log.i(TAG, "ws closed code=$code reason=$reason")
            if (!closing) emitStatus("closed")
        }

        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
            Log.e(TAG, "ws failure: ${t.message}, code=${response?.code} body=${response?.message}", t)
            if (!closing) emitError(t.message ?: "实时连接失败")
        }
    }

    private fun handleText(text: String) {
        val json = JSONObject(text)
        val action = json.optString("action")
        val data = json.optJSONObject("data") ?: JSONObject()
        when (action) {
            "session_attached" -> {
                sessionId = data.optString("session_id")
                Log.i(TAG, "session_attached $sessionId")
                if (voiceId.isNotBlank()) {
                    sendJson(JSONObject().put("action", "change_voice").put("voice_name", voiceId))
                }
                val session = JSONObject().put("reply_language", replyLanguage)
                if (instructions.isNotBlank()) session.put("instructions", instructions)
                sendJson(JSONObject().put("action", "session.update").put("session", session))
            }

            "voice_changed", "voice_change" -> {
                Log.i(TAG, "voice_changed: ${data.optString("name")}")
            }

            "session.updated" -> {
                val err = data.optString("error")
                if (!err.isNullOrBlank()) {
                    Log.e(TAG, "session.updated error: $err")
                    emitError("会话配置失败: $err")
                } else {
                    emitStatus("listening")
                    setMicEnabled(true)
                }
            }

            "input.transcript.updated" -> {
                onUserTranscript(data.optString("text"), false)
            }

            "input.transcript.done" -> {
                turnUserText = data.optString("text")
                onUserTranscript(turnUserText, true)
            }

            "input.transcript.revised" -> {
                turnUserText = data.optString("text")
                onUserTranscript(turnUserText, true)
            }

            "output.transcript.updated" -> {
                turnAssistantText = data.optString("text")
                onAssistantTranscript(turnAssistantText, false)
            }

            "output.transcript.done" -> {
                turnAssistantText = data.optString("text")
                onAssistantTranscript(turnAssistantText, true)
            }

            "response.created" -> {
                turnAudio.reset()
                turnAudioMs = 0L
                turnAssistantText = ""
                turnFinalized = false
                turnHasAudio = false
                audioDoneKeys.clear()
                emitStatus("speaking")
            }

            "response.audio.context" -> {
                pendingContext = AudioContext(
                    runId = data.optString("run_id"),
                    turnId = data.optString("turn_id"),
                    chunkId = data.optString("chunk_id"),
                    durationMs = data.optLong("duration_ms", 0L),
                )
            }

            "response.audio.done" -> {
                val key = data.optString("run_id") + "|" + data.optString("turn_id")
                audioDoneKeys.add(key)
                if (!turnHasAudio) {
                    // 这轮没有音频，直接收尾
                    finalizeTurn(turnAssistantText.ifBlank { null })
                }
            }

            "response.audio.stop" -> {
                stopPlayback(data.optString("run_id"), data.optString("turn_id"))
            }

            "response.ended" -> {
                val status = data.optString("status")
                if (status == "aborted" && turnAssistantText.isBlank() && !turnHasAudio) {
                    // 尚未发声、无文本的被中止回复：丢弃空消息
                    turnFinalized = true
                } else if (!turnHasAudio) {
                    finalizeTurn(turnAssistantText.ifBlank { null })
                }
                emitStatus("idle")
            }

            "response.interrupted" -> {
                val heard = data.optString("text")
                val text = if (heard.isNotBlank()) heard else turnAssistantText
                finalizeTurn(text.ifBlank { null })
            }

            "session.paused", "session.resumed" -> {
                emitStatus(if (action == "session.resumed") "listening" else "idle")
            }

            "session.closed" -> {
                Log.i(TAG, "session.closed usage=${data.optString("usage")}")
                emitStatus("closed")
                webSocket?.close(1000, "closed")
            }

            "error", "session.error" -> {
                emitError(data.optString("message").ifBlank { data.optString("error").ifBlank { text.take(300) } })
            }

            else -> {
                val err = data.optString("error")
                if (err.isNotBlank()) emitError("$action: $err")
                else Log.d(TAG, "event ignored: $action")
            }
        }
    }

    @Volatile private var pendingContext: AudioContext? = null

    private fun handleBinary(bytes: ByteArray) {
        val ctx = pendingContext ?: return
        pendingContext = null
        if (bytes.isEmpty()) return
        val durationMs = if (ctx.durationMs > 0) ctx.durationMs else (bytes.size / BYTES_PER_MS_OUT).toLong()
        turnHasAudio = true
        playQueue.add(PcmChunk(ctx.runId, ctx.turnId, ctx.chunkId, bytes, durationMs))
    }

    private fun sendJson(obj: JSONObject) {
        webSocket?.send(obj.toString())
    }

    private fun emitStatus(status: String) {
        scope.launch { this@MossLiveController.onStatus.invoke(status) }
    }

    private fun emitError(msg: String) {
        scope.launch { this@MossLiveController.onError.invoke(msg) }
    }

    // ---- 麦克风 ----
    fun setMicEnabled(enabled: Boolean) {
        micEnabled = enabled
        sendJson(JSONObject().put("action", "mic_state").put("enabled", enabled))
        if (enabled) startRecorder() else stopRecorder()
    }

    @SuppressLint("MissingPermission")
    private fun startRecorder() {
        if (recJob?.isActive == true) return
        recJob = scope.launch(Dispatchers.IO) {
            val minBuf = AudioRecord.getMinBufferSize(IN_SAMPLE_RATE, AndroidAudioFormat.CHANNEL_IN_MONO, AndroidAudioFormat.ENCODING_PCM_16BIT)
            val bufSize = max(minBuf, 4096)
            val rec = try {
                AudioRecord(
                    MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                    IN_SAMPLE_RATE,
                    AndroidAudioFormat.CHANNEL_IN_MONO,
                    AndroidAudioFormat.ENCODING_PCM_16BIT,
                    bufSize * 2
                )
            } catch (e: Exception) {
                Log.e(TAG, "AudioRecord init failed", e)
                emitError("麦克风初始化失败: ${e.message}")
                return@launch
            }
            if (rec.state != AudioRecord.STATE_INITIALIZED) {
                rec.release()
                emitError("麦克风不可用")
                return@launch
            }
            recorder = rec
            try {
                rec.startRecording()
                val buffer = ByteArray(640) // 20ms @16k mono PCM16
                while (isActive && micEnabled) {
                    val read = rec.read(buffer, 0, buffer.size)
                    if (read > 0) {
                        val amp = calculateRmsAmplitude(buffer, read)
                        this@MossLiveController.onAmplitude(amp)
                        val ws = webSocket
                        if (ws != null && ws.queueSize() < 200_000) {
                            ws.send(buffer.copyOf(read).toByteString())
                        }
                    } else if (read < 0) {
                        break
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "AudioRecord loop failed", e)
            } finally {
                runCatching { rec.stop() }
                runCatching { rec.release() }
                if (recorder === rec) recorder = null
            }
        }
    }

    private fun stopRecorder() {
        recJob?.cancel()
        recJob = null
        recorder?.let { rec ->
            runCatching { rec.stop() }
            runCatching { rec.release() }
        }
        recorder = null
    }

    // ---- 播放 ----
    private fun ensureTrack(): AudioTrack {
        track?.let { if (it.state == AudioTrack.STATE_INITIALIZED) return it }
        val minBuf = AudioTrack.getMinBufferSize(OUT_SAMPLE_RATE, AndroidAudioFormat.CHANNEL_OUT_MONO, AndroidAudioFormat.ENCODING_PCM_16BIT)
        val bufSize = max(minBuf, OUT_SAMPLE_RATE * 2 / 10)
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
        val fmt = AndroidAudioFormat.Builder()
            .setSampleRate(OUT_SAMPLE_RATE)
            .setEncoding(AndroidAudioFormat.ENCODING_PCM_16BIT)
            .setChannelMask(AndroidAudioFormat.CHANNEL_OUT_MONO)
            .build()
        val t = AudioTrack(attrs, fmt, bufSize, AudioTrack.MODE_STREAM, AudioManager.AUDIO_SESSION_ID_GENERATE)
        t.play()
        track = t
        return t
    }

    private fun startPlayer() {
        if (playerJob?.isActive == true) return
        playerJob = scope.launch(Dispatchers.IO) {
            val t = ensureTrack()
            while (isActive) {
                val chunk = try {
                    playQueue.poll(100, TimeUnit.MILLISECONDS)
                } catch (e: InterruptedException) {
                    null
                }
                if (chunk == null) continue
                playChunk(t, chunk)
            }
        }
    }

    private suspend fun playChunk(t: AudioTrack, chunk: PcmChunk) {
        val key = chunk.runKey
        if (stopKeys.remove(key)) {
            return
        }
        currentChunk = chunk
        val baseHead = t.playbackHeadPosition.toLong()
        var written = 0
        var stopped = false
        val slice = BYTES_PER_MS_OUT * 20
        while (written < chunk.bytes.size) {
            if (stopKeys.remove(key)) {
                stopped = true
                break
            }
            val n = minOf(slice, chunk.bytes.size - written)
            val w = t.write(chunk.bytes, written, n, AudioTrack.WRITE_BLOCKING)
            if (w <= 0) break
            written += w
        }
        if (!stopped) {
            // 等待缓冲区里的最后一段真正播完
            while (!stopKeys.contains(key)) {
                val playedFrames = (t.playbackHeadPosition.toLong() - baseHead).coerceAtLeast(0L)
                if (playedFrames >= chunk.bytes.size / 2) break
                delay(5)
            }
            if (stopKeys.remove(key)) stopped = true
        }
        if (stopped) {
            val headMs = ((t.playbackHeadPosition.toLong() - baseHead).coerceAtLeast(0L) / FRAMES_PER_MS_OUT)
            val playedMs = headMs.coerceAtMost(chunk.durationMs)
            runCatching { t.pause(); t.flush(); t.play() }
            appendTurnAudio(chunk.bytes, (playedMs * BYTES_PER_MS_OUT).toInt().coerceAtMost(chunk.bytes.size))
            sendJson(
                JSONObject()
                    .put("action", "playback.stopped")
                    .put("run_id", chunk.runId)
                    .put("turn_id", chunk.turnId)
                    .put("played_audio_ms", playedMs)
            )
            currentChunk = null
            return
        }
        appendTurnAudio(chunk.bytes, chunk.bytes.size)
        sendJson(
            JSONObject()
                .put("action", "playback.chunk.completed")
                .put("run_id", chunk.runId)
                .put("turn_id", chunk.turnId)
                .put("chunk_id", chunk.chunkId)
        )
        currentChunk = null
        if (audioDoneKeys.contains(key) && !hasPendingForKey(key)) {
            sendJson(
                JSONObject()
                    .put("action", "playback.completed")
                    .put("run_id", chunk.runId)
                    .put("turn_id", chunk.turnId)
            )
            finalizeTurn(turnAssistantText.ifBlank { null })
        }
    }

    private fun hasPendingForKey(key: String): Boolean {
        val cur = currentChunk
        if (cur != null && cur.runKey == key) return true
        return playQueue.any { it.runKey == key }
    }

    private fun stopPlayback(runId: String, turnId: String) {
        val key = runId + "|" + turnId
        val it = playQueue.iterator()
        while (it.hasNext()) {
            val c = it.next()
            if (c.runKey == key) it.remove()
        }
        val cur = currentChunk
        if (cur != null && cur.runKey == key) {
            stopKeys.add(key)
        } else {
            sendJson(
                JSONObject()
                    .put("action", "playback.stopped")
                    .put("run_id", runId)
                    .put("turn_id", turnId)
                    .put("played_audio_ms", 0)
            )
        }
    }

    @Synchronized
    private fun appendTurnAudio(bytes: ByteArray, length: Int) {
        if (length <= 0) return
        val n = length.coerceAtMost(bytes.size)
        turnAudio.write(bytes, 0, n)
        turnAudioMs += n / BYTES_PER_MS_OUT
    }

    @Synchronized
    private fun finalizeTurn(finalText: String?) {
        if (turnFinalized) return
        turnFinalized = true
        val userText = turnUserText
        val assistantText = finalText ?: ""
        val wav: ByteArray? = if (turnAudio.size() > 0) {
            runCatching { pcmToWav(turnAudio.toByteArray(), OUT_SAMPLE_RATE) }.getOrNull()
        } else null
        val durationMs = turnAudioMs
        turnAudio.reset()
        turnAudioMs = 0L
        turnUserText = ""
        turnHasAudio = false
        scope.launch {
            onTurnCompleted(userText, assistantText, wav, durationMs)
        }
    }

    // ---- 关闭 ----
    fun close() {
        if (closing) return
        closing = true
        micEnabled = false
        stopRecorder()
        // 先尝试发 session.close 并等回执
        runCatching {
            if (webSocket != null) {
                sendJson(JSONObject().put("action", "session.close"))
            }
        }
        scope.launch {
            delay(1500)
            runCatching {
                playQueue.clear()
                currentChunk = null
                track?.let { t -> runCatching { t.pause(); t.flush(); t.release() } }
                track = null
                playerJob?.cancel()
                webSocket?.close(1000, "hangup")
                webSocket = null
            }
        }
    }

    fun dispose() {
        closing = true
        stopRecorder()
        playerJob?.cancel()
        track?.let { runCatching { it.release() } }
        track = null
        webSocket?.cancel()
        webSocket = null
        scope.cancel()
    }

    init {
        // 播放线程与连接并行；收到音频片段之前队列为空，poll 会等待
        startPlayer()
    }
}
