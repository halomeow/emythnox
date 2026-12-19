/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package me.rerere.tts.provider.providers

import android.content.Context
import android.util.Log
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import me.rerere.tts.model.AudioChunk
import me.rerere.tts.model.AudioFormat
import me.rerere.tts.model.TTSRequest
import me.rerere.tts.provider.TTSProvider
import me.rerere.tts.provider.TTSProviderSetting
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val TAG = "MossTTSProvider"

/**
 * MOSS 语音生成: POST {baseUrl}/audio/speech
 * 请求体: model / input / voice_id / response_format=mp3 / delivery_method=audio
 * - input 原样透传, 不转义不过滤, 保留 [pause x.xs]
 * - delivery_method=audio 直接返回音频二进制; 若响应是 application/json 则解析 url 再带鉴权下载
 * - 任何失败都带上状态码与响应体片段抛出, 便于 UI 展示
 */
class MossTTSProvider : TTSProvider<TTSProviderSetting.Moss> {
    private val httpClient = OkHttpClient.Builder()
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    override fun generateSpeech(
        context: Context,
        providerSetting: TTSProviderSetting.Moss,
        request: TTSRequest
    ): Flow<AudioChunk> = flow {
        val baseUrl = providerSetting.baseUrl.trimEnd('/')
        if (providerSetting.voiceId.isBlank()) {
            throw Exception("MOSS TTS 缺少 voice_id：请在语音设置里填写 MOSS 音色 ID")
        }
        val requestBody = JSONObject().apply {
            put("model", providerSetting.model.ifBlank { "moss-tts-1.5-flash" })
            put("input", request.text)
            put("voice_id", providerSetting.voiceId)
            put("response_format", "mp3")
            put("delivery_method", "audio")
        }

        Log.i(TAG, "generateSpeech: url=$baseUrl/audio/speech body=$requestBody")

        val httpRequest = Request.Builder()
            .url("$baseUrl/audio/speech")
            .addHeader("Authorization", "Bearer ${providerSetting.apiKey}")
            .addHeader("Content-Type", "application/json")
            .post(requestBody.toString().toRequestBody("application/json".toMediaType()))
            .build()

        val response = try {
            httpClient.newCall(httpRequest).execute()
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            throw Exception("MOSS TTS 网络请求失败: ${e.message}", e)
        }

        response.use { resp ->
            if (!resp.isSuccessful) {
                val errorBody = try {
                    resp.body.string().take(400)
                } catch (e: Exception) {
                    ""
                }
                Log.e(TAG, "MOSS TTS failed: ${resp.code} ${resp.message}, body=$errorBody")
                throw Exception("MOSS TTS 请求失败: HTTP ${resp.code} ${resp.message} $errorBody")
            }

            val contentType = resp.header("Content-Type").orEmpty()
            val bytes: ByteArray = if (contentType.contains("json", ignoreCase = true)) {
                val body = resp.body.string()
                val audioUrl = try {
                    JSONObject(body).optString("url")
                } catch (e: Exception) {
                    ""
                }
                if (audioUrl.isBlank()) {
                    Log.e(TAG, "MOSS TTS json without url: ${body.take(400)}")
                    throw Exception("MOSS TTS 返回 JSON 但没有 url 字段: ${body.take(400)}")
                }
                val audioRequest = Request.Builder()
                    .url(audioUrl)
                    .addHeader("Authorization", "Bearer ${providerSetting.apiKey}")
                    .build()
                val audioResp = httpClient.newCall(audioRequest).execute()
                audioResp.use { a ->
                    if (!a.isSuccessful) {
                        val b = try { a.body.string().take(400) } catch (e: Exception) { "" }
                        throw Exception("MOSS TTS 下载音频失败: HTTP ${a.code} ${a.message} $b")
                    }
                    a.body.bytes()
                }
            } else {
                resp.body.bytes()
            }

            if (bytes.isEmpty()) {
                throw Exception("MOSS TTS 返回空音频 (Content-Type=$contentType)")
            }

            emit(
                AudioChunk(
                    data = bytes,
                    format = AudioFormat.MP3,
                    isLast = true,
                    metadata = mapOf(
                        "provider" to "moss",
                        "model" to providerSetting.model,
                        "voice" to providerSetting.voiceId
                    )
                )
            )
        }
    }
}
