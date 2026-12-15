/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package me.rerere.ai.ui

import kotlinx.serialization.Serializable

@Serializable
data class ImageGenerationResult(
    val items: List<ImageGenerationItem>, // 一个item代表一个图片
)

@Serializable
data class ImageGenerationItem(
    val data: String,
    val mimeType: String,
)

@Serializable
enum class ImageAspectRatio(val size: String) {
    S1536x2752("1536x2752"),
    S1696x2528("1696x2528"),
    S1792x2400("1792x2400"),
    S2048x2048("2048x2048"),
    S2400x1792("2400x1792"),
    S2528x1696("2528x1696"),
    S2752x1536("2752x1536"),
    AUTO("auto")
}
