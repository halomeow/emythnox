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
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.net.HttpURLConnection
import java.net.URL

private const val TAG = "XinchaoClient"

/** 一股驱力 */
data class XinchaoDrive(
    val key: String,
    val name: String,
    /** 静 / 平 / 涨 / 涌 / 落 */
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
    /** 情绪坐标：3.x 在 state.emotion，融合版在 recentDreams[0].mood */
    val mood: XinchaoMood = XinchaoMood(),
    /** 最近一场梦的余韵：醒来后残留的一句话 */
    val dreamResidue: String = "",
)

/** 梦境的情绪坐标。 */
@kotlinx.serialization.Serializable
data class XinchaoMood(
    val valence: Double = 0.0,
    val arousal: Double = 0.0,
)

/**
 * 此刻快照压成 UI 用的稳定结构，写进消息 metadata。
 *
 * 只留要画的几样：情绪坐标、驱力名与档位、梦境余韵、状态（醒/睡）。
 * 带 `v` 版本号——心潮换契约时只改生产端，历史消息和 UI 都不用动。
 */
fun XinchaoNow.toSnapshotJson(): JsonObject = buildJsonObject {
    put("v", 1)
    put("valence", mood.valence)
    put("arousal", mood.arousal)
    put("at", System.currentTimeMillis())
    if (consciousness.isNotBlank()) put("consciousness", consciousness)
    if (dreamResidue.isNotBlank()) put("residue", dreamResidue)
    put("drives", buildJsonArray {
        drives.take(6).forEach { d ->
            addJsonObject {
                put("key", d.key)
                put("name", d.name)
                put("level", d.level)
            }
        }
    })
}

