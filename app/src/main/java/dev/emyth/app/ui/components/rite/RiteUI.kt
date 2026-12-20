/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.components.rite

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CardElevation
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.emyth.app.R
import dev.emyth.app.ui.theme.Rite
import dev.emyth.app.ui.theme.themeArt
import dev.emyth.app.ui.theme.LocalThemeSkin
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider

/* ---------------------------------------------------------------------------
 * 圣仪装饰语法
 *
 * 这一层是全站的「陈列语法」，页面不再直接写 Card / OutlinedCard。
 * 四种容器：
 *   Slot     陈列位 —— 左缘竖银线 + 顶部小标签，右/下全开，不做闭合框
 *   Paper    衬纸   —— 烧边纸铺底，不是圆角矩形
 *   Plate    铜牌   —— 章节标题专用，四角铆钉，全页最多两处
 *   Etched   蚀刻行 —— 列表行，左端编号/蚀刻件，右端短银线收尾
 * ------------------------------------------------------------------------- */

/** 一串银点，用来当极细的分隔，不用实线 */
@Composable
fun BeadRule(
    modifier: Modifier = Modifier,
    color: Color = Rite.SilverLine,
    alpha: Float = 0.20f,
) {
    BoxWithConstraints(modifier = modifier.height(3.dp)) {
        val n = (maxWidth.value / 7f).toInt().coerceIn(2, 90)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            repeat(n) {
                Box(
                    Modifier
                        .size(1.4.dp)
                        .background(color.copy(alpha = alpha))
                )
            }
        }
    }
}

/** 竖直银线：上端渐隐，中段亮，下端渐隐。所有页首/陈列位的前缀都用它 */
@Composable
fun VertRule(
    height: Dp,
    modifier: Modifier = Modifier,
    color: Color = Rite.SilverLine,
    peak: Float = 0.55f,
) {
    Box(
        modifier
            .width(1.dp)
            .height(height)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.Transparent,
                        color.copy(alpha = peak * 0.35f),
                        color.copy(alpha = peak),
                        color.copy(alpha = peak * 0.35f),
                        Color.Transparent,
                    )
                )
            )
    )
}

/** 横线：左实右虚，收笔 */
@Composable
fun TailRule(modifier: Modifier = Modifier, color: Color = Rite.SilverLine, alpha: Float = 0.28f) {
    Box(
        modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(
                Brush.horizontalGradient(
                    listOf(color.copy(alpha = alpha), color.copy(alpha = alpha * 0.25f), Color.Transparent)
                )
            )
    )
}

/**
 * 断线框：三段不闭合的银线，代替闭合描边矩形。
 * 上边缺右、下边缺左、右边只留中段——像被裁过的版面。
 */
@Composable
fun BrokenBorder(
    modifier: Modifier = Modifier,
    color: Color = Rite.SilverLine,
    alpha: Float = 0.24f,
    inset: Dp = 6.dp,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val w = maxWidth
        val h = maxHeight
        val a = color.copy(alpha = alpha)
        Box(
            Modifier
                .offset(inset, inset)
                .width(w * 0.62f)
                .height(1.dp)
                .background(Brush.horizontalGradient(listOf(a, a.copy(alpha = 0f))))
        )
        Box(
            Modifier
                .offset(inset, h - inset)
                .width(w * 0.38f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, a)
                    )
                )
                .align(Alignment.BottomStart)
        )
        Box(
            Modifier
                .offset(x = w - inset, y = h * 0.30f)
                .width(1.dp)
                .height(h * 0.26f)
                .background(Brush.verticalGradient(listOf(a, a.copy(alpha = 0f))))
                .align(Alignment.TopEnd)
        )
        Box(
            Modifier
                .offset(x = w - inset, y = h * 0.62f)
                .width(1.dp)
                .height(h * 0.20f)
                .background(Brush.verticalGradient(listOf(Color.Transparent, a)))
                .align(Alignment.TopEnd)
        )
    }
}

/**
 * 陈列位：全站的列表条目/区块本体。
 * 左缘一道竖银线（或一枚蚀刻件），可选右端收尾短线，四周不闭合。
 */
@Composable
fun Slot(
    modifier: Modifier = Modifier,
    marker: (@Composable () -> Unit)? = null,
    markerWidth: Dp = 10.dp,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Row(
        modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            Modifier
                .width(markerWidth)
                .align(Alignment.Top),
        ) {
            if (marker != null) {
                marker()
            } else {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    VertRule(height = 22.dp, modifier = Modifier.padding(top = 2.dp))
                }
            }
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f), content = content)
        if (trailing != null) {
            Spacer(Modifier.width(10.dp))
            Box(Modifier.align(Alignment.CenterVertically)) { trailing() }
        }
    }
}

