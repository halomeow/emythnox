/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.data.datastore

import kotlinx.serialization.Serializable

/**
 * 雾室（氛围声）的设置。
 *
 * 只有"上次听的是哪张唱片、每层多响、总音量"这三件事需要记住；
 * 声音本身不落地——它是现场合成的，没有音频文件要存。
 */
@Serializable
data class AmbientSetting(
    /** 上次选中的唱片 id，见 AmbientRecipes */
    val recipeId: String = "rain",
    /** 每层权重覆盖值：只有用户动过的层才会写进来 */
    val gains: Map<String, Float> = emptyMap(),
    /** 总音量 0..1 */
    val master: Float = 0.55f,
    /** 进雾室时自动响起（默认关，避免一进页面就出声） */
    val autoStart: Boolean = false,
    /** 放歌时是否让氛围自动让一点（ducking） */
    val duckWithMusic: Boolean = true,
)
