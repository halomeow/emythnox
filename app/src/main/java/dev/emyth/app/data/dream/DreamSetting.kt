/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.data.dream

import kotlinx.serialization.Serializable

/**
 * 梦乡设置。
 *
 * 梦乡不是"记得住的日志"，而是睡眠这件小事本身：到点了它会自己问自己困不困，
 * 睡着以后你说的话它先攒着，醒来再合着一起答；睡着期间它做梦，梦只用留下的那一缕。
 */
@Serializable
data class DreamSetting(
    // 总开关
    val enabled: Boolean = false,
    // 入睡时间（24 小时制）
    val sleepHour: Int = 0,
    val sleepMinute: Int = 30,
    // 入睡时间之后，多久没等到消息（分钟）才开口问自己
    val idleMinutes: Int = 30,
    // 普通消息吵醒的概率（百分比）
    val wakeProbability: Int = 20,
    // 紧急关键词：命中一定吵醒
    val emergencyKeywords: List<String> = DEFAULT_EMERGENCY_KEYWORDS,
    // 梦醒之后，把留下的那一缕喂给心潮（/v1/drive-memory）
    val feedXinchao: Boolean = true,
) {
    companion object {
        val DEFAULT_EMERGENCY_KEYWORDS = listOf(
            "救命", "出事", "难受", "想死", "紧急", "救我", "快回来", "陪我",
        )
    }
}

/** 当前睡眠状态（运行时状态，跟着设置一起落盘） */
@Serializable
data class SleepState(
    val asleep: Boolean = false,
    // 入睡时间戳（用于算睡了多久）
    val sleptAt: Long = 0,
    // 睡着时攒下的、还没回的话
    val pendingMessages: List<String> = emptyList(),
)

/** 一条梦境记录 */
@Serializable
data class Dream(
    val id: String,
    val content: String,
    // 做梦时间戳
    val createdAt: Long,
    // 当时睡了多久（分钟）
    val sleepMinutes: Int,
    // 醒来只记得的这一缕（梦痕）
    val trail: String = "",
    // 是不是噩梦（噩梦会惊醒）
    val nightmare: Boolean = false,
)
