/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.components.rite

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.emyth.app.R
import dev.emyth.app.ui.theme.Rite

/* ---------------------------------------------------------------------------
 * 银印
 *
 * Material 的 FloatingActionButton 是一块实心圆角方块：有底色、有阴影、
 * 悬在页面上像后台里的操作按钮——用户截图里「很多很大的方框」指的就是它。
 *
 * 这里换成「银印」：没有底盘、没有阴影、没有边。一枚淡银的图形压在一缕
 * 几乎是光的丝带上（rite_bow_small 打斜 12°、alpha 0.16），下面一行
 * 7.5sp 的衬线小字说明它是做什么的。
 *
 * 于是它读起来像「这页角落别着一枚系丝带的印记」，而不是一个控件。
 * ------------------------------------------------------------------------- */

@Composable
fun RiteFabKey(
    imageVector: ImageVector,
    onClick: () -> Unit,
    label: String? = null,
    modifier: Modifier = Modifier,
    small: Boolean = false,
    enabled: Boolean = true,
) {
    val glyph: Dp = if (small) 17.dp else 21.dp
    Column(
        modifier = modifier
            .clickableNoRipple { if (enabled) onClick() }
            .then(if (label != null) Modifier.semantics { contentDescription = label } else Modifier)
            .padding(if (small) 8.dp else 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(glyph + 20.dp), contentAlignment = Alignment.Center) {
            // 丝带：一缕几乎看不见的银，斜着垫在图形下面
            Image(
                painter = painterResource(R.drawable.rite_bow_small),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(glyph + 18.dp)
                    .rotate(-12f),
            )
            // 图形本体：底下有一团极淡的银雾，让它不直接落在石纹上
            Box(
                Modifier
                    .size(glyph + 16.dp)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                Rite.SilverLine.copy(alpha = 0.09f),
                                Color.Transparent,
                            )
                        )
                    ),
                contentAlignment = Alignment.Center,
            ) {
                RiteGlyph(
                    imageVector = imageVector,
                    size = glyph,
                    tint = if (enabled) Rite.Silver else Rite.SilverDim.copy(alpha = 0.4f),
                )
            }
        }
        if (label != null) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                color = Rite.SilverDim.copy(alpha = if (enabled) 0.52f else 0.24f),
                fontFamily = FontFamily.Serif,
                fontSize = 7.5.sp,
                letterSpacing = 1.6.sp,
            )
        }
    }
}

/** 只剩一枚图形、连丝带都不要的极简印，用在行尾次级操作 */
@Composable
fun RiteSeal(
    imageVector: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
    tint: Color = Rite.SilverDim,
    enabled: Boolean = true,
) {
    Box(
        modifier
            .clickableNoRipple { if (enabled) onClick() }
            .padding(9.dp),
        contentAlignment = Alignment.Center,
    ) {
        RiteGlyph(
            imageVector = imageVector,
            size = size,
            tint = if (enabled) tint else tint.copy(alpha = 0.35f),
        )
    }
}