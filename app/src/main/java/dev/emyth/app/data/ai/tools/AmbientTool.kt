/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.data.ai.tools

import dev.emyth.app.data.ambient.AmbientPlayer
import dev.emyth.app.data.ambient.AmbientRecipes
import dev.emyth.app.data.datastore.SettingsStore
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
 * 雾室工具：让助手能拧氛围声。
 *
 * 跟 local_music 是两条音轨——一个放歌，一个给歌垫空气；两个能同时响，
 * 氛围也可以调到 0（"不加"）。
 */
fun createAmbientTool(
    player: AmbientPlayer,
    store: SettingsStore,
) = Tool(
    name = "ambient_room",
    description = "Control Emyth's ambient sound room (雾室 / Fog Room). It plays one of six " +
        "real location recordings (rain indoors, sea shore, forest birds, distant thunder, " +
        "night train station, cafe murmur) as a loop, on its own audio track, so it can sit " +
        "under music or play alone. Actions: 'list', 'select' (record id or Chinese name), " +
        "'play', 'stop', 'set_volume' (0..1), 'silence' (volume 0 and stop). " +
        "Volume 0 means no ambience at all; music control stays with local_music.",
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
                            add(JsonPrimitive("select"))
                            add(JsonPrimitive("play"))
                            add(JsonPrimitive("stop"))
                            add(JsonPrimitive("set_volume"))
                            add(JsonPrimitive("silence"))
                        }
                    )
                }
                putJsonObject("record") {
                    put("type", JsonPrimitive("string"))
                    put(
                        "description",
                        JsonPrimitive(
                            "Record id or Chinese name: rain(檐口), sea(退潮), forest(林间), " +
                                "thunder(远雷), train(夜车), cafe(后院)"
                        )
                    )
                }
                putJsonObject("volume") {
                    put("type", JsonPrimitive("number"))
                    put("description", JsonPrimitive("0..1 master volume for the ambient track"))
                }
            },
            required = listOf("action"),
        )
    },
    execute = { args ->
        val json = args.jsonObject
        val action = json["action"]?.jsonPrimitive?.contentOrNull?.trim()?.lowercase().orEmpty()
        val snapshot = player.state.value

        suspend fun persist() {
            val s = player.state.value
            runCatching {
                store.update { current ->
                    current.copy(
                        ambientSetting = current.ambientSetting.copy(
                            recipeId = s.recipeId,
                            master = s.master,
                        )
                    )
                }
            }
        }

        fun findRecord() = json["record"]?.jsonPrimitive?.contentOrNull?.trim()?.lowercase()?.let { q ->
            AmbientRecipes.ALL.firstOrNull { it.id == q || it.name == q || it.latin.lowercase() == q }
        }

        val reply: String = when (action) {
            "list" -> buildString {
                append("雾室六张唱片（当前：${player.currentRecipe().name}，")
                append(if (snapshot.playing) "正在响" else "静着")
                append("，音量 ${(snapshot.master * 100).toInt()}）：\n")
                AmbientRecipes.ALL.forEach { r ->
                    append("- ${r.id} / ${r.name} / ${r.latin}：${r.hint}\n")
                }
                append("全部是 Freesound 的 CC0 真实录音，可免费使用。")
            }

            "select" -> {
                val target = findRecord()
                if (target == null) {
                    "没有这张唱片；可用的 id：${AmbientRecipes.ALL.joinToString("、") { it.id }}"
                } else {
                    player.selectRecipe(target.id)
                    persist()
                    "换到《${target.name}》 ${target.latin}：${target.hint}"
                }
            }

            "play" -> {
                findRecord()?.let { player.selectRecipe(it.id) }
                player.start()
                persist()
                "雾室响了：《${player.currentRecipe().name}》"
            }

            "stop" -> {
                player.stop()
                persist()
                "雾室静下来了"
            }

            "set_volume" -> {
                val v = json["volume"]?.jsonPrimitive?.contentOrNull?.toFloatOrNull()
                if (v == null) "要给我一个 0..1 的音量" else {
                    player.setMaster(v)
                    persist()
                    "氛围音量 ${(v.coerceIn(0f, 1f) * 100).toInt()}"
                }
            }

            "silence" -> {
                player.setMaster(0f)
                player.stop()
                persist()
                "雾室关掉了（音量 0）"
            }

            else -> "不认识的动作：$action"
        }

        listOf(UIMessagePart.Text(reply))
    },
)
