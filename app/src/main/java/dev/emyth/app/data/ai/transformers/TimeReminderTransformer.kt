/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.data.ai.transformers

import kotlin.time.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import me.rerere.ai.core.MessageRole
import me.rerere.ai.ui.UIMessage
import dev.emyth.app.utils.toLocalDateTime
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale
import kotlin.time.toJavaInstant

private const val TIME_GAP_THRESHOLD_SECONDS = 3600L // 1 小时

/**
 * 时间提醒注入转换器
 *
 * 在时间间隔较大的消息之前自动注入 <time_reminder>，帮助 AI 了解对话的时间间隔
 */
object TimeReminderTransformer : InputMessageTransformer {
    override suspend fun transform(
        ctx: TransformerContext,
        messages: List<UIMessage>,
    ): List<UIMessage> {
        if (!ctx.assistant.enableTimeReminder) return messages
        return applyTimeReminder(messages)
    }
}

/**
 * 时间提醒注入。
 *
 * 原实现会在历史中段插入 <time_reminder> 消息，还会改写「第一次出现的那条」——
 * 这两件事都会让其后所有前缀每轮失效，缓存命中率直接崩掉。
 * 现在只做末尾注入：历史原封不动，时间信息挂在本轮最后一条上。
 */
internal fun applyTimeReminder(messages: List<UIMessage>): List<UIMessage> {
    val tz = TimeZone.currentSystemDefault()
    val tail = messages.lastOrNull()

    // 只有末尾是用户消息时才注入，避免打断工具续跑（其末尾为 assistant/tool）
    if (tail == null || tail.role != MessageRole.USER) return messages

    val currInstant = tail.createdAt.toInstant(tz)
    val prevInstant = messages.getOrNull(messages.lastIndex - 1)
        ?.createdAt?.toInstant(tz)
    val gapSeconds = prevInstant?.let { (currInstant - it).inWholeSeconds }

    // 间隔不到一小时就不再重复报时：时间信息本就几乎没变化，
    // 少写一段就等于多留一段可复用的前缀。
    val needsReminder = gapSeconds == null || gapSeconds > TIME_GAP_THRESHOLD_SECONDS
    if (!needsReminder) return messages

    val reminder = buildTimeReminderMessage(gapSeconds, currInstant)
    return messages.toMutableList().apply {
        this[lastIndex] = tail.copy(parts = tail.parts + reminder.parts)
    }
}

private fun buildTimeReminderMessage(gapSeconds: Long?, instant: Instant): UIMessage {
    val javaInstant = instant.toJavaInstant()
    val dayOfWeek = javaInstant.atZone(ZoneId.systemDefault()).dayOfWeek
        .getDisplayName(TextStyle.FULL, Locale.getDefault())
    val timeStr = javaInstant.toLocalDateTime()
    val content = if (gapSeconds != null) {
        val gapText = formatGap(gapSeconds)
        "<time_reminder>Current time: $dayOfWeek, $timeStr ($gapText since last message)</time_reminder>"
    } else {
        "<time_reminder>Current time: $dayOfWeek, $timeStr</time_reminder>"
    }
    return UIMessage.user(content)
}

private fun formatGap(seconds: Long): String {
    return when {
        seconds < 3600 -> "${seconds / 60} min"
        seconds < 86400 -> "${seconds / 3600} h"
        else -> "${seconds / 86400} d"
    }
}
