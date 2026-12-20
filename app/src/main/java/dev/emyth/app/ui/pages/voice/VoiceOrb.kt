/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.pages.voice

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SweepGradient
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.emyth.app.ui.theme.themeArt
import kotlin.math.abs
import kotlin.math.sin

/**
 * 银盘 (通话页的光轮)
 *
 * 原来这里是一只天蓝色的流动光球（ChatGPT 语音模式那一套），
 * 在整页冷银的圣仪里，它像贴上去的一颗塑料糖。
 *
 * 现在改成一枚银盘：
 *   - 中心是一面银面（径向高光，从左上受光）
 *   - 外面套几道极细的同心银环，环上有一道缓慢游走的亮弧
 *   - 最外是极淡的银雾，不发光，只把周围的暗压下去一点
 *
 * 说话时银面随音量起伏，聆听时环转快一点，
 * 安静时几乎不动——整页因此有了"一件器物在听你说话"的感觉。
 */
@Composable
fun VoiceOrb(
    modifier: Modifier = Modifier,
    amplitudes: List<Float> = emptyList(),
    status: VoiceCallStatus = VoiceCallStatus.Idle,
    baseColor: Color = Color(0xFFABB0B8), // 银蓝（全站唯一强调色）
    accentColor: Color = Color(0xFFF2F2F4), // 银面
    size: Dp = 240.dp,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "voice_orb")

    // 流动速度: Processing 时更快, 营造"在思考"的感觉
    val rotationDurationMs = when (status) {
        VoiceCallStatus.Processing -> 4000
        VoiceCallStatus.Speaking -> 6000
        VoiceCallStatus.Listening -> 8000
        else -> 12000
    }
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(rotationDurationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    // 呼吸缩放
    val breatheDurationMs = when (status) {
        VoiceCallStatus.Processing -> 1200
        VoiceCallStatus.Speaking -> 1800
        VoiceCallStatus.Listening -> 2400
        else -> 4000
    }
    val breathe by infiniteTransition.animateFloat(
        initialValue = 0.9f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(breatheDurationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathe"
    )

    // 振幅 -> 强度
    val currentAmplitude = if (amplitudes.isNotEmpty()) {
        amplitudes.takeLast(4).average().toFloat()
    } else {
        0f
    }
    val intensity = when (status) {
        VoiceCallStatus.Listening -> (currentAmplitude * 0.8f + 0.15f).coerceIn(0.15f, 0.8f)
        VoiceCallStatus.Speaking -> 0.5f + (currentAmplitude * 0.3f)
        VoiceCallStatus.Processing -> 0.25f
        VoiceCallStatus.Error -> 0.1f
        VoiceCallStatus.Idle -> 0.08f
    }

    val scale = breathe + intensity * 0.3f

    // 盘面素材：主题包可换（themeArt 是 @Composable，必须在 Canvas 外面取）
    val discArt = themeArt("voiceDisc", 0)

    // 银盘本体：中心银面 + 同心细环 + 一道游走的亮弧。
    // 全部用银，不用蓝；亮度只靠 alpha 与笔画画出来。
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
    // 盘面素材：主题包可换成唱片 / 花盘 / 月相
    if (discArt != 0) {
        Image(
            painter = painterResource(discArt),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize().alpha(0.20f),
        )
    }
    Canvas(
        modifier = Modifier.fillMaxSize()
    ) {
        val canvasSize = this.size.minDimension
        val center = Offset(canvasSize / 2, canvasSize / 2)
        val baseRadius = canvasSize / 2 * 0.52f

        // 最外：银雾。只把周围压暗，不发光。
        for (i in 4 downTo 1) {
            val layerRadius = baseRadius * scale * (1f + i * 0.30f)
            drawCircle(
                color = baseColor.copy(alpha = (0.018f / i) * (1f + intensity * 0.6f)),
                radius = layerRadius,
                center = center
            )
        }

        // 中心银面：径向高光，左上受光
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.16f + intensity * 0.16f),
                    baseColor.copy(alpha = 0.09f),
                    Color.Transparent
                ),
                center = Offset(
                    center.x - baseRadius * 0.26f,
                    center.y - baseRadius * 0.30f
                ),
                radius = baseRadius * 1.5f
            ),
            radius = baseRadius * scale,
            center = center
        )

        // 同心银环：三道，越外越淡
        val ringRadii = listOf(1.02f, 1.16f, 1.32f)
        ringRadii.forEachIndexed { idx, factor ->
            drawCircle(
                color = baseColor.copy(alpha = 0.26f - idx * 0.07f),
                radius = baseRadius * factor * scale,
                center = center,
                style = Stroke(width = 1f + idx * 0.4f)
            )
        }

        // 一道游走的亮弧：环上只亮一小段，像指针扫过
        val arcRadius = baseRadius * 1.16f * scale
        val sweep = (rotation % 360f)
        rotate(degrees = sweep, pivot = center) {
            drawArc(
                color = accentColor.copy(alpha = 0.42f * (0.35f + intensity)),
                startAngle = -26f,
                sweepAngle = 52f,
                useCenter = false,
                topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
                size = androidx.compose.ui.geometry.Size(arcRadius * 2f, arcRadius * 2f),
                style = Stroke(width = 2f)
            )
        }

        // 盘心一枚极小的银点：视线落点
        drawCircle(
            color = accentColor.copy(alpha = 0.30f + intensity * 0.22f),
            radius = baseRadius * (0.035f + intensity * 0.03f),
            center = center
        )
    }
    }
}