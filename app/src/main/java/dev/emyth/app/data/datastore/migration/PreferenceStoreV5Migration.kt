/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.data.datastore.migration

import androidx.datastore.core.DataMigration
import androidx.datastore.preferences.core.Preferences
import dev.emyth.app.data.datastore.SettingsStore
import dev.emyth.app.utils.JsonInstant
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * V5：记忆统一之后，把存量助手的记忆开关打开。
 *
 * 以前 `enableMemory` 默认是 false，两套记忆都挂在它身上，所以老助手的记忆一直是关的。
 * 现在只剩一套 `memory_entries`，默认就该是开的——迁移只跑一次（version < 5），
 * 之后用户手动关掉不会再被打开。
 */
class PreferenceStoreV5Migration : DataMigration<Preferences> {
    override suspend fun shouldMigrate(currentData: Preferences): Boolean {
        val version = currentData[SettingsStore.VERSION]
        return version == null || version < 5
    }

    override suspend fun migrate(currentData: Preferences): Preferences {
        val prefs = currentData.toMutablePreferences()
        prefs[SettingsStore.ASSISTANTS] = enableMemoryForAll(
            prefs[SettingsStore.ASSISTANTS] ?: "[]"
        )
        prefs[SettingsStore.VERSION] = 5
        return prefs.toPreferences()
    }

    override suspend fun cleanUp() {}
}

internal fun enableMemoryForAll(assistantsJson: String): String {
    return runCatching {
        val root = JsonInstant.parseToJsonElement(assistantsJson) as? JsonArray
            ?: return@runCatching assistantsJson
        val migrated = JsonArray(
            root.map { el ->
                val obj = el as? JsonObject ?: return@map el
                if ((obj["enableMemory"] as? JsonPrimitive)?.content == "true") return@map el
                JsonObject(obj.toMutableMap().apply { put("enableMemory", JsonPrimitive(true)) })
            }
        )
        JsonInstant.encodeToString(migrated)
    }.getOrElse { assistantsJson }
}
