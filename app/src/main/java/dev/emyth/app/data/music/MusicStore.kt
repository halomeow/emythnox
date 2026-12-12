/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.data.music

import android.content.Context
import androidx.core.net.toUri
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

/**
 * 一首歌。
 *
 * 歌单和歌曲都存在应用私有目录下的 index.json，不上数据库：
 * 音乐库是纯用户资产，跟着文件走比跟着 Room 版本迁移走更稳，
 * 也不需要为它加一次 schema 升级。
 */
@Serializable
data class Song(
    val id: String,
    val title: String,
    /** 音频文件的绝对路径。用路径而不是 content:// ，重启后依然可读 */
    val path: String,
    /** 归属歌单 id */
    val playlistId: String,
    /** 列表里手动排序用，越小越前 */
    val order: Int = 0,
    /** 导入时间，毫秒 */
    val addedAt: Long = 0L,
)

@Serializable
data class Playlist(
    val id: String,
    val name: String,
    val order: Int = 0,
    val createdAt: Long = 0L,
) {
    companion object {
        const val DEFAULT_ID = "playlist_default"
    }
}

@Serializable
data class MusicLibrary(
    val playlists: List<Playlist> = listOf(Playlist(DEFAULT_ID, "未命名歌单", 0, 0L)),
    val songs: List<Song> = emptyList(),
    /** 上次播放到哪首，进页面时恢复 */
    val lastSongId: String? = null,
) {
    fun songsOf(playlistId: String): List<Song> =
        songs.filter { it.playlistId == playlistId }.sortedBy { it.order }

    fun findSong(id: String?): Song? = songs.firstOrNull { it.id == id }

    companion object {
        const val DEFAULT_ID = Playlist.DEFAULT_ID
    }
}

/**
 * 音乐库持久化。
 *
 * 全部在主线程外读写，文件小（几百条也就几十 KB），没必要上协程锁；
 * 用同步 IO + 单一写入点就够，避免并发写坏 index.json。
 */
class MusicStore(private val context: Context) {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val root: File
        get() = File(context.filesDir, "music").apply { if (!exists()) mkdirs() }

    private val indexFile: File
        get() = File(root, "index.json")

    /** 音频落地目录，导入的音频会拷到这里，不受外部删除影响 */
    val audioDir: File
        get() = File(root, "audio").apply { if (!exists()) mkdirs() }

    @Synchronized
    fun load(): MusicLibrary {
        if (!indexFile.exists()) return MusicLibrary()
        return runCatching {
            json.decodeFromString<MusicLibrary>(indexFile.readText())
        }.getOrElse { MusicLibrary() }
    }

    @Synchronized
    fun save(library: MusicLibrary) {
        runCatching { indexFile.writeText(json.encodeToString(library)) }
    }

    @Synchronized
    fun update(block: (MusicLibrary) -> MusicLibrary): MusicLibrary {
        val next = block(load())
        save(next)
        return next
    }

    /** 把外部 uri 指向的音频拷进私有目录，返回落地后的绝对路径 */
    fun importAudio(uri: String, fileName: String?): String? = runCatching {
        val safeName = (fileName ?: "track").replace(Regex("[^\\w\\u4e00-\\u9fa5.\\- ]"), "_")
        val target = File(audioDir, "${System.currentTimeMillis()}_$safeName")
        context.contentResolver.openInputStream(uri.toUri())?.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        } ?: return null
        target.absolutePath
    }.getOrNull()

    fun deleteAudio(path: String) {
        runCatching { File(path).takeIf { it.exists() }?.delete() }
    }
}