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
 * 跟 local_music 是两条音轨——一个放歌，一个给歌加空气；
 * 两个都能同时响，氛围也可以是 0（"不加"）。
 */
fun createAmbientTool(
    player: AmbientPlayer,
    store: SettingsStore,
) = Tool(
    name = "ambient_room",
    description = "Control Emyth's ambient sound room (雾室 / Fog Room): synthesized soundscapes " +
        "(rain, sea, forest, thunder, night train, cafe) layered under or instead of music. " +
        "Actions: 'list' (list the six records and their layers with current weights), " +
        "'select' (switch record by id or name), 'play' (start), 'stop', " +
        "'set_layer' (layer name + weight 0..1), 'set_master' (0..1), 'nothing' (all layers to 0 and stop). " +
        "Ambient is additive: it never replaces the music player, and a weight of 0 means silence.",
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
                            add(JsonPrimitive("set_layer"))
                            add(JsonPrimitive("set_master"))
                            add(JsonPrimitive("nothing"))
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
                putJsonObject("layer") {
                    put("type", JsonPrimitive("string"))
                    put("description", JsonPrimitive("Layer label in the current record, e.g. 雨幕 / 雨点 / 屋檐"))
                }
                putJsonObject("weight") {
                    put("type", JsonPrimitive("number"))
                    put("description", JsonPrimitive("0..1, how loud this layer (or the master) should be"))
                }
            },
            required = listOf("action"),
        )
    },
    execute = { args ->
        val json = args.jsonObject
        val action = json["action"]?.jsonPrimitive?.contentOrNull?.trim()?.lowercase().orEmpty()
        val playerState = player.state.value

        suspend fun persist() {
            val s = player.state.value
            runCatching {
                store.update { current ->
                    current.copy(
                        ambientSetting = current.ambientSetting.copy(
                            recipeId = s.recipeId,
                            gains = s.gains,
                            master = s.master,
                        )
                    )
                }
            }
        }

        fun findRecord(): dev.emyth.app.data.ambient.AmbientRecipe? {
            val q = json["record"]?.jsonPrimitive?.contentOrNull?.trim()?.lowercase() ?: return null
            return AmbientRecipes.ALL.firstOrNull { it.id == q || it.name == q || it.latin.lowercase() == q }
        }

        val reply: String = when (action) {
            "list" -> buildString {
                append("雾室的六张唱片（当前：${player.currentRecipe().name}，")
                append(if (playerState.playing) "正在响" else "静着")
                append("）：\n")
                AmbientRecipes.ALL.forEach { r ->
                    val layers = r.layers.joinToString("、") {
                        "${it.label} ${((playerState.gains[it.id] ?: it.gain) * 100).toInt()}"
                    }
                    append("- ${r.id} / ${r.name} / ${r.latin}：$layers\n")
                }
                append("总音量 ${(playerState.master * 100).toInt()}")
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

            "set_layer" -> {
                val q = json["layer"]?.jsonPrimitive?.contentOrNull?.trim()
                val w = json["weight"]?.jsonPrimitive?.contentOrNull?.toFloatOrNull()
                val layer = player.currentRecipe().layers.firstOrNull { it.label == q || it.id == q }
                when {
                    q == null || w == null -> "要给我层名和权重（0..1）"
                    layer == null -> "这张唱片里没有这一层；它有：" +
                        player.currentRecipe().layers.joinToString("、") { it.label }
                    else -> {
                        player.setLayerGain(layer.id, w)
                        persist()
                        "《${player.currentRecipe().name}》的「${layer.label}」调到 ${(w.coerceIn(0f, 1f) * 100).toInt()}"
                    }
                }
            }

            "set_master" -> {
                val w = json["weight"]?.jsonPrimitive?.contentOrNull?.toFloatOrNull()
                if (w == null) "要给我一个 0..1 的总音量" else {
                    player.setMaster(w)
                    persist()
                    "总音量 ${(w.coerceIn(0f, 1f) * 100).toInt()}"
                }
            }

            "nothing" -> {
                player.currentRecipe().layers.forEach { player.setLayerGain(it.id, 0f) }
                player.stop()
                persist()
                "所有层归零，雾室关了"
            }

            else -> "不认识的动作：$action"
        }

        listOf(UIMessagePart.Text(reply))
    },
)
