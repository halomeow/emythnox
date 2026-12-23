/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.data.datastore.migration

import androidx.datastore.core.DataMigration
import androidx.datastore.preferences.core.Preferences
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import dev.emyth.app.data.datastore.SettingsStore
import dev.emyth.app.utils.JsonInstant

/**
 * V4：给存量助手补上工作间（workshop）工具。
 *
 * LocalToolOption.Workshop 只进了新建助手的默认值，老助手看不到这个工具。
 * 迁移只跑一次（version < 4），之后用户手动关掉不会被重新打开。
 */
class PreferenceStoreV4Migration : DataMigration<Preferences> {
    override suspend fun shouldMigrate(currentData: Preferences): Boolean {
        val version = currentData[SettingsStore.VERSION]
        return version == null || version < 4
    }

    override suspend fun migrate(currentData: Preferences): Preferences {
        val prefs = currentData.toMutablePreferences()
        val raw = prefs[SettingsStore.ASSISTANTS] ?: "[]"
        prefs[SettingsStore.ASSISTANTS] = addWorkshopTool(raw)
        prefs[SettingsStore.VERSION] = 4
        return prefs.toPreferences()
    }

    override suspend fun cleanUp() {}
}

internal fun addWorkshopTool(assistantsJson: String): String {
    return runCatching {
        val root = JsonInstant.parseToJsonElement(assistantsJson) as? JsonArray
            ?: return@runCatching assistantsJson
        val migrated = JsonArray(
            root.map { el ->
                val obj = el as? JsonObject ?: return@map el
                val tools = obj["localTools"] as? JsonArray
                val hasWorkshop = tools?.any { tool ->
                    val o = tool as? JsonObject ?: return@any false
                    (o["type"] as? JsonPrimitive)?.content == "workshop"
                } == true
                if (hasWorkshop) return@map el
                val newTools = JsonArray(
                    (tools ?: JsonArray(emptyList())) + JsonObject(
                        mapOf("type" to JsonPrimitive("workshop"))
                    )
                )
                JsonObject(obj.toMutableMap().apply { put("localTools", newTools) })
            }
        )
        JsonInstant.encodeToString(migrated)
    }.getOrElse { assistantsJson }
}