/** 章节标题：一行银线 + 中文大字 + 花体小注（可选） */
@Composable
fun SectionMark(
    title: String,
    latin: String? = null,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(modifier.fillMaxWidth().padding(bottom = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        // 记号是一小段银枝，不是一根直棍
        Image(
            painter = painterResource(R.drawable.rite_leaf_branch),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .width(26.dp)
                .height(12.dp)
                .alpha(0.30f),
        )
        Spacer(Modifier.width(9.dp))
        Column {
            Text(
                text = title,
                color = Rite.SilverDim,
                fontFamily = FontFamily.Serif,
                fontSize = 12.sp,
                letterSpacing = 3.sp,
            )
            if (latin != null) {
                Text(
                    text = latin,
                    color = Rite.SilverDim.copy(alpha = 0.42f),
                    fontFamily = FontFamily.Serif,
                    fontSize = 7.5.sp,
                    letterSpacing = 2.2.sp,
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.weight(1f))
            trailing()
        }
    }
}

/** 页首：垂银 + 中文主标 + 英文花注，全站统一 */
@Composable
fun RiteHeader(
    title: String,
    latin: String? = null,
    modifier: Modifier = Modifier,
    titleSize: Int = 20,
    ornament: Boolean = false,
) {
    Column(
        modifier.fillMaxWidth().padding(top = 10.dp, bottom = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .width(1.dp)
                .height(26.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Rite.SilverLine.copy(alpha = 0.55f))
                    )
                )
        )
        Spacer(Modifier.height(3.dp))
        // 垂银末端挂一枚小菱形：这是"吊牌"，不是页眉
        Box(
            Modifier
                .size(3.dp)
                .background(Rite.SilverLine.copy(alpha = 0.62f))
                .rotate(45f)
        )
        Spacer(Modifier.height(7.dp))
        if (ornament) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(R.drawable.rite_leaf_branch),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.width(34.dp).alpha(0.18f).rotate(-14f),
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = title,
                    color = Rite.Silver,
                    fontFamily = FontFamily.Serif,
                    fontSize = titleSize.sp,
                    letterSpacing = 8.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.width(12.dp))
                Image(
                    painter = painterResource(R.drawable.rite_leaf_branch),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.width(34.dp).alpha(0.18f).rotate(194f),
                )
            }
        } else {
            Text(
                text = title,
                color = Rite.Silver,
                fontFamily = FontFamily.Serif,
                fontSize = titleSize.sp,
                letterSpacing = 8.sp,
                textAlign = TextAlign.Center,
            )
        }
        if (latin != null) {
            Spacer(Modifier.height(5.dp))
            Text(
                text = latin,
                color = Rite.SilverDim.copy(alpha = 0.45f),
                fontFamily = FontFamily.Serif,
                fontSize = 8.sp,
                letterSpacing = 3.sp,
            )
        }
    }
}

/** 衬纸：烧边纸铺底（真的图，不是圆角矩形） */
@Composable
fun PaperSheet(
    modifier: Modifier = Modifier,
    alpha: Float = 0.09f,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(modifier) {
        Image(
            painter = painterResource(R.drawable.rite_paper_torn),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier
                .matchParentSize()
                .alpha(alpha),
        )
        Column(Modifier.padding(15.dp), content = content)
    }
}

/** 铜牌（银牌）：章节整块石面，四角铆钉 */
@Composable
fun Plate(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        modifier
            .fillMaxWidth()
            .riteEdgeLine(Rite.Outline)
            .background(Rite.Panel)
    ) {
        BrokenBorder(color = Rite.SilverLine, alpha = 0.20f, inset = 5.dp)
        // 四角铆钉
        listOf(
            Alignment.TopStart, Alignment.TopEnd, Alignment.BottomStart, Alignment.BottomEnd
        ).forEach { a ->
            Box(
                Modifier
                    .align(a)
                    .padding(4.dp)
                    .size(2.4.dp)
                    .background(Rite.SilverLine.copy(alpha = 0.42f))
            )
        }
        Column(Modifier.padding(15.dp), content = content)
    }
}