/**
 * 心潮动态心智客户端（对齐公开版 3.4.1 契约）。
 *
 * 心潮跑在本机（proot 里的 node 服务），默认监听 127.0.0.1:18110。
 * 它没起来或连不上时一律返回 available=false，调用方按「没有状态」处理，
 * 不能因为一个可选的状态层拖垮聊天主链路。
 *
 * 3.4.1 与本项目早期所接的融合版「心潮·念」差别：
 * - `/v1/now` 只给文本块，`ok:false` 有五种原因（没结算过、状态过期、驱力越界、
 *   驱力全饱和、驱力全平），拿不到就当没有状态；
 * - 驱力要单独取 `/v1/drives`（短名、档位、来由，不给小数）；
 * - 情绪在 `/v1/state` 的顶层 `emotion`，不在梦境条目里；
 * - 没有小屋（cabin）与看板令牌那一套；
 * - `conversation-event` 不接受聊天正文，只认 `interactionType`。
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
                // ok:false 时服务端给的是空 text + reason，直接按「没有」处理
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

        // 情绪：3.x 在顶层 emotion；老版本（融合版）挂在最近一场梦的 mood 里，留个回落
        val emotionObj = state?.get("emotion") as? JsonObject
        val recentDream = (state?.get("recentDreams") as? JsonArray)
            ?.lastOrNull() as? JsonObject
        val legacyMood = recentDream?.get("mood") as? JsonObject
        val moodSource = emotionObj ?: legacyMood

        XinchaoNow(
            available = nowText.isNotBlank() || drives.isNotEmpty(),
            text = nowText,
            drives = drives,
            consciousness = state?.get("consciousness")?.jsonPrimitive?.contentOrNull.orEmpty(),
            revision = state?.get("revision")?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: 0,
            mood = XinchaoMood(
                valence = moodSource?.get("valence")?.jsonPrimitive?.contentOrNull?.toDoubleOrNull() ?: 0.0,
                arousal = moodSource?.get("arousal")?.jsonPrimitive?.contentOrNull?.toDoubleOrNull() ?: 0.0,
            ),
            dreamResidue = recentDream?.get("residue")?.jsonPrimitive?.contentOrNull.orEmpty(),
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

    /**
     * 上报一次互动，把这次碰面的性质告诉它。
     *
     * 3.x 明确不接受聊天正文，只认类型；类型取错会被当成「没有互动」，
     * 所以这里给的是白名单里的词，其余一律退回 companionship。
     */
    suspend fun event(interactionType: String = "companionship"): Result<String> = withContext(Dispatchers.IO) {
        val cfg = settingsStore.settingsFlow.value.xinchaoSetting
        if (!cfg.enabled || cfg.endpoint.isBlank()) return@withContext Result.failure(IllegalStateException("心潮未开启"))
        val type = interactionType.takeIf { it in INTERACTION_TYPES } ?: "companionship"
        runCatching {
            val body = buildJsonObject {
                put("eventId", java.util.UUID.randomUUID().toString())
                put("interactionType", type)
            }.toString()
            post(cfg.endpoint.trimEnd('/') + "/v1/conversation-event", cfg.token, body)
            "已回传这次互动：$type"
        }
    }

    /** 摸一下 /health：服务端这个口不校验令牌，只回 ok 与版本 */
    suspend fun health(): Boolean = withContext(Dispatchers.IO) {
        val cfg = settingsStore.settingsFlow.value.xinchaoSetting
        if (cfg.endpoint.isBlank()) return@withContext false
        runCatching {
            val obj = get("${cfg.endpoint.trimEnd('/')}/health", token = "")
            obj["ok"]?.jsonPrimitive?.contentOrNull == "true"
        }.getOrDefault(false)
    }

    /** 只刷新在场时间，不上传任何正文 */
    suspend fun heartbeat(): Result<Unit> = withContext(Dispatchers.IO) {
        val cfg = settingsStore.settingsFlow.value.xinchaoSetting
        if (!cfg.enabled || cfg.endpoint.isBlank()) return@withContext Result.failure(IllegalStateException("心潮未开启"))
        runCatching {
            post("${cfg.endpoint.trimEnd('/')}/v1/heartbeat", cfg.token, body = "{}")
            Unit
        }
    }

    /**
     * 记忆桥：本地记忆库浮现了一条、勾动了某股驱力时调这里。
     *
     * 心潮会把这条记忆记成那股驱力的「来由」——此后「此刻」里那股驱力会带上
     * 「想起 …」，AI 自己读得出是记忆在动它的情绪。
     */
    suspend fun driveMemory(
        drive: String,
        text: String,
        date: String? = null,
        id: String? = null,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val cfg = settingsStore.settingsFlow.value.xinchaoSetting
        if (!cfg.enabled || cfg.endpoint.isBlank()) return@withContext Result.failure(IllegalStateException("心潮未开启"))
        if (drive.isBlank() || text.isBlank()) return@withContext Result.failure(IllegalArgumentException("drive/text 不能为空"))
        runCatching {
            val body = buildJsonObject {
                put("drive", drive)
                put("text", text)
                date?.let { put("date", it) }
                id?.let { put("id", it) }
            }.toString()
            post(cfg.endpoint.trimEnd('/') + "/v1/drive-memory", cfg.token, body)
            Unit
        }
    }

    /**
     * 从用户这一句里猜这轮算什么互动。
     *
     * 3.x 的 conversation-event 不收正文，只收类型；离线猜一遍比什么都不发强，
     * 猜不出就不发——宁可少记，也不要让驱力被随机词搅乱。
     */
    fun guessInteractionType(text: String): String? {
        val t = text.lowercase()
        fun any(vararg words: String) = words.any { t.contains(it) }
        return when {
            any("讨厌", "生气", "别理我", "吵架", "滚", "闭嘴", "烦死") -> "conflict"
            any("走了", "去世", "离开", "分手", "再见了", "不在了", "葬礼") -> "loss"
            any("对不起", "抱歉", "和好", "原谅", "我错了") -> "reconciliation"
            any("喜欢你", "抱抱", "想你", "爱你", "亲亲", "摸摸头") -> "affection"
            any("只有你", "秘密", "睡不着", "心跳", "害羞", "只告诉你") -> "intimacy"
            any("发现", "原来", "竟然", "没想到", "学到了") -> "discovery"
            any("做完了", "完成了", "搞定", "修好", "编译", "上线", "跑通了") -> "task_progress"
            any("我在想", "反思", "后悔", "意识到", "想了想") -> "reflection"
            any("在吗", "陪我", "一起", "晚安", "早安", "聊天", "在不在") -> "companionship"
            t.length >= 12 -> "sharing"
            else -> null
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

    private fun post(url: String, token: String, body: String = "{}", method: String = "POST"): JsonObject {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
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

    companion object {
        /** 3.x 接受的互动类型（engine.js INTERACTION_TYPES） */
        val INTERACTION_TYPES = listOf(
            "companionship", "affection", "intimacy", "sharing", "discovery",
            "task_progress", "reflection", "conflict", "loss", "reconciliation",
        )
    }
}
