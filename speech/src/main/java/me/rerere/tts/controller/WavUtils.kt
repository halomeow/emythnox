/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package me.rerere.tts.controller

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

internal fun pcmToWav(
    pcm: ByteArray,
    sampleRate: Int,
    channels: Int = 1,
    bitsPerSample: Int = 16
): ByteArray {
    val byteRate = sampleRate * channels * bitsPerSample / 8
    val out = ByteArrayOutputStream()
    with(out) {
        write("RIFF".toByteArray())
        write(intToBytes(36 + pcm.size))
        write("WAVE".toByteArray())
        write("fmt ".toByteArray())
        write(intToBytes(16))
        write(shortToBytes(1))
        write(shortToBytes(channels.toShort()))
        write(intToBytes(sampleRate))
        write(intToBytes(byteRate))
        write(shortToBytes((channels * bitsPerSample / 8).toShort()))
        write(shortToBytes(bitsPerSample.toShort()))
        write("data".toByteArray())
        write(intToBytes(pcm.size))
        write(pcm)
    }
    return out.toByteArray()
}

internal fun intToBytes(value: Int) = byteArrayOf(
    (value and 0xFF).toByte(),
    ((value shr 8) and 0xFF).toByte(),
    ((value shr 16) and 0xFF).toByte(),
    ((value shr 24) and 0xFF).toByte()
)

internal fun shortToBytes(value: Short) = byteArrayOf(
    (value.toInt() and 0xFF).toByte(),
    ((value.toInt() shr 8) and 0xFF).toByte()
)

data class WavPcm(
    val pcm: ByteArray,
    val sampleRate: Int,
    val channels: Int,
    val bitsPerSample: Int,
)

/**
 * 从 WAV 字节中拆出 PCM 数据与格式参数；解析失败返回 null。
 */
internal fun parseWav(bytes: ByteArray): WavPcm? {
    if (bytes.size < 44) return null
    if (String(bytes, 0, 4) != "RIFF" || String(bytes, 8, 4) != "WAVE") return null
    var offset = 12
    var channels = 1
    var sampleRate = 24000
    var bitsPerSample = 16
    while (offset + 8 <= bytes.size) {
        val chunkId = String(bytes, offset, 4)
        val chunkSize = ByteBuffer.wrap(bytes, offset + 4, 4).order(ByteOrder.LITTLE_ENDIAN).int
        if (chunkId == "fmt " && offset + 24 <= bytes.size) {
            channels = ByteBuffer.wrap(bytes, offset + 10, 2).order(ByteOrder.LITTLE_ENDIAN).short.toInt()
            sampleRate = ByteBuffer.wrap(bytes, offset + 12, 4).order(ByteOrder.LITTLE_ENDIAN).int
            bitsPerSample = ByteBuffer.wrap(bytes, offset + 22, 2).order(ByteOrder.LITTLE_ENDIAN).short.toInt()
        }
        if (chunkId == "data") {
            val dataStart = offset + 8
            val end = minOf(dataStart + chunkSize, bytes.size)
            if (end <= dataStart) return null
            return WavPcm(
                pcm = bytes.copyOfRange(dataStart, end),
                sampleRate = sampleRate,
                channels = channels.coerceAtLeast(1),
                bitsPerSample = bitsPerSample.coerceAtLeast(8),
            )
        }
        offset += 8 + chunkSize + (chunkSize and 1)
    }
    return null
}
