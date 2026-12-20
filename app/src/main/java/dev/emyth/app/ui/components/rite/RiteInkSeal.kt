/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.components.rite

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.matchParentSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.emyth.app.R
import dev.emyth.app.ui.theme.themeFrame

/**
 * 墨章。
 *
 * 素材库有一批「纯黑墨」件：交叉骨、羽毛笔、笔尖、老钥匙、黑心、飘带、蝴蝶结……
 * 它们本身是黑纸黑墨的产物，直接放在暗底 app 上等于隐形。
 *
 * 这里给它们垫一小块浅色纸片：黑墨落在浅纸上，形状立刻读得出来，
 * 同时那块浅纸本身是一个极小的亮斑，正好当页头 / 行首 / 分区头的记号。
 *
 * 纸和墨都不改色：纸用 Multiply 压成米白，墨件原样贴。
 */
@Composable
fun RiteInkSeal(
    drawable: Int,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    paperTint: Color = Color(0xFFEDE9E0),
    inkAlpha: Float = 0.92f,
) {
    // 垫纸：主题包可换（skin.frames.sealPaper），没写就用 rite_paper_torn
    val paper = themeFrame("sealPaper", R.drawable.rite_paper_torn)
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(paper),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .matchParentSize()
                .clip(RoundedCornerShape(1.dp))
                .alpha(0.94f),
            colorFilter = ColorFilter.tint(paperTint, BlendMode.Multiply),
        )
        // 墨件：原样贴，不叠渐变、不 tint
        Image(
            painter = painterResource(drawable),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .matchParentSize()
                .padding(PaddingValues(size * 0.22f))
                .alpha(inkAlpha),
        )
    }
}

/**
 * 分区墨章：比墨章多一圈极淡的银晕，用在页首 / 分区标题旁。
 */
@Composable
fun RiteSealMark(
    drawable: Int,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    halo: Boolean = true,
) {
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        if (halo) {
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        androidx.compose.ui.graphics.Brush.radialGradient(
                            listOf(
                                dev.emyth.app.ui.theme.Rite.SilverLine.copy(alpha = 0.10f),
                                Color.Transparent,
                            )
                        )
                    )
            )
        }
        RiteInkSeal(
            drawable = drawable,
            size = size * 0.78f,
        )
    }
}
