/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.data.ai.tools

import dev.emyth.app.data.music.MusicPlayer
import dev.emyth.app.data.music.MusicRepository
import dev.emyth.app.data.music.PlayMode
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import me.rerere.ai.core.InputSchema
import me.rerere.ai.core.Tool
import me.rerere.ai.ui.UIMessagePart

/**
 * 本地音乐库工具。
 *
 * 让助手能直接点 Emyth 自己的播放器：查库、放歌、暂停、切歌、建歌单、调顺序。
 * 播放状态由 MusicPlayer 的单例持有，跟页面共用同一份，AI 的操作在 UI 上立刻可见。
 */
fun createLocalMusicTool(
    repo: MusicRepository,
    player: MusicPlayer,
) = Tool(
    name = "local_music",
    description = "Control Emyth's built-in local music player. " +
        "Actions: 'list' (list playlists and songs), 'play' (play a song by title or index), " +
        "'pause', 'resume', 'next', 'previous', 'seek' (seconds), 'mode' (sequence/single/shuffle), " +
        "'create_playlist' (name), 'rename_song' (song + new title), 'delete_song' (song), " +
        "'move_song' (from index to index). " +
        "Songs are identified by their title (fuzzy match) or by 1-based index in the current playlist.",
    parameters = {
        InputSchema.Obj(
            properties = buildJsonObject {
                putJsonObject("action") {
                    put("type", JsonPrimitive("string"))
                    put("description", JsonPrimitive("The operation to perform"))
                    put(
                        "enum",
                        buildJsonArray {
                            add(JsonPrimitive("list"))
                            add(JsonPrimitive("play"))
                            add(JsonPrimitive("pause"))
                            add(JsonPrimitive("resume"))
                            add(JsonPrimitive("next"))
                            add(JsonPrimitive("previous"))
                            add(JsonPrimitive("seek"))
                            add(JsonPrimitive("mode"))
                            add(JsonPrimitive("create_playlist"))
                            add(JsonPrimitive("rename_song"))
                            add(JsonPrimitive("delete_song"))
                            add(JsonPrimitive("move_song"))
                        }
                    )
                }
                putJsonObject("song") {
                    put("type", JsonPrimitive("string"))
                    put("description", JsonPrimitive("Song title (fuzzy) or 1-based index in current playlist"))
                }
                putJsonObject("playlist") {
                    put("type", JsonPrimitive("string"))
                    put("description", JsonPrimitive("Playlist name or id; defaults to the current playlist"))
                }
                putJsonObject("name") {
                    put("type", JsonPrimitive("string"))
                    put("description", JsonPrimitive("Name for create_playlist"))
                }
                putJsonObject("title") {
                    put("type", JsonPrimitive("string"))
                    put("description", JsonPrimitive("New title for rename_song"))
                }
                putJsonObject("seconds") {
                    put("type", JsonPrimitive("number"))
                    put("description", JsonPrimitive("Target position in seconds for seek"))
                }
                putJsonObject("mode") {
                    put("type", JsonPrimitive("string"))
                    put("description", JsonPrimitive("Playback mode for the 'mode' action"))
                    put(
                        "enum",
                        buildJsonArray {
                            add(JsonPrimitive("sequence"))
                            add(JsonPrimitive("single"))
                            add(JsonPrimitive("shuffle"))
                        }
                    )
                }
                putJsonObject("from") {
                    put("type", JsonPrimitive("integer"))
                    put("description", JsonPrimitive("1-based source index for move_song"))
                }
                putJsonObject("to") {
                    put("type", JsonPrimitive("integer"))
                    put("description", JsonPrimitive("1-based target index for move_song"))
                }
            },
            required = listOf("action")
        )
    },
    execute = { args ->
        val p = args.jsonObject
        val action = p["action"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val state = player.state.value

        fun playlistIdOf(nameOrId: String?): String {
            if (nameOrId.isNullOrBlank()) return state.playlistId
            val list = repo.playlists()
            return list.firstOrNull { it.id == nameOrId }
                ?.id
                ?: list.firstOrNull { it.name.contains(nameOrId, ignoreCase = true) }?.id
                ?: state.playlistId
        }

        fun resolveSong(query: String?, playlistId: String) = run {
            val songs = repo.songs(playlistId)
            if (query.isNullOrBlank()) null
            else songs.firstOrNull { it.id == query }
                ?: songs.firstOrNull { it.title.equals(query, ignoreCase = true) }
                ?: songs.firstOrNull { it.title.contains(query, ignoreCase = true) }
                ?: query.toIntOrNull()?.let { idx -> songs.getOrNull(idx - 1) }
        }

        val result = buildJsonObject {
            when (action) {
                "list" -> {
                    put("success", true)
                    put("current_playlist", state.playlistId)
                    put("is_playing", state.isPlaying)
                    put("now_playing", state.currentSong?.title ?: "")
                    put("mode", state.mode.name.lowercase())
                    put(
                        "playlists",
                        buildJsonArray {
                            repo.playlists().forEach { pl ->
                                add(
                                    buildJsonObject {
                                        put("id", pl.id)
                                        put("name", pl.name)
                                        put("song_count", repo.songs(pl.id).size)
                                    }
                                )
                            }
                        }
                    )
                    put(
                        "songs",
                        buildJsonArray {
                            repo.songs(state.playlistId).forEachIndexed { index, song ->
                                add(
                                    buildJsonObject {
                                        put("index", index + 1)
                                        put("title", song.title)
                                        put("id", song.id)
                                        put("playing", song.id == state.currentSong?.id)
                                    }
                                )
                            }
                        }
                    )
                }

                "play" -> {
                    val pid = playlistIdOf(p["playlist"]?.jsonPrimitive?.contentOrNull)
                    val song = resolveSong(p["song"]?.jsonPrimitive?.contentOrNull, pid)
                    if (song == null) {
                        put("success", false)
                        put("error", "Song not found in playlist")
                    } else {
                        player.setPlaylist(pid)
                        player.playSong(song)
                        put("success", true)
                        put("now_playing", song.title)
                    }
                }

                "pause" -> {
                    player.pause()
                    put("success", true)
                    put("is_playing", false)
                }

                "resume" -> {
                    player.resume()
                    put("success", true)
                    put("is_playing", true)
                }

                "next" -> {
                    player.next()
                    put("success", true)
                    put("now_playing", player.state.value.currentSong?.title ?: "")
                }

                "previous" -> {
                    player.previous()
                    put("success", true)
                    put("now_playing", player.state.value.currentSong?.title ?: "")
                }

                "seek" -> {
                    val seconds = p["seconds"]?.jsonPrimitive?.contentOrNull?.toFloatOrNull() ?: 0f
                    player.seekTo((seconds * 1000).toInt())
                    put("success", true)
                    put("position_seconds", seconds)
                }

                "mode" -> {
                    val mode = when (p["mode"]?.jsonPrimitive?.contentOrNull?.lowercase()) {
                        "single" -> PlayMode.Single
                        "shuffle" -> PlayMode.Shuffle
                        else -> PlayMode.Sequence
                    }
                    player.setMode(mode)
                    put("success", true)
                    put("mode", mode.name.lowercase())
                }

                "create_playlist" -> {
                    val name = p["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    val created = repo.createPlaylist(name)
                    put("success", true)
                    put("playlist_id", created.id)
                    put("playlist_name", created.name)
                }

                "rename_song" -> {
                    val song = resolveSong(p["song"]?.jsonPrimitive?.contentOrNull, state.playlistId)
                    val title = p["title"]?.jsonPrimitive?.contentOrNull
                    if (song == null || title.isNullOrBlank()) {
                        put("success", false)
                        put("error", "Song or new title missing")
                    } else {
                        repo.renameSong(song.id, title)
                        put("success", true)
                        put("title", title)
                    }
                }

                "delete_song" -> {
                    val song = resolveSong(p["song"]?.jsonPrimitive?.contentOrNull, state.playlistId)
                    if (song == null) {
                        put("success", false)
                        put("error", "Song not found")
                    } else {
                        if (state.currentSong?.id == song.id) player.pause()
                        repo.deleteSong(song.id)
                        put("success", true)
                        put("deleted", song.title)
                    }
                }

                "move_song" -> {
                    val from = p["from"]?.jsonPrimitive?.contentOrNull?.toIntOrNull()
                    val to = p["to"]?.jsonPrimitive?.contentOrNull?.toIntOrNull()
                    if (from == null || to == null) {
                        put("success", false)
                        put("error", "from/to are required")
                    } else {
                        repo.moveSong(state.playlistId, from - 1, to - 1)
                        put("success", true)
                        put("moved", "$from → $to")
                    }
                }

                else -> {
                    put("success", false)
                    put("error", "Unknown action: $action")
                }
            }
        }

        listOf(UIMessagePart.Text(result.toString()))
    }
)