/** 蚀刻行：列表行。号码用衬线，右端一条收尾短线 */
@Composable
fun EtchedRow(
    modifier: Modifier = Modifier,
    index: String? = null,
    icon: Int? = null,
    title: String,
    subtitle: String? = null,
    latin: String? = null,
    onClick: (() -> Unit)? = null,
    danger: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clip(RoundedCornerShape(1.dp))
                    .background(Color.Transparent) else Modifier
            )
            .then(
                if (onClick != null) Modifier.clickableNoRipple(onClick) else Modifier
            )
            .padding(start = 12.dp, end = 10.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(18.dp), contentAlignment = Alignment.Center) {
            when {
                icon != null -> Image(
                    painter = painterResource(icon),
                    contentDescription = null,
                    modifier = Modifier.size(17.dp).alpha(if (danger) 0.9f else 0.72f),
                    contentScale = ContentScale.Fit,
                )

                index != null -> Text(
                    text = index,
                    color = Rite.SilverDim.copy(alpha = 0.55f),
                    fontFamily = FontFamily.Serif,
                    fontSize = 10.sp,
                    letterSpacing = 1.sp,
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                color = if (danger) Rite.Error else Rite.Silver,
                fontFamily = FontFamily.Serif,
                fontSize = 14.sp,
                letterSpacing = 0.5.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    color = Rite.SilverDim.copy(alpha = 0.62f),
                    fontFamily = FontFamily.Serif,
                    fontSize = 11.5.sp,
                    lineHeight = 17.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (latin != null) {
                Text(
                    text = latin,
                    color = Rite.SilverDim.copy(alpha = 0.30f),
                    fontFamily = FontFamily.Serif,
                    fontSize = 8.sp,
                    letterSpacing = 1.6.sp,
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        } else {
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .width(11.dp)
                    .height(1.dp)
                    .background(Rite.SilverLine.copy(alpha = 0.28f))
            )
        }
    }
}

/** 序号铭文：Ⅰ Ⅱ Ⅲ 这类罗马数字，用于设置分区 */
fun Roman(n: Int): String = when (n) {
    1 -> "Ⅰ"; 2 -> "Ⅱ"; 3 -> "Ⅲ"; 4 -> "Ⅳ"; 5 -> "Ⅴ"
    6 -> "Ⅵ"; 7 -> "Ⅶ"; 8 -> "Ⅷ"; 9 -> "Ⅸ"; 10 -> "Ⅹ"
    else -> n.toString()
}

/** 呼吸的蚀刻件：极慢明暗，不位移，不喧宾 */
@Composable
fun BreathingOrnament(
    drawable: Int,
    size: Dp,
    modifier: Modifier = Modifier,
    base: Float = 0.12f,
    swing: Float = 0.10f,
    period: Int = 5200,
    rotate: Float = 0f,
) {
    // 主题包可改呼吸的快慢与幅度；没写就用调用点的值。
    val motion = LocalThemeSkin.current.motion
    val effPeriod = motion.breathPeriodMs?.takeIf { it > 0 } ?: period
    val effSwing = motion.breathSwing ?: swing
    val t = rememberInfiniteTransition(label = "orn")
    val a by t.animateFloat(
        initialValue = base,
        targetValue = base + effSwing,
        animationSpec = infiniteRepeatable(tween(effPeriod, easing = LinearEasing), RepeatMode.Reverse),
        label = "orn-alpha",
    )
    Image(
        painter = painterResource(drawable),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size).alpha(a).rotate(rotate),
    )
}

/** 无涟漪点击：圣仪不用 Material 的水波纹 */
fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    this.clickable(interactionSource = source, indication = null, onClick = onClick)
}

/** 银线小键：取消 / 次要 / 危险操作 */
@Composable
fun GhostKey(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    danger: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
    shape: Shape = RoundedCornerShape(1.dp),
) {
    GhostKeyContent(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        danger = danger,
        contentPadding = contentPadding,
        shape = shape,
    ) {
        KeyLabel(text)
    }
}

/** 银线小键的内容版：里面可以放图标、数字、任意行内组合 */
@Composable
fun GhostKeyContent(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    danger: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
    shape: Shape = RoundedCornerShape(1.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val line = when {
        !enabled -> Rite.Outline.copy(alpha = 0.45f)
        danger -> Rite.Error.copy(alpha = 0.55f)
        else -> Rite.Outline
    }
    val tint = when {
        !enabled -> Rite.SilverDim.copy(alpha = 0.34f)
        danger -> Rite.Error
        else -> Rite.SilverDim
    }
    Row(
        modifier
            .clip(shape)
            .riteEdgeLine(line)
            .then(if (enabled) Modifier.clickableNoRipple(onClick) else Modifier)
            .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides tint) {
            content()
        }
    }
}

