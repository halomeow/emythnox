/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.data.db.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import dev.emyth.app.data.db.entity.MemoryEntryEntity
import dev.emyth.app.data.db.entity.MemoryTagEntity
import dev.emyth.app.data.db.entity.TaggerWatermarkEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MemoryEntryDAO {

    // ===== 条目 =====

    @Insert
    suspend fun insertEntry(entry: MemoryEntryEntity): Long

    @Insert
    suspend fun insertEntries(entries: List<MemoryEntryEntity>): List<Long>

    @Update
    suspend fun updateEntry(entry: MemoryEntryEntity)

    @Query("SELECT * FROM memory_entries WHERE id = :id")
    suspend fun getEntryById(id: Int): MemoryEntryEntity?

    @Query(
        """
        SELECT * FROM memory_entries
        WHERE active = 1
          AND (:assistantId IS NULL OR assistant_id IS NULL OR assistant_id = :assistantId)
        ORDER BY created_at DESC
        """
    )
    suspend fun getActiveEntries(assistantId: String?): List<MemoryEntryEntity>

    @Query(
        """
        SELECT * FROM memory_entries
        WHERE active = 1
          AND (:assistantId IS NULL OR assistant_id IS NULL OR assistant_id = :assistantId)
        ORDER BY created_at DESC
        LIMIT :limit
        """
    )
    suspend fun getActiveEntriesLimit(assistantId: String?, limit: Int): List<MemoryEntryEntity>

    @Query("SELECT * FROM memory_entries WHERE active = 1 ORDER BY created_at DESC LIMIT :limit")
    fun observeActiveEntries(limit: Int): Flow<List<MemoryEntryEntity>>

    /** 还没有任何标签的有效条目，按 id 升序，配合水位线分批打标 */
    @Query(
        """
        SELECT * FROM memory_entries
        WHERE active = 1 AND id > :watermark
          AND id NOT IN (SELECT entry_id FROM memory_tags)
        ORDER BY id ASC
        LIMIT :limit
        """
    )
    suspend fun getUntaggedEntries(watermark: Int, limit: Int): List<MemoryEntryEntity>

    @Query("UPDATE memory_entries SET active = 0, updated_at = :updatedAt WHERE id = :id")
    suspend fun softDelete(id: Int, updatedAt: Long)

    /** 删助手时连带软删它名下的记忆 */
    @Query("UPDATE memory_entries SET active = 0, updated_at = :updatedAt WHERE active = 1 AND assistant_id = :assistantId")
    suspend fun softDeleteByAssistant(assistantId: String, updatedAt: Long)

    @Query("UPDATE memory_entries SET detail = :detail, summary = :summary, updated_at = :updatedAt WHERE id = :id")
    suspend fun updateDetail(id: Int, detail: String, summary: String, updatedAt: Long)

    @Query("UPDATE memory_entries SET summary = :summary, updated_at = :updatedAt WHERE id = :id")
    suspend fun updateSummary(id: Int, summary: String, updatedAt: Long)

    /** 记忆柜搜索：摘要和正文都命中 */
    @Query(
        """
        SELECT * FROM memory_entries
        WHERE active = 1
          AND (:assistantId IS NULL OR assistant_id IS NULL OR assistant_id = :assistantId)
          AND (detail LIKE '%' || :keyword || '%' OR summary LIKE '%' || :keyword || '%')
        ORDER BY created_at DESC
        LIMIT :limit
        """
    )
    suspend fun searchEntries(keyword: String, assistantId: String?, limit: Int): List<MemoryEntryEntity>

    @Query("SELECT DISTINCT assistant_id FROM memory_entries WHERE assistant_id IS NOT NULL")
    suspend fun getDistinctAssistantIds(): List<String>

    // ===== 记忆柜按角色筛选（严格匹配，不含全局） =====

    @Query("SELECT * FROM memory_entries WHERE active = 1 AND assistant_id = :assistantId ORDER BY created_at DESC LIMIT :limit")
    suspend fun getActiveEntriesByAssistant(assistantId: String, limit: Int): List<MemoryEntryEntity>

    @Query("SELECT * FROM memory_entries WHERE active = 1 AND assistant_id IS NULL ORDER BY created_at DESC LIMIT :limit")
    suspend fun getGlobalEntries(limit: Int): List<MemoryEntryEntity>

    @Query(
        """
        SELECT * FROM memory_entries
        WHERE active = 1 AND assistant_id = :assistantId
          AND (detail LIKE '%' || :keyword || '%' OR summary LIKE '%' || :keyword || '%')
        ORDER BY created_at DESC LIMIT :limit
        """
    )
    suspend fun searchEntriesByAssistant(keyword: String, assistantId: String, limit: Int): List<MemoryEntryEntity>

    @Query(
        """
        SELECT * FROM memory_entries
        WHERE active = 1 AND assistant_id IS NULL
          AND (detail LIKE '%' || :keyword || '%' OR summary LIKE '%' || :keyword || '%')
        ORDER BY created_at DESC LIMIT :limit
        """
    )
    suspend fun searchGlobalEntries(keyword: String, limit: Int): List<MemoryEntryEntity>

    @Query("SELECT COUNT(*) FROM memory_entries WHERE active = 1 AND assistant_id IS NULL")
    suspend fun countActiveGlobal(): Int

    @Query("SELECT COUNT(*) FROM memory_entries WHERE active = 1 AND created_at >= :since AND assistant_id = :assistantId")
    suspend fun countActiveSinceByAssistant(assistantId: String, since: Long): Int

    @Query("SELECT COUNT(*) FROM memory_entries WHERE active = 1 AND created_at >= :since AND assistant_id IS NULL")
    suspend fun countActiveSinceGlobal(since: Long): Int

    @Query("SELECT COUNT(*) FROM memory_entries WHERE active = 1 AND created_at >= :since")
    suspend fun countActiveSince(since: Long): Int

    @Query("SELECT COUNT(*) FROM memory_entries WHERE active = 1")
    suspend fun countActive(): Int

    // ===== 日记 =====

    /** 某一天写下的记忆条目（按创建时间，含自动记入与手工记入） */
    @Query(
        """
        SELECT * FROM memory_entries
        WHERE active = 1
          AND created_at >= :start AND created_at < :end
          AND source_type IN ('message', 'manual', 'legacy', 'auto_summary')
        ORDER BY created_at ASC
        """
    )
    suspend fun getEntriesBetween(start: Long, end: Long): List<MemoryEntryEntity>

    /** 某天的日记是否已经写过（日期写在 summary 前缀） */
    @Query(
        """
        SELECT * FROM memory_entries
        WHERE active = 1 AND source_type = 'diary' AND summary LIKE :datePrefix || '%'
        LIMIT 1
        """
    )
    suspend fun getDiaryOfDate(datePrefix: String): MemoryEntryEntity?

    /** 最近几篇日记，按创建时间倒序 */
    @Query(
        """
        SELECT * FROM memory_entries
        WHERE active = 1 AND source_type = 'diary'
        ORDER BY created_at DESC
        LIMIT :limit
        """
    )
    suspend fun getRecentDiaries(limit: Int = 30): List<MemoryEntryEntity>

    @Query("SELECT COUNT(*) FROM memory_entries WHERE active = 0")
    suspend fun countArchived(): Int

    @Query("SELECT COUNT(*) FROM memory_entries WHERE active = 1 AND assistant_id = :assistantId")
    suspend fun countActiveByAssistant(assistantId: String): Int

    @Query("SELECT MAX(id) FROM memory_entries")
    suspend fun getMaxId(): Int?

    /** 物理清理：软删条目超过保留天数后彻底删除，标签由调用方一并清理 */
    @Query("DELETE FROM memory_entries WHERE active = 0 AND updated_at < :before")
    suspend fun purgeArchivedBefore(before: Long): Int

    // ===== 标签 =====

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTags(tags: List<MemoryTagEntity>)

    /**
     * 把一条已有的标签升成手改（manual = 1）。
     *
     * 唯一索引挡着，同一条记忆上已存在的自动标签再 insert 会被 IGNORE 掉，
     * 只 insert 等于用户点了「加标签」却什么也没发生，所以先借这一句升格。
     */
    @Query("UPDATE memory_tags SET manual = 1 WHERE entry_id = :entryId AND axis = :axis AND tag = :tag")
    suspend fun markTagManual(entryId: Int, axis: String, tag: String): Int

    @Query("DELETE FROM memory_tags WHERE entry_id = :entryId")
    suspend fun deleteTagsOfEntry(entryId: Int)

    /** 重新打标前只清自动标签，manual = 1 的手改标签留着 */
    @Query("DELETE FROM memory_tags WHERE entry_id = :entryId AND manual = 0")
    suspend fun deleteAutoTagsOfEntry(entryId: Int)

    @Query("DELETE FROM memory_tags WHERE id = :tagId")
    suspend fun deleteTagById(tagId: Int)

    /** 批量解绑：把某个标签值从所有条目上摘掉，返回摘了几条 */
    @Query("DELETE FROM memory_tags WHERE axis = :axis AND tag = :tag")
    suspend fun deleteTagsByValue(axis: String, tag: String): Int

    @Query("UPDATE memory_tags SET tag = :to WHERE axis = :axis AND tag = :from")
    suspend fun renameTagsByValue(axis: String, from: String, to: String): Int

    @Query("SELECT * FROM memory_tags WHERE manual = 1 AND axis = :axis AND tag = :tag LIMIT 1")
    suspend fun getManualTag(axis: String, tag: String): MemoryTagEntity?

    /** 标签体系：每个轴上有哪些标签、各挂了几条 */
    @Query(
        """
        SELECT axis, tag, COUNT(*) AS entry_count, SUM(manual) AS manual_count
        FROM memory_tags
        GROUP BY axis, tag
        ORDER BY axis ASC, entry_count DESC
        """
    )
    suspend fun getTagStats(): List<TagStat>

    /** 按某个标签筛记忆 */
    @Query(
        """
        SELECT * FROM memory_entries
        WHERE active = 1 AND id IN (SELECT entry_id FROM memory_tags WHERE axis = :axis AND tag = :tag)
        ORDER BY created_at DESC
        LIMIT :limit
        """
    )
    suspend fun getEntriesByTag(axis: String, tag: String, limit: Int): List<MemoryEntryEntity>

    @Query("SELECT * FROM memory_tags WHERE entry_id = :entryId")
    suspend fun getTagsOfEntry(entryId: Int): List<MemoryTagEntity>

    @Query("SELECT * FROM memory_tags WHERE entry_id IN (:entryIds)")
    suspend fun getTagsOfEntries(entryIds: List<Int>): List<MemoryTagEntity>

    @Query("SELECT DISTINCT tag FROM memory_tags WHERE axis = :axis LIMIT :limit")
    suspend fun getTagsByAxis(axis: String, limit: Int): List<String>

    @Query("SELECT COUNT(*) FROM memory_tags")
    suspend fun countTags(): Int

    @Query("DELETE FROM memory_tags WHERE entry_id NOT IN (SELECT id FROM memory_entries)")
    suspend fun pruneOrphanTags(): Int

    // ===== 水位线 =====

    @Query("SELECT * FROM tagger_watermark WHERE id = 1")
    suspend fun getWatermark(): TaggerWatermarkEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWatermark(watermark: TaggerWatermarkEntity)
}

/** 标签体系一行的投影 */
data class TagStat(
    @ColumnInfo("axis") val axis: String,
    @ColumnInfo("tag") val tag: String,
    @ColumnInfo("entry_count") val entryCount: Int,
    @ColumnInfo("manual_count") val manualCount: Int,
)
