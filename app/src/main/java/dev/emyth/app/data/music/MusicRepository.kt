/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.data.music

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import java.util.UUID

/**
 * 音乐库的业务入口（增删改查 + 排序），给页面和 AI 工具共用。
 *
 * 只做数据搬运，不碰播放；播放由 MusicPlayer 负责，两者共享同一个 MusicStore。
 */
class MusicRepository(
    private val store: MusicStore,
    private val player: MusicPlayer,
) {
    // ---------------- 权限 ----------------

    fun hasAudioPermission(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.READ_MEDIA_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }

    // ---------------- 歌单 ----------------

    fun playlists(): List<Playlist> = store.load().playlists.sortedBy { it.order }

    fun createPlaylist(name: String): Playlist {
        val existing = store.load().playlists
        val playlist = Playlist(
            id = "pl_" + UUID.randomUUID(),
            name = name.ifBlank { "未命名歌单" },
            order = (existing.maxOfOrNull { it.order } ?: 0) + 1,
            createdAt = System.currentTimeMillis(),
        )
        store.update { it.copy(playlists = it.playlists + playlist) }
        return playlist
    }

    fun renamePlaylist(id: String, name: String) {
        store.update { lib ->
            lib.copy(playlists = lib.playlists.map { if (it.id == id) it.copy(name = name) else it })
        }
        player.reloadLibrary()
    }

    fun deletePlaylist(id: String): Boolean {
        val lib = store.load()
        if (lib.playlists.size <= 1) return false
        lib.songsOf(id).forEach { store.deleteAudio(it.path) }
        store.update {
            it.copy(
                playlists = it.playlists.filterNot { p -> p.id == id },
                songs = it.songs.filterNot { s -> s.playlistId == id },
                lastSongId = it.lastSongId?.takeIf { sid -> it.findSong(sid)?.playlistId != id },
            )
        }
        player.reloadLibrary()
        return true
    }

    fun movePlaylist(from: Int, to: Int) {
        val list = playlists().toMutableList()
        if (from !in list.indices || to !in list.indices) return
        list.add(to, list.removeAt(from))
        store.update { lib ->
            lib.copy(playlists = list.mapIndexed { i, p -> p.copy(order = i) })
        }
    }

    // ---------------- 歌曲 ----------------

    fun songs(playlistId: String): List<Song> = store.load().songsOf(playlistId)

    fun importSong(uri: String, fileName: String?, playlistId: String): Song? {
        val path = store.importAudio(uri, fileName) ?: return null
        val existing = store.load().songsOf(playlistId)
        val song = Song(
            id = "sg_" + UUID.randomUUID(),
            title = (fileName ?: "未命名").substringBeforeLast('.').ifBlank { "未命名" },
            path = path,
            playlistId = playlistId,
            order = (existing.maxOfOrNull { it.order } ?: 0) + 1,
            addedAt = System.currentTimeMillis(),
        )
        store.update { it.copy(songs = it.songs + song) }
        player.reloadLibrary()
        return song
    }

    fun renameSong(id: String, title: String) {
        store.update { lib ->
            lib.copy(songs = lib.songs.map { if (it.id == id) it.copy(title = title) else it })
        }
        player.reloadLibrary()
    }

    fun deleteSong(id: String) {
        val lib = store.load()
        lib.findSong(id)?.let { store.deleteAudio(it.path) }
        store.update {
            it.copy(
                songs = it.songs.filterNot { s -> s.id == id },
                lastSongId = it.lastSongId?.takeIf { lid -> lid != id },
            )
        }
        player.reloadLibrary()
    }

    fun moveSong(playlistId: String, from: Int, to: Int) {
        val list = songs(playlistId).toMutableList()
        if (from !in list.indices || to !in list.indices) return
        list.add(to, list.removeAt(from))
        val reordered = list.mapIndexed { i, s -> s.copy(order = i) }
        store.update { lib ->
            lib.copy(
                songs = lib.songs.map { original ->
                    reordered.firstOrNull { it.id == original.id } ?: original
                }
            )
        }
        player.reloadLibrary()
    }
}