/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.components.rite

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.emyth.app.R
import dev.emyth.app.ui.theme.LocalThemeSkin
import dev.emyth.app.ui.theme.themeFrame

/**
 * 分区分隔。
 *
 * 三种样式，由主题包 skin.shape.dividerStyle 决定：
 *   line  银线（内置默认，和现在一样）
 *   lace  花边（rite_floral_border / rite_lace_band）
 *   beads 珠点（rite_bead_strip）
 *
 * 主题包没写就用 line，行为与之前完全一致。
 */
@Composable
fun RiteDivider(
    modifier: Modifier = Modifier,
    style: String? = null,
    alpha: Float = 0.30f,
) {
    val skin = LocalThemeSkin.current
    val effective = style
        ?: skin.shape.dividerStyle
        ?: "line"

    when (effective.lowercase()) {
        "lace" -> {
            // 花边：优先主题包指定，其次内置 lace_band
            val drawable = themeFrame("divider", R.drawable.rite_lace_band)
            Image(
                painter = painterResource(drawable),
                contentDescription = null,
                contentScale = ContentScale.FillWidth,
                modifier = modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .alpha(alpha),
            )
        }

        "beads" -> {
            val drawable = themeFrame("divider", R.drawable.rite_bead_strip)
            Image(
                painter = painterResource(drawable),
                contentDescription = null,
                contentScale = ContentScale.FillWidth,
                modifier = modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .alpha(alpha),
            )
        }

        else -> {
            // 银线：现有行为
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .height(1.dp),
                contentAlignment = Alignment.Center,
            ) {
                BeadRule(alpha = alpha)
            }
        }
    }
}

/**
 * 花尾：章节末尾垂下来的一小枝。
 *
 * 素材：rite_rose_stem / rite_floral_garland / rite_bouquet。
 * 放在分区内容末尾，让长列表有个收笔。
 */
@Composable
fun RiteFlowerTail(
    drawable: Int,
    modifier: Modifier = Modifier,
    width: Dp = 46.dp,
    alpha: Float = 0.20f,
    rotate: Float = 0f,
) {
    Image(
        painter = painterResource(drawable),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier
            .fillMaxWidth()
            .height(width)
            .alpha(alpha)
            .rotate(rotate),
    )
}
