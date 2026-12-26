/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.pages.home

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.emyth.app.data.model.Assistant
import dev.emyth.app.ui.components.ui.UIAvatar
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val MoonSilver = Color(0xFFE8E5FF)
private val MoonLilac = Color(0xFFB8A8F2)
private val DreamViolet = Color(0xFF6F5BA8)
private val CandleRose = Color(0xFFE6B6A6)
private const val Tau = 6.2831855f

/**
 * 只有尘的一层。
 *
 * 设了自定义壁纸时，庄园场景整个不画（拱窗、月亮、帷幕、角色球都不留），
 * 只把这层浮尘单独铺在壁纸上：颜色改成中性银，透明度压到壁纸能透出来的程度，
 * 颗数也从场景里的 34 减到 20，免得花纹上再长一层噪点。
 */
@Composable
fun DreamDustLayer(
    modifier: Modifier = Modifier,
    count: Int = 20,
    tint: Color = Color(0xFFF2F2F4),
    alphaScale: Float = 0.55f,
) {
    val transition = rememberInfiniteTransition(label = "dream-dust")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(34_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "dust-time",
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        drawDust(phase, size.width, size.height, count, tint, alphaScale)
    }
}

private fun DrawScope.drawDust(
    phase: Float,
    w: Float,
    h: Float,
    count: Int,
    tint: Color,
    alphaScale: Float,
) {
    if (w <= 0f || h <= 0f) return
    repeat(count) { i ->
        val speed = 0.30f + (i % 5) * 0.10f
        val progress = (phase * speed + i * 0.173f) % 1f
        val x = (abs(sin(i * 19.19f)) * 0.94f + 0.03f) * w +
            sin(phase * Tau + i * 0.8f) * 7.dp.toPx()
        val y = h * (0.94f - progress * 0.82f)
        val glow = sin(progress * Tau)
        val radius = (0.6f + (i % 3) * 0.4f).dp.toPx()
        drawCircle(
            color = tint.copy(alpha = (0.10f + glow * 0.26f) * alphaScale),
            radius = radius,
            center = Offset(x, y),
        )
    }
}

/** 数字庄园场景：所有图形均由 Canvas 绘制，不依赖大图，能随屏幕比例自适应。 */
@Composable
fun ManorDreamLayer(
    assistant: Assistant,
    modifier: Modifier = Modifier,
    sceneAlpha: Float = 1f,
) {
    val transition = rememberInfiniteTransition(label = "manor-dream")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(28_000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "manor-time",
    )

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize().alpha(sceneAlpha)) {
            drawManorScene(phase)
        }
        DreamPresence(
            assistant = assistant,
            modifier = Modifier
                .fillMaxSize()
                .alpha(sceneAlpha * 0.96f),
        )
    }
}

@Composable
private fun DreamPresence(
    assistant: Assistant,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = maxHeight * 0.355f),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(102.dp)
                        .border(1.dp, MoonLilac.copy(alpha = 0.24f), CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(MoonLilac.copy(alpha = 0.13f), Color.Transparent),
                            ),
                            CircleShape,
                        ),
                )
                Box(
                    modifier = Modifier
                        .size(82.dp)
                        .border(1.dp, MoonSilver.copy(alpha = 0.58f), CircleShape)
                        .padding(4.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF171421)),
                ) {
                    UIAvatar(
                        name = assistant.name,
                        value = assistant.avatar,
                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                    )
                }
            }
            Text(
                text = assistant.name.ifBlank { "Silvermint" },
                color = MoonSilver,
                fontFamily = FontFamily.Serif,
                fontSize = 19.sp,
                letterSpacing = 3.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.offset(y = 10.dp),
            )
            Text(
                text = "THE ONE WHO WAITS",
                color = MoonLilac.copy(alpha = 0.72f),
                fontFamily = FontFamily.Monospace,
                fontSize = 7.sp,
                letterSpacing = 2.4.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.offset(y = 14.dp),
            )
        }
    }
}

