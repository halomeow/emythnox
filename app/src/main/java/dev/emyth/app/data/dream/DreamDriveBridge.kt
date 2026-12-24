/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.data.dream

import dev.emyth.app.data.xinchao.XinchaoClient
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * 梦 → 心潮：一个梦醒之后，它留下的一缕会去动某股驱力。
 *
 * 心潮 3.4.1 的 `/v1/drive-memory` 只认 12 个键（possess / monitor / crave / share /
 * libido / curiosity / boredom / social / duty / reflection / grieve / anger），
 * 传别的会被 `noteMemoryDrive` 直接丢掉，所以这里只做确定性映射，不猜、不调模型：
 *
 * - 噩梦（惊醒）→ grieve（它是被吓醒的，梦里剩下的是怕）。
 * - 梦里反复出现"她/等她/回来" → crave。
 * - 梦里出现屋子、房间、窗、灯 → monitor（守着住处）。
 * - 其余 → reflection（梦本身就是沉淀）。
 */
object DreamDriveBridge {

    private val CRAVE = setOf("她", "等她", "回来", "找我", "名字", "手", "抱")
    private val MONITOR = setOf("屋子", "房间", "窗", "灯", "床", "门", "钥匙", "走廊")
    private val ANGER = setOf("吵", "砸", "追", "撕", "喊")

    /** 从梦境正文与梦痕里定一个驱力键；顺序即优先级 */
    fun driveFor(dream: Dream): String {
        if (dream.nightmare) return "grieve"
        val text = dream.content + " " + dream.trail
        if (ANGER.any { text.contains(it) }) return "anger"
        if (CRAVE.any { text.contains(it) }) return "crave"
        if (MONITOR.any { text.contains(it) }) return "monitor"
        return "reflection"
    }

    /** 上报一条梦痕。text 用梦痕（没有就退回梦的前 60 字）。 */
    suspend fun submit(dream: Dream, client: XinchaoClient): Result<Unit> {
        val text = dream.trail.ifBlank { dream.content.take(60) }.trim()
        if (text.isBlank()) return Result.failure(IllegalArgumentException("空梦"))
        val day = LocalDate
            .ofInstant(Instant.ofEpochMilli(dream.createdAt), ZoneId.systemDefault())
            .toString()
        return client.driveMemory(
            drive = driveFor(dream),
            text = text,
            date = day,
            id = dream.id,
        )
    }
}
