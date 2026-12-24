/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.data.service

import dev.emyth.app.data.db.entity.MemoryTagEntity

/**
 * 记忆 → 心潮：一条记忆被想起时，它勾动的是哪股驱力。
 *
 * 心潮 3.4.1 的 `/v1/drive-memory` 只认 12 个驱力键（possess / monitor / crave /
 * share / libido / curiosity / boredom / social / duty / reflection / grieve / anger），
 * 传别的会被静默丢掉。这里用记忆的四轴标签做确定性映射，不猜、不调模型：
 *
 * - 情绪轴优先：难过类 → grieve，生气类 → anger，喜欢/期待类 → crave。
 * - 其次主题轴：工作/学习/技术/计划 → duty，娱乐/音乐/电影/游戏 → share，
 *   生活/健康 → monitor。
 * - 有人物标签 → monitor（想起某人 = 惦记）。
 * - 都没有 → reflection（想起一件旧事，本身就是沉淀）。
 */
object MemoryDriveBridge {

    private val GRIEVE = setOf("难过", "伤心", "失去", "孤独", "委屈", "害怕", "焦虑", "累", "压力")
    private val ANGER = setOf("生气", "烦躁", "讨厌", "烦", "不满")
    private val CRAVE = setOf("喜欢", "开心", "高兴", "期待", "感动", "满足", "兴奋")

    private val DUTY = setOf("工作", "学习", "技术", "计划", "代码", "项目")
    private val SHARE = setOf("娱乐", "音乐", "电影", "游戏", "生活", "旅行")
    private val MONITOR = setOf("健康", "日常", "家人", "朋友")

    /** 从标签里定一个驱力键；顺序即优先级 */
    fun driveFor(tags: List<MemoryTagEntity>): String {
        val byAxis = tags.groupBy { it.axis }

        byAxis[MemoryTagger.AXIS_EMOTION]?.map { it.tag }?.forEach { tag ->
            when {
                tag in GRIEVE -> return "grieve"
                tag in ANGER -> return "anger"
                tag in CRAVE -> return "crave"
            }
        }

        byAxis[MemoryTagger.AXIS_TOPIC]?.map { it.tag }?.forEach { tag ->
            when {
                tag in DUTY -> return "duty"
                tag in SHARE -> return "share"
                tag in MONITOR -> return "monitor"
            }
        }

        if (!byAxis[MemoryTagger.AXIS_PERSON].isNullOrEmpty()) return "monitor"

        return "reflection"
    }
}
