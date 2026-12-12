/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.data.music

import android.content.Context
import android.media.MediaPlayer
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "MusicPlayer"

/** 播放模式 */
enum class PlayMode {
    /** 顺序循环：播完一首接下一首，到最后回到第一首 */
    Sequence,

    /** 单曲循环 */
    Single,

    /** 随机 */
    Shuffle,
}

data class PlayerState(
    val currentSong: Song? = null,
    val playlistId: String = MusicLibrary.DEFAULT_ID,
    val isPlaying: Boolean = false,
    val positionMs: Int = 0,
    val durationMs: Int = 0,
    val mode: PlayMode = PlayMode.Sequence,
) {
    /** 0f..1f，duration 未知时返回 0 */
    val progress: Float
        get() = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
}

/**
 * 原生 MediaPlayer 播放器。
 *
 * 全 App 共用一个（Koin single）：音乐是全局的，页面来去不该中断播放。
 * 进度靠一个 200ms 的轮询协程推动——MediaPlayer 没有可用的进度回调，
 * 这是最省事且不与 UI 帧率耦合的做法。
 */
class MusicPlayer(
    private val context: Context,
    private val store: MusicStore,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    private var player: MediaPlayer? = null
    private var ticker: Job? = null

    /** 当前歌单的播放队列快照，切歌时用它算下一首 */
    private var queue: List<Song> = emptyList()

    init {
        // 恢复上次播放的歌（不自动播，避免一进 App 就出声）
        runCatching {
            val lib = store.load()
            val last = lib.findSong(lib.lastSongId)
            if (last != null) {
                _state.value = _state.value.copy(currentSong = last, playlistId = last.playlistId)
                refreshQueue(last.playlistId)
            }
        }.onFailure { Log.w(TAG, "restore last song failed", it) }
    }

    // ---------------- 队列 ----------------

    fun setPlaylist(playlistId: String) {
        _state.value = _state.value.copy(playlistId = playlistId)
        refreshQueue(playlistId)
    }

    private fun refreshQueue(playlistId: String) {
        queue = store.load().songsOf(playlistId)
    }

    /** 外部增删歌曲后让队列重新对齐 */
    fun reloadLibrary() {
        refreshQueue(_state.value.playlistId)
    }

    // ---------------- 播放控制 ----------------

    fun playSong(song: Song, restart: Boolean = false) {
        if (!restart && _state.value.currentSong?.id == song.id && player != null) {
            resume()
            return
        }
        val s = _state.value
        _state.value = s.copy(
            currentSong = song,
            playlistId = song.playlistId,
            positionMs = 0,
            durationMs = 0,
            isPlaying = false,
        )
        store.update { it.copy(lastSongId = song.id) }
        refreshQueue(song.playlistId)
        prepare(song)
    }

    private fun prepare(song: Song) {
        releasePlayer()
        runCatching {
            val mp = MediaPlayer().apply {
                setDataSource(song.path)
                setOnPreparedListener { p ->
                    _state.value = _state.value.copy(durationMs = p.duration, isPlaying = true)
                    p.start()
                    startTicker()
                }
                setOnCompletionListener { onTrackEnded() }
                setOnErrorListener { _, what, extra ->
                    Log.e(TAG, "MediaPlayer error what=$what extra=$extra on ${song.title}")
                    _state.value = _state.value.copy(isPlaying = false)
                    true
                }
                prepareAsync()
            }
            player = mp
        }.onFailure {
            Log.e(TAG, "prepare failed: ${song.path}", it)
            _state.value = _state.value.copy(isPlaying = false)
        }
    }

    fun toggle() {
        if (_state.value.isPlaying) pause() else resume()
    }

    fun pause() {
        runCatching { player?.takeIf { it.isPlaying }?.pause() }
        _state.value = _state.value.copy(isPlaying = false)
        stopTicker()
    }

    fun resume() {
        val current = _state.value.currentSong ?: return
        val mp = player
        if (mp == null) {
            prepare(current)
            return
        }
        runCatching { mp.start() }
        _state.value = _state.value.copy(isPlaying = true)
        startTicker()
    }

    fun seekTo(ms: Int) {
        val mp = player ?: return
        val target = ms.coerceIn(0, _state.value.durationMs.coerceAtLeast(0))
        runCatching { mp.seekTo(target) }
        _state.value = _state.value.copy(positionMs = target)
    }

    fun next() {
        val current = _state.value.currentSong ?: return
        val list = queue.ifEmpty { store.load().songsOf(_state.value.playlistId) }
        if (list.isEmpty()) return
        val index = list.indexOfFirst { it.id == current.id }
        val target = when (_state.value.mode) {
            PlayMode.Shuffle -> list.random()
            else -> list[(if (index < 0) 0 else index + 1) % list.size]
        }
        playSong(target, restart = true)
    }

    fun previous() {
        val current = _state.value.currentSong ?: return
        val list = queue.ifEmpty { store.load().songsOf(_state.value.playlistId) }
        if (list.isEmpty()) return
        val index = list.indexOfFirst { it.id == current.id }
        val target = when (_state.value.mode) {
            PlayMode.Shuffle -> list.random()
            else -> list[(if (index <= 0) list.size - 1 else index - 1) % list.size]
        }
        playSong(target, restart = true)
    }

    fun cycleMode() {
        val next = when (_state.value.mode) {
            PlayMode.Sequence -> PlayMode.Single
            PlayMode.Single -> PlayMode.Shuffle
            PlayMode.Shuffle -> PlayMode.Sequence
        }
        _state.value = _state.value.copy(mode = next)
    }

    fun setMode(mode: PlayMode) {
        _state.value = _state.value.copy(mode = mode)
    }

    private fun onTrackEnded() {
        when (_state.value.mode) {
            PlayMode.Single -> {
                runCatching { player?.seekTo(0); player?.start() }
                _state.value = _state.value.copy(isPlaying = true, positionMs = 0)
                startTicker()
            }

            else -> next()
        }
    }

    // ---------------- 进度轮询 ----------------

    private fun startTicker() {
        stopTicker()
        ticker = scope.launch {
            while (true) {
                val mp = player ?: break
                val pos = runCatching { mp.currentPosition }.getOrDefault(0)
                val dur = runCatching { mp.duration }.getOrDefault(0)
                _state.value = _state.value.copy(
                    positionMs = pos.coerceAtLeast(0),
                    durationMs = if (dur > 0) dur else _state.value.durationMs,
                )
                delay(200)
            }
        }
    }

    private fun stopTicker() {
        ticker?.cancel()
        ticker = null
    }

    private fun releasePlayer() {
        stopTicker()
        runCatching {
            player?.reset()
            player?.release()
        }
        player = null
    }

    fun release() {
        releasePlayer()
        _state.value = _state.value.copy(isPlaying = false)
    }

    /** 切歌/删除后重新载入当前歌（路径可能变了） */
    suspend fun reloadCurrent() = withContext(Dispatchers.Main) {
        val current = _state.value.currentSong ?: return@withContext
        val fresh = store.load().findSong(current.id) ?: return@withContext
        if (fresh != current) {
            _state.value = _state.value.copy(currentSong = fresh)
            if (_state.value.isPlaying) prepare(fresh)
        }
    }
}