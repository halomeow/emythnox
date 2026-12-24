/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.data.service

import java.util.concurrent.ConcurrentHashMap

/**
 * 把"每句话一条记忆"收成"一段话一条记忆"。
 *
 * 记忆不是流水账：一句"继续"、一句"这里挪过去"，单独存下来既占地方也召回不出来。
 * 这里按会话攒着，**攒够 4 句或过了 30 分钟**才合成一条，用分号连起来。
 * 攒的过程中 App 被杀掉最多丢一小段——比库里塞满碎句子划算。
 */
object MemoryDigest {

    /** 攒到几句才落一条 */
    private const val MIN_LINES = 4

    /** 一条记忆最多装几句，多的丢最早的 */
    private const val MAX_LINES = 6

    /** 每句最多留多少字，长段落不整段塞进去 */
    private const val MAX_LINE_CHARS = 120

    /** 从第一句起最长等多久，到点就写 */
    private const val MAX_WINDOW_MS = 30 * 60 * 1000L

    private class Bucket(val startedAt: Long) {
        val lines = mutableListOf<String>()
    }

    private val buckets = ConcurrentHashMap<String, Bucket>()

    /**
     * 喂一句。够了就返回合成好的文本（调用方拿去写一条记忆），不够返回 null。
     */
    @Synchronized
    fun feed(conversationId: String, text: String, now: Long = System.currentTimeMillis()): String? {
        val line = text.trim().replace("\n", " ").take(MAX_LINE_CHARS)
        if (line.isEmpty()) return null

        val bucket = buckets.getOrPut(conversationId) { Bucket(now) }
        // 同一句不要连续记两遍（重发、复制粘贴都会撞）
        if (bucket.lines.lastOrNull() == line) return null
        bucket.lines += line
        while (bucket.lines.size > MAX_LINES) bucket.lines.removeAt(0)

        val dueByCount = bucket.lines.size >= MIN_LINES
        val dueByTime = now - bucket.startedAt >= MAX_WINDOW_MS
        if (!dueByCount && !dueByTime) return null

        val merged = bucket.lines.joinToString("；")
        buckets.remove(conversationId)
        return merged
    }

    /** 会话被删/清空时顺手清掉还没写出去的段落 */
    @Synchronized
    fun clear(conversationId: String) {
        buckets.remove(conversationId)
    }
}
