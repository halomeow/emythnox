/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.pages.home

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.emyth.app.R
import dev.emyth.app.data.model.Assistant
import dev.emyth.app.ui.components.ui.UIAvatar
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val MoonSilver = Color(0xFFF5F1E8)
private val Champagne = Color(0xFFD8B56A)
private val PaleGold = Color(0xFFF3D99A)
private val DeepGold = Color(0xFF6E5324)
private val Velvet = Color(0xFF160D12)
private val CandleRose = Color(0xFFFFD79A)
private const val Tau = 6.2831855f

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
        Image(
            painter = painterResource(R.drawable.rite_chandelier),
            contentDescription = null,
            colorFilter = ColorFilter.tint(PaleGold),
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = 8.dp)
                .width(138.dp)
                .alpha(sceneAlpha * 0.20f),
        )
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
                .offset(y = maxHeight * 0.40f),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Image(
                    painter = painterResource(R.drawable.rite_sparkles_silver),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(PaleGold),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(154.dp)
                        .alpha(0.30f),
                )
                Box(
                    modifier = Modifier
                        .size(118.dp)
                        .border(1.dp, Champagne.copy(alpha = 0.42f), CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(Champagne.copy(alpha = 0.20f), Color.Transparent),
                            ),
                            CircleShape,
                        ),
                )
                Image(
                    painter = painterResource(R.drawable.rite_frame_gem_oval_silver),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(PaleGold),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(108.dp),
                )
                Box(
                    modifier = Modifier
                        .size(82.dp)
                        .border(1.dp, MoonSilver.copy(alpha = 0.78f), CircleShape)
                        .padding(4.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF0B1116)),
                ) {
                    UIAvatar(
                        name = assistant.name,
                        value = assistant.avatar,
                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                    )
                }
                Image(
                    painter = painterResource(R.drawable.rite_gem_flower_silver),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(PaleGold),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = (-8).dp)
                        .size(30.dp),
                )
            }
            Text(
                text = assistant.name.ifBlank { "Emyth" },
                color = MoonSilver,
                fontFamily = FontFamily.Serif,
                fontSize = 19.sp,
                letterSpacing = 3.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.offset(y = 10.dp),
            )
            Text(
                text = "THE ONE WHO WAITS",
                color = Champagne.copy(alpha = 0.82f),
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
            0f to Color(0xFF05070B),
            0.46f to Color(0xFF0E151A),
            0.74f to Color(0xFF0A0D12),
            1f to Color(0xFF040507),
        ),
    )
    drawCircle(
        brush = Brush.radialGradient(
            listOf(DeepGold.copy(alpha = 0.30f), Color.Transparent),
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
    drawCandles(phase, w, h)
    drawMenuCanopy(w, h)
    drawMenuConstellation(phase, w, h)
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
            listOf(Champagne.copy(alpha = 0.28f), DeepGold.copy(alpha = 0.06f), Color.Transparent),
            center = moon,
            radius = radius * 4.2f,
        ),
        radius = radius * 4.2f * breath,
        center = moon,
    )
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color(0xFFFFFBFF), MoonSilver, Champagne.copy(alpha = 0.78f)),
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
            listOf(Color(0xFF182226), Color(0xFF0B1116), Color(0xFF05070A)),
        ),
    )
    clipPath(window) {
        drawMoonAndStars(phase, w, h, unit)
        drawDistantGrounds(w, h, phase)
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.Transparent,
                0.68f to Color(0xFF0B1116).copy(alpha = 0.42f),
                1f to Color(0xFF08070C).copy(alpha = 0.9f),
            ),
        )
    }

    drawPath(window, DeepGold.copy(alpha = 0.82f), style = Stroke(8.dp.toPx()))
    drawPath(window, Champagne.copy(alpha = 0.78f), style = Stroke(2.4.dp.toPx()))
    drawPath(window, PaleGold.copy(alpha = 0.92f), style = Stroke(0.75.dp.toPx()))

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
            Champagne.copy(alpha = 0.42f - i * 0.08f),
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
        drawPath(petal, PaleGold.copy(alpha = 0.20f), style = Stroke(0.7.dp.toPx()))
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
    drawPath(distant, Color(0xFF0B1418).copy(alpha = 0.82f))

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
        drawPath(tree, Color(0xFF05090C).copy(alpha = 0.92f))
    }

    val mistY = horizon + sin(phase * Tau) * 3.dp.toPx()
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color.Transparent, Champagne.copy(alpha = 0.065f), Color.Transparent),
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
                listOf(PaleGold.copy(alpha = 0.085f * pulse), Champagne.copy(alpha = 0.022f), Color.Transparent),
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
        listOf(Velvet.copy(alpha = 0.96f), DeepGold.copy(alpha = 0.28f), Color(0xFF09070A).copy(alpha = 0.88f)),
    )
    drawPath(left, curtainBrush)
    drawPath(right, curtainBrush)
    drawPath(left, Champagne.copy(alpha = 0.24f), style = Stroke(0.8.dp.toPx()))
    drawPath(right, Champagne.copy(alpha = 0.24f), style = Stroke(0.8.dp.toPx()))

    val swag = Path().apply {
        moveTo(0f, 0f)
        cubicTo(w * 0.2f, h * 0.085f, w * 0.35f, h * 0.055f, w * 0.5f, h * 0.09f)
        cubicTo(w * 0.65f, h * 0.055f, w * 0.8f, h * 0.085f, w, 0f)
    }
    drawPath(swag, Champagne.copy(alpha = 0.34f), style = Stroke(1.dp.toPx()))
}

