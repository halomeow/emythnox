/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.data.db.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * 标签冻结位：`memory_tags.manual`。
 *
 * 正文一改，`MemoryTagger` 会重新打标，把用户手改的标签冲掉。
 * 加这一列之后，手改的标签 manual = 1，重打标只清 manual = 0 的那批。
 */
object Migration_31_32 : Migration(31, 32) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE memory_tags ADD COLUMN manual INTEGER NOT NULL DEFAULT 0")
    }
}
