/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.utils

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.withContext
import me.rerere.tts.model.TTSRequest
import me.rerere.tts.provider.TTSManager
import me.rerere.tts.provider.TTSProviderSetting
import java.io.File
import java.io.FileOutputStream
import java.net.URL

/**
 * 把一条语音下载到玩具箱：/storage/emulated/0/rikanox/语音/。
 *
 * 两条来源统一走这里：
 *   - 通话语音条：已有音频文件（file:// / content:// / http），直接搬过去
 *   - TTS 语音条：只有文本，现场合成一段再存过去
 *
 * 之前 TTS 那条下载是聊天页里现写的一段（自己拼路径、自己判断扩展名），
 * 收藏册那边又是另一段（只认文件）。两处各写各的，TTS 那条经常因为
 * 扩展名判断和文件句柄没关而失败。现在合成与搬运都在这里收口。
 */
object VoiceExport {
    private const val ROOT = "/storage/emulated/0/rikanox"
    private const val FOLDER = "语音"

    /** 合成一段语音并存进玩具箱。 */
    suspend fun exportTts(
        context: Context,
        text: String,
        provider: TTSProviderSetting,
        baseName: String = "voice",
    ): File = withContext(Dispatchers.IO) {
        val clean = text.trim()
        if (clean.isEmpty()) error("没有可朗读的内容")
        val chunks = TTSManager(context).generateSpeech(provider, TTSRequest(clean)).toList()
        if (chunks.isEmpty()) error("合成失败：没有返回音频")
        val data = chunks.flatMap { c -> c.data.toList() }.toByteArray()
        if (data.isEmpty()) error("合成失败：音频为空")
        val ext = when (chunks.last().format.name.lowercase()) {
            "mp3" -> "mp3"
            "wav" -> "wav"
            "ogg" -> "ogg"
            "aac" -> "aac"
            "opus" -> "opus"
            else -> "wav"
        }
        writeToToybox(data, baseName, ext)
    }

    /** 把已有的语音文件搬进玩具箱。 */
    suspend fun exportVoice(context: Context, url: String, baseName: String = "voice"): File =
        withContext(Dispatchers.IO) {
            val bytes = readBytes(context, url)
            writeToToybox(bytes, baseName, guessExt(url))
        }

    /** 写到玩具箱的语音目录，重名自动加序号。 */
    private fun writeToToybox(bytes: ByteArray, baseName: String, ext: String): File {
        val dir = File(ROOT, FOLDER).apply { mkdirs() }
        val clean = baseName.trim().ifBlank { "voice" }.replace(Regex("[\\\\/:*?\"<>|]"), "_")
        var file = File(dir, "$clean.$ext")
        var index = 2
        while (file.exists()) {
            file = File(dir, "${clean}_${index}.$ext")
            index++
        }
        FileOutputStream(file).use { it.write(bytes) }
        return file
    }

    private fun guessExt(url: String): String {
        val path = url.substringBefore('?').substringBefore('#').lowercase()
        val candidate = path.substringAfterLast('.', "")
        return if (candidate in listOf("mp3", "wav", "ogg", "aac", "opus", "m4a", "flac")) candidate else "mp3"
    }

    private fun readBytes(context: Context, url: String): ByteArray {
        return when {
            url.startsWith("file://") -> {
                val uri = Uri.parse(url)
                val path = uri.path ?: error("无效的语音地址")
                File(path).readBytes()
            }
            url.startsWith("content://") -> {
                context.contentResolver.openInputStream(Uri.parse(url))!!.use { it.readBytes() }
            }
            url.startsWith("http://") || url.startsWith("https://") -> {
                val conn = URL(url).openConnection()
                conn.connectTimeout = 15000
                conn.readTimeout = 60000
                conn.getInputStream().use { it.readBytes() }
            }
            url.startsWith("/") -> File(url).readBytes()
            else -> error("不支持的语音地址: $url")
        }
    }
}