/** 实心银键：确认 */
@Composable
fun SolidKey(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    danger: Boolean = false,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 9.dp),
    shape: Shape = RoundedCornerShape(1.dp),
) {
    SolidKeyContent(
        onClick = onClick,
        modifier = modifier,
        danger = danger,
        enabled = enabled,
        contentPadding = contentPadding,
        shape = shape,
    ) {
        KeyLabel(text, onSilver = true)
    }
}

/** 实心银键的内容版 */
@Composable
fun SolidKeyContent(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    danger: Boolean = false,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 9.dp),
    shape: Shape = RoundedCornerShape(1.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val accent = when {
        !enabled -> Rite.Outline
        danger -> Rite.Error
        else -> Rite.Silver
    }
    val tint = if (enabled) Rite.Void else Rite.SilverDim.copy(alpha = 0.55f)
    Row(
        modifier
            .clip(shape)
            .background(accent)
            .then(if (enabled) Modifier.clickableNoRipple(onClick) else Modifier)
            .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides tint) {
            content()
        }
    }
}

/** 键上的字：细宋、2sp 字距，银面时压到 Medium */
@Composable
private fun KeyLabel(text: String, onSilver: Boolean = false) {
    Text(
        text = text,
        color = Color.Unspecified,
        fontFamily = FontFamily.Serif,
        fontSize = 12.sp,
        letterSpacing = 2.sp,
        fontWeight = if (onSilver) FontWeight.Medium else FontWeight.Normal,
    )
}

/** 页底：一行花体小字 + 藏品编号，给页面收尾 */
@Composable
fun Colophon(latin: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(top = 30.dp, bottom = 26.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        BeadRule(Modifier.widthIn(max = 120.dp), alpha = 0.18f)
        Spacer(Modifier.height(10.dp))
        Text(
            text = latin,
            color = Rite.SilverDim.copy(alpha = 0.26f),
            fontFamily = FontFamily.Serif,
            fontSize = 8.5.sp,
            letterSpacing = 2.6.sp,
        )
    }
}

/**
 * 抽屉拖柄：一根两端渐隐的银线，中央一枚 45° 菱形。
 * 替掉 Material 的灰色胶囊条——那是所有"像后台"的第一眼证据。
 */
@Composable
fun RiteSheetHandle() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .width(44.dp)
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, Rite.SilverLine.copy(alpha = 0.30f), Color.Transparent)
                        )
                    )
            )
            Box(
                Modifier
                    .padding(horizontal = 7.dp)
                    .size(3.dp)
                    .background(Rite.SilverLine.copy(alpha = 0.50f))
                    .rotate(45f)
            )
            Box(
                Modifier
                    .width(44.dp)
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, Rite.SilverLine.copy(alpha = 0.30f), Color.Transparent)
                        )
                    )
            )
        }
    }
}

/**
 * 弹窗纸面：暗底 + 上下各一道收笔银线 + 顶角一小枚蚀刻花。
 * 内容由调用方给，这里只负责"这是一张纸"这件事。
 */
@Composable
fun RiteDialogSurface(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(1.dp))
            .background(Rite.Panel)
    ) {
        Image(
            painter = painterResource(dev.emyth.app.R.drawable.rite_paper_grunge),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.matchParentSize().alpha(0.07f),
        )
        Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
            Image(
                painter = painterResource(dev.emyth.app.R.drawable.rite_frame_oval_thin),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(20.dp).alpha(0.20f).align(Alignment.CenterHorizontally),
            )
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

/* ---------------------------------------------------------------------------
 * 陈列位卡片
 *
 * 全站的 Card / OutlinedCard / ElevatedCard 都换成这个。语序与 Material 的 Card
 * 一致（参数名、顺序、ColumnScope），所以调用点只改函数名。
 *
 * 它不做「框」：不铺底板、不描四边、不带角花，左缘只落一道竖银线。
 * 卡片与页面之间没有边界，只有一道书脊把内容钉在纸上。
 * ------------------------------------------------------------------------- */

@Composable
fun RiteCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(1.dp),
    colors: CardColors = CardDefaults.cardColors(containerColor = Color.Transparent),
    elevation: CardElevation = CardDefaults.cardElevation(),
    border: BorderStroke? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    contentPadding: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val tint = colors.containerColor
    // 调用点指定的底色只在"确实给了颜色的那几处"（错误提示、选中态）才铺，
    // 其余一律不铺底：浮在纸上的是文字，不是一块灰砖。
    val wash = tint.alpha > 0.01f
    Box(
        modifier
            .alpha(if (enabled) 1f else 0.45f)
            .then(if (wash) Modifier.clip(shape).background(tint) else Modifier)
            .then(if (onClick != null && enabled) Modifier.clickableNoRipple(onClick) else Modifier)
    ) {
        // 只在有底色的那几个位置压一层极淡纸纹，让它读起来像染过色的纸而不是色块
        if (wash) {
            Image(
                painter = painterResource(dev.emyth.app.R.drawable.rite_paper_grunge),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.matchParentSize().alpha(0.045f),
            )
        }
        // 左缘一道竖银线：代替四边框，卡片因此有一条"书脊"，
        // 与账册行、侧栏入口、抽屉里的列表是同一套记号。
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .width(1.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Rite.SilverLine.copy(alpha = 0.22f), Color.Transparent)
                    )
                )
        )
        if (border != null) {
            Box(
                Modifier
                    .matchParentSize()
                    .border(border.width, border.brush, shape)
            )
        }
        Column(
            Modifier.padding(contentPadding.coerceAtLeast(0.dp)),
            content = content,
        )
    }
}

