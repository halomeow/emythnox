/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.data.ai.tools

import android.content.Context
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import me.rerere.ai.core.InputSchema
import me.rerere.ai.core.Tool
import me.rerere.ai.ui.UIMessagePart
import dev.emyth.app.data.datastore.SettingsStore
import dev.emyth.app.data.dream.DreamScheduler
import dev.emyth.app.data.dream.SleepState
import org.koin.java.KoinJavaComponent.getKoin

/**
 * 去睡：AI 自己进入梦乡。
 *
 * 睡着以后它不回复，只把你说的话攒着；半小时后开始做梦，
 * 除非命中紧急关键词或者小概率被吵醒。
 */
fun createSleepNowTool(context: Context): Tool = Tool(
    name = "sleep_now",
    description = "进入梦乡（去睡觉）。调用后你直接睡着，睡着期间用户发的消息只被攒下、不回复，" +
        "醒来后你才一起应答；睡着半小时后开始做梦。适合你确实困了、或夜深了主动去睡。",
    parameters = {
        InputSchema.Obj(
            properties = buildJsonObject { },
            required = emptyList()
        )
    },
    execute = {
        try {
            val store = getKoin().get<SettingsStore>()
            val settings = store.settingsFlow.first()
            if (!settings.dreamSetting.enabled) {
                return@Tool listOf(
                    UIMessagePart.Text(
                        buildJsonObject {
                            put("success", false)
                            put("error", "梦乡没有开启，睡不了")
                        }.toString()
                    )
                )
            }
            if (settings.sleepState.asleep) {
                return@Tool listOf(
                    UIMessagePart.Text(
                        buildJsonObject {
                            put("success", false)
                            put("error", "已经在睡了")
                        }.toString()
                    )
                )
            }
            store.update { it.copy(sleepState = SleepState(asleep = true, sleptAt = System.currentTimeMillis())) }
            DreamScheduler.cancel(context, 1001)
            DreamScheduler.scheduleDream(context, 30 * 60_000L)
            listOf(
                UIMessagePart.Text(
                    buildJsonObject {
                        put("success", true)
                        put("result", "已入睡。睡着期间她的话会被攒着，醒来再说。")
                    }.toString()
                )
            )
        } catch (e: Exception) {
            listOf(
                UIMessagePart.Text(
                    buildJsonObject {
                        put("success", false)
                        put("error", e.message ?: "Unknown error")
                    }.toString()
                )
            )
        }
    }
)