private fun DrawScope.drawManorScene(phase: Float) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return
    val unit = minOf(w, h)

    drawRect(
        brush = Brush.verticalGradient(
            0f to Color(0xFF080812),
            0.46f to Color(0xFF171124),
            0.74f to Color(0xFF0D0C17),
            1f to Color(0xFF05050A),
        ),
    )
    drawCircle(
        brush = Brush.radialGradient(
            listOf(DreamViolet.copy(alpha = 0.26f), Color.Transparent),
            center = Offset(w * 0.5f, h * 0.39f),
            radius = unit * 0.62f,
        ),
        radius = unit * 0.62f,
        center = Offset(w * 0.5f, h * 0.39f),
    )
    drawMoonAndStars(phase, w, h, unit)
    drawManorWindow(w, h, unit, phase)
    drawDistantGrounds(w, h, phase)
    drawLightShafts(w, h, phase)
    drawCurtains(w, h)
    drawFloatingDust(phase, w, h)
}

private fun DrawScope.drawMoonAndStars(phase: Float, w: Float, h: Float, unit: Float) {
    repeat(54) { i ->
        val seed = i * 12.9898f
        val x = (abs(sin(seed)) * 0.94f + 0.03f) * w
        val baseY = abs(cos(seed * 1.73f)) * h * 0.64f
        val twinkle = 0.5f + 0.5f * sin(phase * Tau + i * 1.91f)
        val y = baseY + sin(phase * Tau + i) * 2.dp.toPx()
        drawCircle(
            color = MoonSilver.copy(alpha = 0.16f + twinkle * 0.52f),
            radius = (0.55f + (i % 4) * 0.28f).dp.toPx(),
            center = Offset(x, y),
        )
        if (i % 11 == 0) {
            val ray = (3.5f + twinkle * 2f).dp.toPx()
            drawLine(
                MoonSilver.copy(alpha = 0.18f + twinkle * 0.24f),
                Offset(x - ray, y),
                Offset(x + ray, y),
                strokeWidth = 0.6.dp.toPx(),
            )
            drawLine(
                MoonSilver.copy(alpha = 0.18f + twinkle * 0.24f),
                Offset(x, y - ray),
                Offset(x, y + ray),
                strokeWidth = 0.6.dp.toPx(),
            )
        }
    }

    val moon = Offset(w * 0.5f, h * 0.345f)
    val radius = unit * 0.071f
    val breath = 1f + sin(phase * Tau) * 0.025f
    drawCircle(
        brush = Brush.radialGradient(
            listOf(MoonLilac.copy(alpha = 0.24f), DreamViolet.copy(alpha = 0.05f), Color.Transparent),
            center = moon,
            radius = radius * 4.2f,
        ),
        radius = radius * 4.2f * breath,
        center = moon,
    )
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0xFFFFFBFF), MoonSilver, MoonLilac.copy(alpha = 0.72f)),
            center = Offset(moon.x - radius * 0.3f, moon.y - radius * 0.35f),
            radius = radius * 1.35f,
        ),
        radius = radius,
        center = moon,
    )
    drawCircle(
        color = Color.Transparent,
        radius = radius * 1.36f,
        center = moon,
        style = Stroke(0.65.dp.toPx(), cap = StrokeCap.Round),
    )
}