/** 带默认内边距的陈列位，省得每个调用点自己写 padding */
@Composable
fun RiteSection(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    RiteCard(
        modifier = modifier,
        onClick = onClick,
        contentPadding = 14.dp,
        content = content,
    )
}

/**
 * 只落顶缘一道收笔银线，用来替代四边闭合的 `.border(...)`：
 * 边缘像纸被裁开，而不是被框住。
 */
fun Modifier.riteEdgeLine(
    color: Color,
    width: Dp = 0.8.dp,
): Modifier = drawBehind {
    val y = width.toPx() / 2f
    drawLine(
        brush = Brush.horizontalGradient(
            0f to color,
            0.62f to color.copy(alpha = color.alpha * 0.25f),
            1f to Color.Transparent,
        ),
        start = Offset(0f, y),
        end = Offset(size.width, y),
        strokeWidth = width.toPx(),
    )
}

/**
 * 空态记号
 *
 * 不要再放一个 48dp 的灰色 Material 图标。空的地方就让它空着，
 * 只留一道从左渐隐到右的银线、一行小字、一行花体拉丁——
 * 像陈列柜空了一个格子，牌子上写着「此位待藏」。
 */
@Composable
fun EmptyMark(
    latin: String,
    text: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    /**
     * 空态中央的那件东西：一枚落在浅纸上的墨件。
     * 主题包可用 skin.frames.emptySeal 换掉。
     */
    seal: Int? = null,
) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 40.dp, vertical = 56.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // 墨件：黑墨落在浅纸上，是空态里唯一的亮斑。
        // 底下压一枚极慢呼吸的相框：空的时候不是「什么都没有」，
        // 是一件摆在那儿等你放东西进去的器物。
        if (seal != null) {
            BreathingOrnament(
                drawable = R.drawable.rite_frame_oval_thin_silver,
                size = 96.dp,
                base = 0.09f,
                swing = 0.05f,
            )
            Spacer(Modifier.height(10.dp))
            RiteInkSeal(
                // 主题包可用 skin.frames.emptyMark 换掉这一枚
                drawable = themeArt("emptyMark", seal),
                size = 68.dp,
            )
            Spacer(Modifier.height(18.dp))
        }
        Box(
            Modifier
                .width(54.dp)
                .height(0.8.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, Rite.SilverLine.copy(alpha = 0.34f), Color.Transparent)
                    )
                )
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = latin,
            color = Rite.SilverDim.copy(alpha = 0.30f),
            fontFamily = FontFamily.Serif,
            fontSize = 8.5.sp,
            letterSpacing = 3.4.sp,
        )
        Spacer(Modifier.height(9.dp))
        Text(
            text = text,
            color = Rite.SilverDim.copy(alpha = 0.62f),
            fontFamily = FontFamily.Serif,
            fontSize = 12.5.sp,
            letterSpacing = 1.6.sp,
            textAlign = TextAlign.Center,
        )
        if (hint != null) {
            Spacer(Modifier.height(7.dp))
            Text(
                text = hint,
                color = Rite.SilverDim.copy(alpha = 0.34f),
                fontFamily = FontFamily.Serif,
                fontSize = 10.sp,
                letterSpacing = 1.1.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}
