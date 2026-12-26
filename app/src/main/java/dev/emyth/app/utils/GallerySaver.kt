/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.utils

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import java.io.File
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

private const val TAG = "GallerySaver"

/** 相册里的目录名：系统相册会显示成 "AI图片生成" */
private const val GALLERY_FOLDER = "AI图片生成"

/**
 * 把图片存进系统相册。
 *
 * 只往应用私有目录写文件的话，系统相册根本看不到这张图；
 * 必须经 MediaStore.Images.Media 登记，才会在相册里出现并有缩略图。
 *
 * 网络地址会先下载到 cacheDir 再入库；断网时返回失败，不会抛到调用方。
 */
fun saveToGallery(
    context: Context,
    source: String,
    displayName: String? = null,
): Result<String> {
    return runCatching {
        val local = resolveLocalFile(context, source)
        val bytes = local.readBytes()
        if (bytes.isEmpty()) error("图片内容为空")

        // 生图接口回来的可能是 jpg / webp，一律按 png 登记会让相册认不出类型
        val mime = sniffImageMime(bytes)
        val ext = when (mime) {
            "image/jpeg" -> "jpg"
            "image/webp" -> "webp"
            else -> "png"
        }
        val name = sanitizeImageName(displayName?.takeIf { it.isNotBlank() } ?: local.name, ext)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            saveViaMediaStore(context, bytes, mime, name)
        } else {
            saveViaPublicDir(context, bytes, name)
        }
    }.onFailure {
        Log.e(TAG, "saveToGallery failed: $source", it)
    }
}

/** 源是本地文件时直接用 */
fun saveToGallery(
    context: Context,
    file: File,
    displayName: String? = null,
): Result<String> {
    return runCatching {
        val bytes = file.readBytes()
        if (bytes.isEmpty()) error("图片内容为空")
        val mime = sniffImageMime(bytes)
        val ext = when (mime) {
            "image/jpeg" -> "jpg"
            "image/webp" -> "webp"
            else -> "png"
        }
        val name = sanitizeImageName(displayName?.takeIf { it.isNotBlank() } ?: file.name, ext)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            saveViaMediaStore(context, bytes, mime, name)
        } else {
            saveViaPublicDir(context, bytes, name)
        }
    }.onFailure {
        Log.e(TAG, "saveToGallery failed: ${file.path}", it)
    }
}

/** 源可能是本地路径、file:// 或 http(s) 链接；网络链接先落到 cacheDir */
private fun resolveLocalFile(context: Context, source: String): File {
    if (source.startsWith("http://") || source.startsWith("https://")) {
        return downloadToCache(context, source)
    }
    val path = if (source.startsWith("file://")) {
        Uri.parse(source).path ?: error("无法解析图片地址: $source")
    } else {
        source
    }
    val file = File(path)
    if (!file.exists()) error("图片文件不存在: $path")
    return file
}

private fun downloadToCache(context: Context, url: String): File {
    val connection = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 15_000
        readTimeout = 30_000
    }
    try {
        if (connection.responseCode != HttpURLConnection.HTTP_OK) {
            error("下载图片失败: HTTP ${connection.responseCode}")
        }
        val target = File(context.cacheDir, "gallery_${System.currentTimeMillis()}.img")
        connection.inputStream.use { input: InputStream ->
            target.outputStream().use { out -> input.copyTo(out) }
        }
        return target
    } finally {
        connection.disconnect()
    }
}

private fun saveViaMediaStore(
    context: Context,
    bytes: ByteArray,
    mime: String,
    displayName: String,
): String {
    val resolver = context.contentResolver
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
        put(MediaStore.Images.Media.MIME_TYPE, mime)
        put(
            MediaStore.Images.Media.RELATIVE_PATH,
            "${Environment.DIRECTORY_PICTURES}/$GALLERY_FOLDER"
        )
        put(MediaStore.Images.Media.IS_PENDING, 1)
    }
    val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        ?: error("系统相册没有接受这张图片")

    try {
        resolver.openOutputStream(uri)?.use { out ->
            out.write(bytes)
            out.flush()
        } ?: error("系统相册打不开这张图片")
    } catch (e: Exception) {
        // 写失败要清掉占位，否则相册里会留下一条空条目
        runCatching { resolver.delete(uri, null, null) }
        throw e
    }

    // 写完再放出去，相册立刻就能扫到并生成缩略图
    resolver.update(
        uri,
        ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) },
        null,
        null
    )
    return uri.toString()
}

private fun saveViaPublicDir(
    context: Context,
    bytes: ByteArray,
    displayName: String,
): String {
    @Suppress("DEPRECATION")
    val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
    @Suppress("DEPRECATION")
    val album = File(dir, GALLERY_FOLDER)
    if (!album.exists()) album.mkdirs()
    val target = File(album, displayName)
    target.writeBytes(bytes)

    val scanIntent = android.content.Intent(android.content.Intent.ACTION_MEDIA_SCANNER_SCAN_FILE)
    scanIntent.data = Uri.fromFile(target)
    context.sendBroadcast(scanIntent)
    return target.absolutePath
}

/** 按真实字节头判断图片类型，避免相册按错误的 MIME 收录 */
fun sniffImageMime(bytes: ByteArray): String = when {
    bytes.size > 3 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() -> "image/jpeg"
    bytes.size > 8 && bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() -> "image/png"
    bytes.size > 12 && bytes[0] == 'R'.code.toByte() && bytes[8] == 'W'.code.toByte() -> "image/webp"
    else -> "image/png"
}

/** 文件名里可能带模型名（Qwen/Qwen-Image-2.1），MediaStore 不接受路径分隔符 */
private fun sanitizeImageName(name: String, ext: String): String {
    val base = name.substringBeforeLast('.', name).substringAfterLast('/')
    val cleaned = base.replace(Regex("[^A-Za-z0-9_\\-\\u4e00-\\u9fa5]"), "_")
        .trim('_')
        .take(60)
    return "${cleaned.ifBlank { "Silvermint" }}.$ext"
}