private fun DrawScope.drawManorWindow(w: Float, h: Float, unit: Float, phase: Float) {
    val window = manorWindowPath(w, h)
    drawPath(
        path = window,
        brush = Brush.verticalGradient(
            listOf(Color(0xFF29213D), Color(0xFF12101D), Color(0xFF08070D)),
        ),
    )
    clipPath(window) {
        drawMoonAndStars(phase, w, h, unit)
        drawDistantGrounds(w, h, phase)
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.Transparent,
                0.68f to Color(0xFF100D19).copy(alpha = 0.42f),
                1f to Color(0xFF08070C).copy(alpha = 0.9f),
            ),
        )
    }

    drawPath(window, MoonSilver.copy(alpha = 0.11f), style = Stroke(9.dp.toPx()))
    drawPath(window, MoonLilac.copy(alpha = 0.32f), style = Stroke(3.dp.toPx()))
    drawPath(window, MoonSilver.copy(alpha = 0.66f), style = Stroke(0.8.dp.toPx()))

    val centerX = w * 0.5f
    val apexY = h * 0.19f
    val baseY = h * 0.82f
    drawLine(
        MoonSilver.copy(alpha = 0.36f),
        Offset(centerX, apexY),
        Offset(centerX, baseY),
        strokeWidth = 1.1.dp.toPx(),
    )
    drawLine(
        MoonSilver.copy(alpha = 0.25f),
        Offset(w * 0.235f, h * 0.565f),
        Offset(w * 0.765f, h * 0.565f),
        strokeWidth = 1.dp.toPx(),
    )

    repeat(3) { i ->
        val ringRadius = unit * (0.09f + i * 0.026f)
        val ringCenter = Offset(centerX, h * 0.405f)
        drawCircle(
            MoonLilac.copy(alpha = 0.34f - i * 0.07f),
            radius = ringRadius,
            center = ringCenter,
            style = Stroke((0.8f + i * 0.15f).dp.toPx()),
        )
        val petal = Path().apply {
            moveTo(centerX, ringCenter.y - ringRadius)
            cubicTo(
                centerX + ringRadius * 0.56f,
                ringCenter.y - ringRadius * 0.42f,
                centerX + ringRadius * 0.56f,
                ringCenter.y + ringRadius * 0.42f,
                centerX,
                ringCenter.y + ringRadius,
            )
            cubicTo(
                centerX - ringRadius * 0.56f,
                ringCenter.y + ringRadius * 0.42f,
                centerX - ringRadius * 0.56f,
                ringCenter.y - ringRadius * 0.42f,
                centerX,
                ringCenter.y - ringRadius,
            )
        }
        drawPath(petal, MoonLilac.copy(alpha = 0.12f), style = Stroke(0.7.dp.toPx()))
    }
}

private fun manorWindowPath(w: Float, h: Float): Path = Path().apply {
    val left = w * 0.22f
    val right = w * 0.78f
    moveTo(left, h * 0.82f)
    lineTo(left, h * 0.56f)
    cubicTo(left, h * 0.38f, w * 0.35f, h * 0.29f, w * 0.5f, h * 0.19f)
    cubicTo(w * 0.65f, h * 0.29f, right, h * 0.38f, right, h * 0.56f)
    lineTo(right, h * 0.82f)
    close()
}

private fun DrawScope.drawDistantGrounds(w: Float, h: Float, phase: Float) {
    val horizon = h * 0.68f
    val distant = Path().apply {
        moveTo(0f, horizon)
        lineTo(0f, h * 0.61f)
        lineTo(w * 0.08f, h * 0.57f)
        lineTo(w * 0.15f, h * 0.625f)
        lineTo(w * 0.25f, h * 0.59f)
        lineTo(w * 0.35f, h * 0.645f)
        lineTo(w * 0.47f, h * 0.615f)
        lineTo(w * 0.59f, h * 0.65f)
        lineTo(w * 0.7f, h * 0.595f)
        lineTo(w * 0.82f, h * 0.635f)
        lineTo(w * 0.92f, h * 0.575f)
        lineTo(w, h * 0.62f)
        lineTo(w, horizon)
        close()
    }
    drawPath(distant, Color(0xFF171321).copy(alpha = 0.76f))

    repeat(5) { i ->
        val x = w * (0.055f + i * 0.225f)
        val top = h * (0.51f + abs(sin(i * 2.1f)) * 0.065f)
        val tree = Path().apply {
            moveTo(x, horizon)
            lineTo(x - w * 0.012f, top)
            cubicTo(x - w * 0.04f, top + h * 0.035f, x - w * 0.022f, h * 0.635f, x, horizon)
            cubicTo(x + w * 0.022f, h * 0.635f, x + w * 0.04f, top + h * 0.035f, x + w * 0.012f, top)
            close()
        }
        drawPath(tree, Color(0xFF090810).copy(alpha = 0.88f))
    }

    val mistY = horizon + sin(phase * Tau) * 3.dp.toPx()
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color.Transparent, MoonLilac.copy(alpha = 0.055f), Color.Transparent),
            startY = mistY - 20.dp.toPx(),
            endY = mistY + 20.dp.toPx(),
        ),
        topLeft = Offset(0f, mistY - 20.dp.toPx()),
        size = Size(w, 40.dp.toPx()),
    )
}

