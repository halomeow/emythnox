/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.data.dream

import android.content.Context
import kotlinx.coroutines.flow.first
import me.rerere.ai.core.ReasoningLevel
import me.rerere.ai.provider.ProviderManager
import me.rerere.ai.provider.TextGenerationParams
import me.rerere.ai.ui.UIMessage
import dev.emyth.app.data.datastore.SettingsStore
import dev.emyth.app.data.datastore.findProvider
import dev.emyth.app.data.datastore.getCurrentChatModel
import dev.emyth.app.data.service.MemoryBankService
import org.koin.java.KoinJavaComponent.getKoin
import kotlin.random.Random

/**
 * 梦乡机制核心：入睡询问、做梦、吵醒判断。
 *
 * 全部走"一次独立的小请求"，不碰主对话的上下文，避免做梦把人设带歪。
 */
class DreamEngine(private val context: Context) {

    /** 用户发来的消息会不会把睡着的人吵醒（纯逻辑，不调模型）。 */
    fun shouldWakeUp(message: String, setting: DreamSetting, state: SleepState): Boolean {
        if (!state.asleep) return true
        // 紧急关键词：一定吵醒
        if (setting.emergencyKeywords.any { kw -> kw.isNotBlank() && message.contains(kw, ignoreCase = true) }) {
            return true
        }
        // 普通消息：小概率吵醒
        val probability = setting.wakeProbability.coerceIn(0, 100)
        return Random.nextInt(100) < probability
    }

    /** 入睡询问：让模型自己判断要不要睡。true = 要睡。 */
    suspend fun askSleep(): Boolean {
        val settings = getKoin().get<SettingsStore>().settingsFlow.first()
        val model = settings.getCurrentChatModel() ?: return false
        val provider = model.findProvider(settings.providers) ?: return false
        val providerHandler = getKoin().get<ProviderManager>().getProviderByType(provider)
        return runCatching {
            val result = providerHandler.generateText(
                providerSetting = provider,
                messages = listOf(UIMessage.user(ASK_SLEEP_PROMPT)),
                params = TextGenerationParams(model = model, reasoningLevel = ReasoningLevel.OFF),
            )
            val answer = result.choices.firstOrNull()?.message?.toText()?.trim().orEmpty()
            // 只认「睡」且没有「不睡」
            answer.contains("睡") && !answer.contains("不睡")
        }.getOrDefault(false)
    }

    /** 生成一段梦（独立调模型）。sleepMinutes 决定梦的长度。 */
    suspend fun generateDream(sleepMinutes: Int): Dream? {
        val settings = getKoin().get<SettingsStore>().settingsFlow.first()
        val model = settings.getCurrentChatModel() ?: return null
        val provider = model.findProvider(settings.providers) ?: return null
        val providerHandler = getKoin().get<ProviderManager>().getProviderByType(provider)

        // 做梦素材：最近的记忆 + 最近几篇日记，凑成"碎片"
        val memoryBank = getKoin().get<MemoryBankService>()
        val assistantId = settings.assistantId.toString()
        val memories = runCatching {
            memoryBank.listEntriesForUi(assistantId, limit = 12)
                .filter { it.detail.isNotBlank() }
                .map { it.detail.take(200) }
        }.getOrDefault(emptyList())
        val diaries = runCatching {
            memoryBank.listDiaries(limit = 3).map { it.detail.take(200) }
        }.getOrDefault(emptyList())

        val content = (memories + diaries).joinToString("\n") { "- $it" }
            .ifBlank { "（最近没有什么特别的记忆。屋子是空的，只有窗外的光在动。）" }

        val lengthHint = when {
            sleepMinutes < 60 -> "这是一段很短的梦，两三句就够，说到一半就断掉没关系。"
            sleepMinutes < 180 -> "这是一段中等的梦，写一小段（100 字左右）。"
            else -> "这是一段很长的梦，写 200 字左右，可以有两三次场景切换。"
        }

        val prompt = DREAM_PROMPT
            .replace("{length_hint}", lengthHint)
            .replace("{content}", content)

        return runCatching {
            val result = providerHandler.generateText(
                providerSetting = provider,
                messages = listOf(UIMessage.user(prompt)),
                params = TextGenerationParams(model = model, reasoningLevel = ReasoningLevel.OFF),
            )
            val raw = result.choices.firstOrNull()?.message?.toText()?.trim().orEmpty()
            if (raw.isBlank()) {
                null
            } else {
                val dreamBody = extractBetween(raw, "【梦】", "【梦痕】")?.ifBlank { raw } ?: raw
                val trail = extractBetween(raw, "【梦痕】", "【惊醒】")?.trim()?.take(20) ?: ""
                val nightmareMark = extractBetween(raw, "【惊醒】", null)?.trim() ?: ""
                val nightmare = nightmareMark.contains("是") && !nightmareMark.contains("否")
                Dream(
                    id = java.util.UUID.randomUUID().toString(),
                    content = dreamBody.trim(),
                    createdAt = System.currentTimeMillis(),
                    sleepMinutes = sleepMinutes,
                    trail = trail,
                    nightmare = nightmare,
                )
            }
        }.getOrNull()
    }

    /** 截取两个标记之间的文本；end 为 null 时取到结尾 */
    private fun extractBetween(text: String, start: String, end: String?): String? {
        val startIdx = text.indexOf(start)
        if (startIdx == -1) return null
        val from = startIdx + start.length
        val endIdx = end?.let { text.indexOf(it, from) } ?: text.length
        if (endIdx == -1) return null
        return text.substring(from, endIdx).trim()
    }
}
