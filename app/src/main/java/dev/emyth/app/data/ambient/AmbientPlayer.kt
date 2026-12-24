/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.data.ambient

import android.content.Context
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import dev.emyth.app.data.service.AmbientService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 雾室：氛围声播放器。
 *
 * 播的是 assets 里的真实录音，用 ExoPlayer 单曲循环——它自带无缝重复，
 * 比 MediaPlayer 每圈一次"咔"要干净。
 *
 * 跟私语唱片（MusicPlayer，另一路 MediaPlayer）互不干扰：
 * 系统把两条音轨混在一起，所以"加一点氛围"是叠出来的，也可以一直是 0。
 */
class AmbientPlayer(private val context: Context) {

    data class AmbientState(
        val playing: Boolean = false,
        val recipeId: String = AmbientRecipes.ALL.first().id,
        /** 总音量，0..1 */
        val master: Float = 0.55f,
    )

    private val _state = MutableStateFlow(AmbientState())
    val state: StateFlow<AmbientState> = _state.asStateFlow()

    private var player: ExoPlayer? = null

    @Volatile private var duck: Float = 1f

    /** 用户想让氛围响着；被系统/别的应用停掉时用来判断该不该收拾 */
    private var wantPlaying = false

    // ---------------- 对外 ----------------

    fun currentRecipe(): AmbientRecipe = AmbientRecipes.byId(_state.value.recipeId)

    fun selectRecipe(recipeId: String) {
        val recipe = AmbientRecipes.byId(recipeId)
        if (recipe.id == _state.value.recipeId && player != null) return
        _state.value = _state.value.copy(recipeId = recipe.id)
        player?.let {
            it.setMediaItem(mediaItemOf(recipe))
            it.prepare()
            it.playWhenReady = wantPlaying
        }
    }

    fun setMaster(value: Float) {
        _state.value = _state.value.copy(master = value.coerceIn(0f, 1f))
        applyVolume()
    }

    /** 0.4f 一类小于 1 的数会让氛围给音乐让路；1f 恢复原样 */
    fun setDuck(scale: Float) {
        duck = scale.coerceIn(0.05f, 1f)
        applyVolume()
    }

    /** App 启动时把上次的样子灌进来，但不出声 */
    fun restore(recipeId: String, master: Float) {
        _state.value = _state.value.copy(
            recipeId = AmbientRecipes.byId(recipeId).id,
            master = master.coerceIn(0f, 1f),
        )
    }

    fun start() {
        wantPlaying = true
        val exo = ensurePlayer()
        // 只在真没准备好时 prepare；暂停后继续不要重来，否则每按一次都从头播
        if (exo.playbackState == Player.STATE_IDLE) {
            if (exo.mediaItemCount == 0) exo.setMediaItem(mediaItemOf(currentRecipe()))
            exo.prepare()
        }
        applyVolume()
        exo.playWhenReady = true
        exo.play()
        _state.value = _state.value.copy(playing = true)
        AmbientService.hold(context)
    }

    fun stop() {
        wantPlaying = false
        player?.pause()
        _state.value = _state.value.copy(playing = false)
        AmbientService.release(context)
    }

    fun toggle() {
        if (_state.value.playing) stop() else start()
    }

    fun release() {
        wantPlaying = false
        player?.release()
        player = null
        _state.value = _state.value.copy(playing = false)
    }

    // ---------------- 内部 ----------------

    private fun ensurePlayer(): ExoPlayer = player ?: ExoPlayer.Builder(context)
        .build()
        .apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                true,
            )
            // 单曲无限循环，ExoPlayer 的重复是无缝的
            repeatMode = Player.REPEAT_MODE_ONE
            addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    // 界面跟着真实状态走：抢走焦点/放完一圈时按钮不该还亮着"正在响"
                    _state.value = _state.value.copy(playing = isPlaying)
                }
            })
        }.also { player = it }

    private fun applyVolume() {
        player?.volume = (_state.value.master * duck).coerceIn(0f, 1f)
    }

    private fun mediaItemOf(recipe: AmbientRecipe): MediaItem =
        MediaItem.fromUri("asset:///ambient/${recipe.asset}")
}
