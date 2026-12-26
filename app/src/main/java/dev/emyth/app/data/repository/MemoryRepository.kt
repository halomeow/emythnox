/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.data.repository

import dev.emyth.app.data.db.dao.MemoryEntryDAO
import dev.emyth.app.data.db.entity.MemoryEntryEntity
import dev.emyth.app.data.model.AssistantMemory
import dev.emyth.app.data.service.MemoryBankService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * 记忆仓库。
 *
 * 只有一套存储：`memory_entries`。这里留着的是「助手视角」的薄适配层——
 * 助手页、备份、工具结果渲染这些老代码还按 AssistantMemory 读写，
 * 底层统一落到记忆库，不再有自己的表。
 *
 * 全局记忆在库里是 assistant_id = null，对外的 GLOBAL_MEMORY_ID 只当哨兵值用。
 */
class MemoryRepository(
    private val entryDAO: MemoryEntryDAO,
    private val memoryBankService: MemoryBankService,
) {
    companion object {
        const val GLOBAL_MEMORY_ID = "__global__"

        /** 页面只画最近这些条，够看也够轻 */
        private const val UI_LIMIT = 200

        /** 这些来源是对话摘要，不算「记忆」，助手记忆列表里不展示 */
        private val SUMMARY_SOURCES = setOf(
            "compress_summary", "daily_summary", "phase_summary", "auto_summary"
        )
    }

    fun getMemoriesOfAssistantFlow(assistantId: String): Flow<List<AssistantMemory>> =
        entryDAO.observeActiveEntries(UI_LIMIT).map { entries ->
            entries.filter { it.assistantId == assistantId }
                .visible()
                .map { it.toAssistantMemory() }
        }

    fun getGlobalMemoriesFlow(): Flow<List<AssistantMemory>> =
        entryDAO.observeActiveEntries(UI_LIMIT).map { entries ->
            entries.filter { it.assistantId == null }
                .visible()
                .map { it.toAssistantMemory() }
        }

    suspend fun getMemoriesOfAssistant(assistantId: String): List<AssistantMemory> =
        entryDAO.getActiveEntriesByAssistant(assistantId, UI_LIMIT)
            .visible()
            .map { it.toAssistantMemory() }

    suspend fun getGlobalMemories(): List<AssistantMemory> =
        entryDAO.getGlobalEntries(UI_LIMIT)
            .visible()
            .map { it.toAssistantMemory() }

    /** 删助手时连带清掉它的记忆（软删，召回自然失效） */
    suspend fun deleteMemoriesOfAssistant(assistantId: String) {
        entryDAO.softDeleteByAssistant(assistantId, System.currentTimeMillis())
    }

    /** 单条软删：桌面端记忆柜的删除按钮走这里 */
    suspend fun deleteMemory(id: Int) {
        entryDAO.softDelete(id, System.currentTimeMillis())
    }

    suspend fun updateContent(id: Int, content: String): AssistantMemory {
        if (!memoryBankService.editEntry(id, content)) {
            error("Memory record #$id update failed")
        }
        return AssistantMemory(id = id, content = content)
    }

    suspend fun addMemory(assistantId: String, content: String): AssistantMemory {
        val entry = memoryBankService.rememberEntry(
            detail = content,
            assistantId = assistantId.takeIf { it != GLOBAL_MEMORY_ID },
            sourceType = "manual",
        ) ?: error("Memory record create failed")
        return AssistantMemory(id = entry.id, content = entry.detail)
    }

    suspend fun deleteMemory(id: Int) = memoryBankService.forgetEntry(id)

    private fun List<MemoryEntryEntity>.visible() = filter { it.sourceType !in SUMMARY_SOURCES }

    private fun MemoryEntryEntity.toAssistantMemory() = AssistantMemory(id = id, content = detail)
}
