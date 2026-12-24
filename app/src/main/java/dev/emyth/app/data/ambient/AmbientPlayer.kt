/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.data.ambient

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.tanh

/**
 * 雾室：氛围声播放器。
 *
 * 跟私语唱片（[dev.emyth.app.data.music.MusicPlayer]）是两条独立的音轨：
 * 音乐放歌走 MediaPlayer，这里走一根 AudioTrack，系统自己把两路混在一起。
 * 所以"加一点氛围"是加出来的，不是替换——氛围可以一直是 0，什么都不响。
 */
class AmbientPlayer(private val context: Context) {

    data class AmbientState(
        val playing: Boolean = false,
        val recipeId: String = AmbientRecipes.ALL.first().id,
        /** 每层的用户权重，0..1 */
        val gains: Map<String, Float> = emptyMap(),
        /** 总音量，0..1 */
        val master: Float = 0.55f,
    )

    private val _state = MutableStateFlow(AmbientState())
    val state: StateFlow<AmbientState> = _state.asStateFlow()

    private var track: AudioTrack? = null
    private var worker: Thread? = null

    @Volatile private var running = false
    @Volatile private var master: Float = 0.55f
    /** 放歌时把氛围整体压一点，别跟人声抢耳朵；1f = 不让 */
    @Volatile private var duck: Float = 1f
    private var voices: List<AmbientVoice> = emptyList()

    private val audioManager: AudioManager? =
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        // 别的应用抢走焦点就先闭嘴，松开再回来；氛围不该跟音乐抢耳朵
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> setAudible(false)
            AudioManager.AUDIOFOCUS_GAIN -> if (_state.value.playing) setAudible(true)
        }
    }

    // ---------------- 对外 ----------------

    fun currentRecipe(): AmbientRecipe = AmbientRecipes.byId(_state.value.recipeId)

    /** 换一张唱片；正在响的话无缝换掉层组 */
    fun selectRecipe(recipeId: String, gains: Map<String, Float>? = null) {
        val recipe = AmbientRecipes.byId(recipeId)
        val merged = recipe.defaultGains.toMutableMap().apply {
            gains?.forEach { (k, v) -> if (containsKey(k)) this[k] = v.coerceIn(0f, 1f) }
        }
        _state.value = _state.value.copy(recipeId = recipe.id, gains = merged)
        if (_state.value.playing) restartEngine()
    }

    fun setLayerGain(layerId: String, gain: Float) {
        val v = gain.coerceIn(0f, 1f)
        _state.value = _state.value.copy(gains = _state.value.gains + (layerId to v))
        voices.firstOrNull { it.layerId == layerId }?.userGain = v
    }

    /** 0.4f 一类的小于 1 的数会让氛围让路；1f 恢复原样 */
    fun setDuck(scale: Float) {
        duck = scale.coerceIn(0.05f, 1f)
    }

    fun setMaster(value: Float) {
        master = value.coerceIn(0f, 1f)
        _state.value = _state.value.copy(master = master)
    }

    /** 把偏好灌进来（App 启动时恢复上次的样子，但不自动出声） */
    fun restore(recipeId: String, gains: Map<String, Float>, master: Float) {
        val recipe = AmbientRecipes.byId(recipeId)
        val merged = recipe.defaultGains.toMutableMap().apply {
            gains.forEach { (k, v) -> if (containsKey(k)) this[k] = v.coerceIn(0f, 1f) }
        }
        this.master = master.coerceIn(0f, 1f)
        _state.value = _state.value.copy(recipeId = recipe.id, gains = merged, master = this.master)
    }

    fun start() {
        if (_state.value.playing) return
        val ok = audioManager?.requestAudioFocus(
            focusListener,
            AudioManager.STREAM_MUSIC,
            AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK,
        ) != AudioManager.AUDIOFOCUS_REQUEST_FAILED
        if (!ok) Log.w(TAG, "audio focus refused")
        _state.value = _state.value.copy(playing = true)
        startEngine()
        // 息屏之后还要响，就得有条常驻通知把进程留住
        dev.emyth.app.data.service.AmbientService.hold(context)
    }

    fun stop() {
        if (!_state.value.playing && track == null) return
        _state.value = _state.value.copy(playing = false)
        stopEngine()
        audioManager?.abandonAudioFocus(focusListener)
        dev.emyth.app.data.service.AmbientService.release(context)
    }

    fun toggle() {
        if (_state.value.playing) stop() else start()
    }

    /** 释放资源（App 退出 / Koin 关闭时） */
    fun release() {
        stop()
        voices = emptyList()
    }

    // ---------------- 引擎 ----------------

    private fun startEngine() {
        stopEngine()
        val recipe = AmbientRecipes.byId(_state.value.recipeId)
        master = _state.value.master
        voices = recipe.layers.map { spec ->
            AmbientVoice(spec, SAMPLE_RATE).also { v ->
                v.layerId = spec.id
                v.userGain = (_state.value.gains[spec.id] ?: spec.gain).coerceIn(0f, 1f)
            }
        }
        running = true
        worker = Thread({ renderLoop() }, "ambient-fog").apply {
            priority = Thread.NORM_PRIORITY + 1
            start()
        }
    }

    private fun restartEngine() {
        val wasPlaying = _state.value.playing
        stopEngine()
        if (wasPlaying) startEngine()
    }

    private fun stopEngine() {
        running = false
        worker?.interrupt()
        worker = null
        track?.let {
            runCatching { it.pause(); it.flush(); it.stop() }
            runCatching { it.release() }
        }
        track = null
    }

    private fun setAudible(audible: Boolean) {
        if (!_state.value.playing) return
        if (audible) {
            track?.let { runCatching { it.play() } }
        } else {
            track?.let { runCatching { it.pause() } }
        }
    }

    private fun renderLoop() {
        val minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).let { if (it <= 0) SAMPLE_RATE / 10 else it }

        val at = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setBufferSizeInBytes(minBuf * 2)
                .build()
        }.getOrElse {
            Log.e(TAG, "AudioTrack unavailable", it)
            running = false
            return
        }
        track = at

        runCatching { at.play() }
        val block = ShortArray(BLOCK)
        val localVoices = voices
        while (running) {
            val m = master * duck
            for (i in 0 until BLOCK) {
                var mix = 0f
                for (v in localVoices) mix += v.next()
                // 多层的叠加不硬切，软限幅一下，免得噪声顶出削波
                val s = tanh(mix * m * 0.9f) * 0.9f
                block[i] = (s * Short.MAX_VALUE).toInt().coerceIn(-32768, 32767).toShort()
            }
            val written = runCatching { at.write(block, 0, BLOCK) }.getOrDefault(-1)
            if (written <= 0) {
                Log.w(TAG, "write failed: $written")
                break
            }
        }
        runCatching { at.stop() }
        runCatching { at.release() }
        if (track === at) track = null
    }

    companion object {
        private const val TAG = "AmbientPlayer"
        private const val SAMPLE_RATE = 44100
        private const val BLOCK = 1024
    }
}
