package dev.emyth.app.web

import android.util.Base64
import java.nio.charset.StandardCharsets

/**
 * 手机端生成、电脑端粘贴的连接码。
 *
 * 形式与 emyth-pc `src/pairing.ts` 严格对应：
 * `silvermint://pair/v1/<base64url(JSON{v,e,c,x,n})>`
 * - e：局域网地址（host:port），1–8 个
 * - c：访问口令，可空（服务端未设口令时）
 * - x：过期时间，epoch 秒
 *
 * 只做配对，不承载任何业务数据；口令随码换 JWT 后即作废。
 */
object PairCode {
    const val SCHEME = "silvermint://pair/v1/"
    const val TTL_SECONDS = 600L
    private const val MAX_ENDPOINTS = 8

    fun encode(
        endpoints: List<String>,
        password: String,
        deviceName: String = "",
        nowMs: Long = System.currentTimeMillis(),
    ): String {
        val list = endpoints
            .asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(MAX_ENDPOINTS)
            .joinToString(",") { "\"${escape(it)}\"" }

        val json = buildString {
            append("{\"v\":1,\"e\":[").append(list).append("],")
            append("\"c\":\"").append(escape(password)).append("\",")
            append("\"x\":").append(nowMs / 1000 + TTL_SECONDS)
            if (deviceName.isNotBlank()) {
                append(",\"n\":\"").append(escape(deviceName.take(40))).append("\"")
            }
            append('}')
        }

        val bytes = json.toByteArray(StandardCharsets.UTF_8)
        val body = Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        return SCHEME + body
    }

    private fun escape(raw: String): String =
        raw.replace("\\", "\\\\").replace("\"", "\\\"")
}
