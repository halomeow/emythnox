/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.utils

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.URL

/**
 * 把一条语音条下载到玩具箱：/storage/emulated/0/rikanox/语音/。
 * 支持 file://、裸路径和 http(s) 远程地址。重名自动加序号。
 */
object VoiceExport {
    private const val ROOT = "/storage/emulated/0/rikanox"
    private const val FOLDER = "语音"

    suspend fun exportVoice(context: Context, url: String, baseName: String = "voice"): File = withContext(Dispatchers.IO) {
        val dir = File(ROOT, FOLDER).apply { mkdirs() }
        val clean = baseName.trim().ifBlank { "voice" }.replace(Regex("[\\\\/:*?\"<>|]"), "_")
        val ext = guessExt(url)
        var file = File(dir, "$clean.$ext")
        var index = 2
        while (file.exists()) {
            file = File(dir, "${clean}_${index}.$ext")
            index++
        }
        val bytes = readBytes(context, url)
        FileOutputStream(file).use { it.write(bytes) }
        file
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
