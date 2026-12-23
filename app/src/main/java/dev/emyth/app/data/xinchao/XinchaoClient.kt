/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE
 */

package dev.emyth.app.data.xinchao

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.HttpURLConnection
import java.net.URL

private const val TAG = "XinchaoClient"

/** 一股驱力 */
data class XinchaoDrive(
    val key: String,
    val name: String,
    /** 涨 / 平 / 落 */
    val level: String,
)

/** 「此刻」快照：页面展示与注入共用同一份数据 */
data class XinchaoNow(
    val available: Boolean = false,
    /** 三到六行第一人称状态，直接可注入 */
    val text: String = "",
    val drives: List<XinchaoDrive> = emptyList(),
    val consciousness: String = "",
    val revision: Int = 0,
    val error: String? = null,
)

/**
 * 心潮本地客户端。
 *
 * 心潮跑在本机（proot 里的 node 服务），默认监听 127.0.0.1:18110。
 * 它没起来或连不上时一律返回 available=false，调用方按「没有状态」处理，
 * 不能因为一个可选的状态层拖垮聊天主链路。
 */
class XinchaoClient(
    private val settingsStore: dev.emyth.app.data.datastore.SettingsStore,
) {

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun now(): XinchaoNow = withContext(Dispatchers.IO) {
        val cfg = settingsStore.settingsFlow.value.xinchaoSetting
        if (!cfg.enabled) return@withContext XinchaoNow(available = false, error = "未开启")
        val base = cfg.endpoint.trimEnd('/')
        val token = cfg.token
        if (base.isBlank()) return@withContext XinchaoNow(available = false, error = "地址为空")

        // 「此刻」块和驱力列表分别取；任一失败不影响另一个
        val nowText = runCatching { get("$base/v1/now", token) }
            .onFailure { Log.w(TAG, "now failed", it) }
            .getOrNull()
            ?.let { obj ->
                if (obj["ok"]?.jsonPrimitive?.contentOrNull == "false") ""
                else obj["text"]?.jsonPrimitive?.contentOrNull.orEmpty()
            }
            .orEmpty()

        val drives = runCatching { get("$base/v1/drives", token) }
            .onFailure { Log.w(TAG, "drives failed", it) }
            .getOrNull()
            ?.let { obj ->
                (obj["drives"] as? JsonArray)?.mapNotNull { el ->
                    val o = el as? JsonObject ?: return@mapNotNull null
                    XinchaoDrive(
                        key = o["key"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                        name = o["name"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                        level = o["level"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    )
                }.orEmpty()
            }
            .orEmpty()

        val state = runCatching { get("$base/v1/state", token) }
            .onFailure { Log.w(TAG, "state failed", it) }
            .getOrNull()

        XinchaoNow(
            available = nowText.isNotBlank() || drives.isNotEmpty(),
            text = nowText,
            drives = drives,
            consciousness = state?.get("consciousness")?.jsonPrimitive?.contentOrNull.orEmpty(),
            revision = state?.get("revision")?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: 0,
        )
    }

    /** 手动结算一次：把这段时间该涨的驱力补上 */
    suspend fun settle(): Result<String> = withContext(Dispatchers.IO) {
        val cfg = settingsStore.settingsFlow.value.xinchaoSetting
        if (!cfg.enabled || cfg.endpoint.isBlank()) return@withContext Result.failure(IllegalStateException("心潮未开启"))
        runCatching {
            val obj = post("${cfg.endpoint.trimEnd('/')}/v1/settle", cfg.token)
            val rev = obj["revision"]?.jsonPrimitive?.contentOrNull ?: "?"
            "已结算到 revision $rev"
        }
    }

    /** 告诉她一句话，当作一次真实的对话事件（会抬驱力、改情绪） */
    suspend fun say(text: String): Result<String> = withContext(Dispatchers.IO) {
        val cfg = settingsStore.settingsFlow.value.xinchaoSetting
        if (!cfg.enabled || cfg.endpoint.isBlank()) return@withContext Result.failure(IllegalStateException("心潮未开启"))
        runCatching {
            val body = buildJsonObject {
                put("recent", JsonPrimitive(text))
                put("eventId", JsonPrimitive(java.util.UUID.randomUUID().toString()))
            }.toString()
            post(cfg.endpoint.trimEnd('/') + "/v1/conversation-event", cfg.token, body)
            "已告诉它：" + text
        }
    }

    /** 上报一条互动，让心潮知道刚刚发生过什么 */
    suspend fun reportEvent(kind: String): Result<Unit> = withContext(Dispatchers.IO) {
        val cfg = settingsStore.settingsFlow.value.xinchaoSetting
        if (!cfg.enabled || cfg.endpoint.isBlank()) return@withContext Result.failure(IllegalStateException("心潮未开启"))
        runCatching {
            post("${cfg.endpoint.trimEnd('/')}/v1/heartbeat", cfg.token, body = "")
            Unit
        }
    }

    private fun get(url: String, token: String): JsonObject {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 2000
            readTimeout = 3000
            setRequestProperty("Accept", "application/json")
            if (token.isNotBlank()) setRequestProperty("Authorization", "Bearer $token")
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) error("HTTP $code")
            json.parseToJsonElement(body).jsonObject
        } finally {
            conn.disconnect()
        }
    }

    private fun post(url: String, token: String, body: String = "{}"): JsonObject {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 2000
            readTimeout = 5000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
            if (token.isNotBlank()) setRequestProperty("Authorization", "Bearer $token")
        }
        return try {
            conn.outputStream.use { it.write(body.toByteArray()) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) error("HTTP $code")
            json.parseToJsonElement(text).jsonObject
        } finally {
            conn.disconnect()
        }
    }
}
