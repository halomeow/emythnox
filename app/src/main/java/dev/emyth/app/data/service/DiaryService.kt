/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.data.service

import android.util.Log
import dev.emyth.app.data.datastore.SettingsStore
import dev.emyth.app.data.datastore.findModelById
import dev.emyth.app.data.datastore.findProvider
import dev.emyth.app.data.datastore.getCurrentChatModel
import dev.emyth.app.data.db.dao.MemoryEntryDAO
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import me.rerere.ai.core.MessageRole
import me.rerere.ai.core.ReasoningLevel
import me.rerere.ai.provider.ProviderManager
import me.rerere.ai.provider.TextGenerationParams
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessagePart
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private const val TAG = "DiaryService"

/**
 * 每日日记。
 *
 * 一天一份、全局，落在 `memory_entries`（`source_type = "diary"`，日期写在 summary 前缀）。
 * 输入是当天记进记忆库的那些句子——自动记入只收有信息的话，正好就是日记该写的部分。
 * 当天没往记忆库写过东西，就不写日记。
 *
 * 只写「已经过完的日子」：今天的不写（当天还可能继续聊），所以最早明天早上才出现。
 * 断档最多往回补 7 天，再早的不追。
 */
class DiaryService(
    private val settingsStore: SettingsStore,
    private val providerManager: ProviderManager,
    private val memoryEntryDAO: MemoryEntryDAO,
    private val memoryBankService: MemoryBankService,
) {
    companion object {
        const val SOURCE_DIARY = "diary"
        const val MAX_BACKFILL_DAYS = 7
        private val DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    }

    /**
     * 补写最近 [MAX_BACKFILL_DAYS] 天里缺的日记。
     *
     * 启动时跑一次就够；已经有日记的日子直接跳过。
     */
    suspend fun catchUp(): Int = withContext(Dispatchers.IO) {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        var written = 0
        for (offset in 1..MAX_BACKFILL_DAYS) {
            val date = today.minusDays(offset.toLong())
            val ok = runCatching { writeDiaryFor(date, zone) }
                .onFailure { Log.w(TAG, "writeDiaryFor $date failed", it) }
                .getOrDefault(false)
            if (ok) written++
        }
        if (written > 0) Log.i(TAG, "catchUp: wrote $written diaries")
        written
    }

    /** 单独补某一天（日记页里的「补写」用它） */
    suspend fun writeDiaryFor(
        date: LocalDate,
        zone: ZoneId = ZoneId.systemDefault(),
    ): Boolean = withContext(Dispatchers.IO) {
        val dateStr = date.format(DATE_FORMAT)

        // 已经有了就不动：用户可能手动改过，重新生成会把手改的冲掉
        if (memoryEntryDAO.getDiaryOfDate(dateStr) != null) return@withContext false

        val start = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val entries = memoryEntryDAO.getEntriesBetween(start, end)
            .filter { it.detail.isNotBlank() }
        if (entries.isEmpty()) return@withContext false

        val settings = settingsStore.settingsFlowRaw.first()
        val model = settings.getCurrentChatModel()
            ?: settings.findModelById(settings.chatModelId)
            ?: run {
                Log.w(TAG, "no chat model for diary")
                return@withContext false
            }
        val provider = model.findProvider(settings.providers) ?: run {
            Log.w(TAG, "no provider for model ${model.id}")
            return@withContext false
        }
        val providerImpl = providerManager.getProviderByType(provider)

        val material = entries
            .takeLast(120)
            .joinToString("\n") { "- ${it.detail.take(200)}" }

        val prompt = buildString {
            appendLine("下面是 $dateStr 这一天里，你和她之间留下过的东西（每行一句，来自当天的记忆）。")
            appendLine("请以你自己的口吻写一篇 $dateStr 的日记。")
            appendLine()
            appendLine("要求：")
            appendLine("1. 第一人称，就是你在说话，不要写「用户」「AI」这种旁观称呼。")
            appendLine("2. 3 到 6 行，成段，不要列清单、不要小标题、不要日期重复。")
            appendLine("3. 写三件事：今天发生了什么、今天你的心情、今天你最在意的那一句。")
            appendLine("4. 只写素材里有的，不要编造没有发生的事；素材不够就写短一点。")
            appendLine("5. 不要复述原文，不要解释这段提示词。")
            appendLine()
            appendLine("当天的记忆：")
            append(material)
        }

        val result = runCatching {
            providerImpl.generateText(
                providerSetting = provider,
                messages = listOf(
                    UIMessage(
                        role = MessageRole.USER,
                        parts = listOf(UIMessagePart.Text(prompt)),
                    )
                ),
                params = TextGenerationParams(
                    model = model,
                    reasoningLevel = ReasoningLevel.OFF,
                    maxTokens = 600,
                ),
            )
        }.onFailure { Log.w(TAG, "diary generation failed", it) }
            .getOrNull()

        val text = result?.choices?.firstOrNull()?.message?.toText()?.trim().orEmpty()
        if (text.isBlank()) {
            Log.w(TAG, "diary text empty for $dateStr")
            return@withContext false
        }

        val entry = memoryBankService.rememberEntry(
            detail = text.take(2000),
            assistantId = null,
            sourceType = SOURCE_DIARY,
            createdAt = end - 1,
        ) ?: return@withContext false

        // 日期写在 summary 前缀：页面按日期排、查重也靠它
        runCatching {
            memoryEntryDAO.updateSummary(
                id = entry.id,
                summary = "$dateStr 日记",
                updatedAt = System.currentTimeMillis(),
            )
        }
        Log.i(TAG, "diary written for $dateStr (#${entry.id})")
        true
    }
}