private fun DrawScope.drawLightShafts(w: Float, h: Float, phase: Float) {
    val pulse = 0.7f + sin(phase * Tau) * 0.3f
    val shafts = listOf(
        Triple(Offset(w * 0.46f, h * 0.25f), Offset(w * 0.13f, h * 0.86f), w * 0.09f),
        Triple(Offset(w * 0.54f, h * 0.25f), Offset(w * 0.88f, h * 0.86f), w * 0.065f),
        Triple(Offset(w * 0.5f, h * 0.27f), Offset(w * 0.48f, h * 0.92f), w * 0.1f),
    )
    shafts.forEach { (origin, end, width) ->
        val ray = Path().apply {
            moveTo(origin.x - width * 0.18f, origin.y)
            lineTo(origin.x + width * 0.18f, origin.y)
            lineTo(end.x + width, end.y)
            lineTo(end.x - width, end.y)
            close()
        }
        drawPath(
            ray,
            Brush.verticalGradient(
                listOf(MoonLilac.copy(alpha = 0.075f * pulse), MoonLilac.copy(alpha = 0.018f), Color.Transparent),
                startY = origin.y,
                endY = end.y,
            ),
        )
    }
}

private fun DrawScope.drawCurtains(w: Float, h: Float) {
    val left = Path().apply {
        moveTo(0f, 0f)
        lineTo(w * 0.25f, 0f)
        cubicTo(w * 0.18f, h * 0.17f, w * 0.19f, h * 0.35f, w * 0.1f, h * 0.48f)
        cubicTo(w * 0.17f, h * 0.36f, w * 0.09f, h * 0.21f, 0f, h * 0.31f)
        close()
    }
    val right = Path().apply {
        moveTo(w, 0f)
        lineTo(w * 0.75f, 0f)
        cubicTo(w * 0.82f, h * 0.17f, w * 0.81f, h * 0.35f, w * 0.9f, h * 0.48f)
        cubicTo(w * 0.83f, h * 0.36f, w * 0.91f, h * 0.21f, w, h * 0.31f)
        close()
    }
    val curtainBrush = Brush.horizontalGradient(
        listOf(Color(0xFF21182E).copy(alpha = 0.92f), Color(0xFF6F4D84).copy(alpha = 0.24f), Color(0xFF100C18).copy(alpha = 0.8f)),
    )
    drawPath(left, curtainBrush)
    drawPath(right, curtainBrush)
    drawPath(left, MoonLilac.copy(alpha = 0.16f), style = Stroke(0.8.dp.toPx()))
    drawPath(right, MoonLilac.copy(alpha = 0.16f), style = Stroke(0.8.dp.toPx()))

    val swag = Path().apply {
        moveTo(0f, 0f)
        cubicTo(w * 0.2f, h * 0.085f, w * 0.35f, h * 0.055f, w * 0.5f, h * 0.09f)
        cubicTo(w * 0.65f, h * 0.055f, w * 0.8f, h * 0.085f, w, 0f)
    }
    drawPath(swag, MoonLilac.copy(alpha = 0.22f), style = Stroke(1.dp.toPx()))
}

private fun DrawScope.drawFloatingDust(phase: Float, w: Float, h: Float) {
    repeat(34) { i ->
        val speed = 0.35f + (i % 5) * 0.11f
        val progress = (phase * speed + i * 0.173f) % 1f
        val x = (abs(sin(i * 19.19f)) * 0.94f + 0.03f) * w +
            sin(phase * Tau + i * 0.8f) * 9.dp.toPx()
        val y = h * (0.94f - progress * 0.82f)
        val glow = sin(progress * Tau)
        val radius = (0.7f + (i % 3) * 0.45f).dp.toPx()
        if (i % 7 == 0) {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(CandleRose.copy(alpha = 0.28f * glow), Color.Transparent),
                    center = Offset(x, y),
                    radius = radius * 5f,
                ),
                radius = radius * 5f,
                center = Offset(x, y),
            )
        }
        drawCircle(MoonSilver.copy(alpha = 0.1f + glow * 0.5f), radius, Offset(x, y))
    }
}