private fun DrawScope.drawCandles(phase: Float, w: Float, h: Float) {
    val flicker = 0.82f + sin(phase * Tau * 3f) * 0.18f
    listOf(w * 0.155f, w * 0.845f).forEach { x ->
        val base = Offset(x, h * 0.72f)
        drawCircle(
            brush = Brush.radialGradient(
                listOf(CandleRose.copy(alpha = 0.24f * flicker), DeepGold.copy(alpha = 0.05f), Color.Transparent),
                center = base,
                radius = 58.dp.toPx(),
            ),
            radius = 58.dp.toPx(),
            center = base,
        )
        drawLine(
            Champagne.copy(alpha = 0.72f),
            Offset(x, base.y),
            Offset(x, base.y - 30.dp.toPx()),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawOval(
            color = Color(0xFFE8DCC2),
            topLeft = Offset(x - 4.dp.toPx(), base.y - 36.dp.toPx()),
            size = Size(8.dp.toPx(), 17.dp.toPx()),
        )
        val flame = Path().apply {
            moveTo(x, base.y - 54.dp.toPx())
            cubicTo(
                x - 7.dp.toPx(), base.y - 46.dp.toPx(),
                x - 4.dp.toPx(), base.y - 37.dp.toPx(),
                x, base.y - 35.dp.toPx(),
            )
            cubicTo(
                x + 5.dp.toPx(), base.y - 39.dp.toPx(),
                x + 6.dp.toPx(), base.y - 47.dp.toPx(),
                x, base.y - 54.dp.toPx(),
            )
        }
        drawPath(
            flame,
            Brush.verticalGradient(
                listOf(Color(0xFFFFF4CE), CandleRose, DeepGold.copy(alpha = 0.2f)),
                startY = base.y - 54.dp.toPx(),
                endY = base.y - 35.dp.toPx(),
            ),
        )
    }
}

/** 顶部五枚吊牌共用的金色帷幔，让功能菜单像同一组庄园饰品。 */
private fun DrawScope.drawMenuCanopy(w: Float, h: Float) {
    val canopy = Path().apply {
        moveTo(w * 0.04f, h * 0.055f)
        cubicTo(w * 0.24f, h * 0.125f, w * 0.38f, h * 0.055f, w * 0.5f, h * 0.095f)
        cubicTo(w * 0.62f, h * 0.055f, w * 0.76f, h * 0.125f, w * 0.96f, h * 0.055f)
    }
    drawPath(canopy, DeepGold.copy(alpha = 0.72f), style = Stroke(4.dp.toPx()))
    drawPath(canopy, Champagne.copy(alpha = 0.82f), style = Stroke(1.dp.toPx()))

    val anchors = listOf(0.106f, 0.317f, 0.551f, 0.776f, 0.921f)
    anchors.forEachIndexed { index, x ->
        val y = h * (0.073f + abs(x - 0.5f) * 0.06f)
        drawCircle(DeepGold.copy(alpha = 0.9f), 3.2.dp.toPx(), Offset(w * x, y))
        drawCircle(PaleGold.copy(alpha = 0.9f), 1.2.dp.toPx(), Offset(w * x, y))
        if (index != 2) {
            drawLine(
                Champagne.copy(alpha = 0.26f),
                Offset(w * x, y + 3.dp.toPx()),
                Offset(w * x, y + 11.dp.toPx()),
                strokeWidth = 0.7.dp.toPx(),
            )
        }
    }
}

/** 吊牌与中央角色之间的细金线，线上有缓慢移动的光点。 */
private fun DrawScope.drawMenuConstellation(phase: Float, w: Float, h: Float) {
    val anchors = listOf(0.106f, 0.317f, 0.551f, 0.776f, 0.921f)
    val target = Offset(w * 0.5f, h * 0.43f)
    anchors.forEachIndexed { index, x ->
        val start = Offset(w * x, h * 0.10f)
        val control = Offset(w * x, h * 0.29f)
        val line = Path().apply {
            moveTo(start.x, start.y)
            quadraticTo(control.x, control.y, target.x, target.y)
        }
        drawPath(line, Champagne.copy(alpha = 0.075f), style = Stroke(0.65.dp.toPx()))
        val t = (phase + index * 0.19f) % 1f
        val inv = 1f - t
        val spark = Offset(
            inv * inv * start.x + 2f * inv * t * control.x + t * t * target.x,
            inv * inv * start.y + 2f * inv * t * control.y + t * t * target.y,
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(PaleGold.copy(alpha = 0.72f), Champagne.copy(alpha = 0.12f), Color.Transparent),
                center = spark,
                radius = 7.dp.toPx(),
            ),
            radius = 7.dp.toPx(),
            center = spark,
        )
        drawCircle(PaleGold.copy(alpha = 0.82f), 1.1.dp.toPx(), spark)
    }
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
