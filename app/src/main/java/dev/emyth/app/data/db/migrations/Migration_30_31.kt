/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.data.db.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * 记忆收敛：旧的 `memories` 表并进 `memory_entries`，然后把表删掉。
 *
 * 只搬真正的记忆（手工/模型记下的条目）；旧的 `[auto_summary]` 一类摘要不搬，
 * 那些是对话摘要，本来就该走压缩缓存，不该混进记忆库。
 * 旧的全局哨兵 `__global__` 对应库里的 assistant_id = null。
 */
object Migration_30_31 : Migration(30, 31) {
    override fun migrate(db: SupportSQLiteDatabase) {
        val hasLegacyMemories = db.query(
            "SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = 'memories' LIMIT 1"
        ).use { it.moveToFirst() }
        if (!hasLegacyMemories) return

        val now = System.currentTimeMillis()
        db.execSQL(
            """
            INSERT INTO memory_entries
                (summary, detail, active, assistant_id, source_type, conversation_id, role, created_at, updated_at)
            SELECT '', content, 1,
                   CASE WHEN assistant_id = '__global__' THEN NULL ELSE assistant_id END,
                   'legacy', NULL, NULL, $now, $now
            FROM memories
            WHERE content != ''
              AND content NOT LIKE '[daily_summary]%'
              AND content NOT LIKE '[phase_summary]%'
              AND content NOT LIKE '[auto_summary]%'
            """.trimIndent()
        )
        db.execSQL("DROP TABLE IF EXISTS memories")
    }
}
