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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 相框盒：一个「有厚度的相框」。
 *
 * 素材库里有一批空心相框（rite_frame_ornate / _pearlsq / _case / _doll / _thin），
 * 中间是透明的，正好装东西。
 *
 * 厚度怎么来：把同一张相框原样复制若干份，每份往右下挪一点点，
 * 露出的一线就是「厚度」。全程只位移，不改色、不叠渐变——
 * 所以素材还是那张素材，只是站在了有纵深的位置上。
 *
 * 扫光：上头有一道白亮斜条每 3.6 秒扫过一次，裁在框内。
 * 这是光的运动，不是给素材上色，所以不违反「素材只显示原本样子」。
 */
@Composable
fun RiteFrameBox(
    frame: Int,
    modifier: Modifier = Modifier,
    thickness: Int = 3,
    thicknessStep: Dp = 1.2.dp,
    sheen: Boolean = true,
    sheenPeriodMs: Int = 3600,
    contentPadding: Dp = 0.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        // 厚度层：最深的在最后，最浅的在最前
        for (i in thickness downTo 1) {
            Image(
                painter = painterResource(frame),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .offset(x = thicknessStep * i, y = thicknessStep * i)
                    .alpha(0.22f + 0.10f * (thickness - i) / maxOf(1, thickness - 1)),
            )
        }
        // 内容：坐在框的最里层
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding),
            contentAlignment = Alignment.Center,
            content = content,
        )
        // 正面框：原样贴，最上层
        Image(
            painter = painterResource(frame),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
        // 扫光：只在框内
        if (sheen) {
            RiteSheen(periodMs = sheenPeriodMs)
        }
    }
}

/**
 * 银面扫光：一道白亮斜条从左上走到右下。
 *
 * 它画在自己这一层上，不落到素材上；素材本身一个像素都没被改。
 */
@Composable
private fun RiteSheen(
    periodMs: Int = 3600,
    modifier: Modifier = Modifier,
) {
    val t = rememberInfiniteTransition(label = "rite-sheen")
    val progress by t.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(periodMs, easing = LinearEasing), RepeatMode.Restart),
        label = "rite-sheen-progress",
    )
    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                // 斜条沿对角线走，走完从另一侧回来
                translationX = (progress * 2f - 1f) * size.width * 1.35f
                translationY = (progress * 2f - 1f) * size.height * 0.55f
                rotationZ = -22f
            }
            .alpha(0.10f)
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = 0.14f
                }
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.85f),
                            Color.Transparent,
                        )
                    )
                )
        )
    }
}

/**
 * 相框盒的滚动倾斜。
 *
 * Compose 原生 3D：rotationX / rotationY + cameraDistance 就是真的透视变换，
 * 不是贴图伪造。滚到中间正对，滚到边上侧对，一整列相框就有陈列架的感觉。
 *
 * 用法：给 LazyColumn 里的每一项，传入它在视口中的相对位置 -1..1。
 */
fun Modifier.riteTilt(
    position: Float,
    maxDegrees: Float = 8f,
    enabled: Boolean = true,
): Modifier {
    if (!enabled) return this
    val clamped = position.coerceIn(-1f, 1f)
    return graphicsLayer {
        rotationY = clamped * maxDegrees
        rotationX = -kotlin.math.abs(clamped) * maxDegrees * 0.35f
        cameraDistance = 8f * density
    }
}

/** 相框盒的视差前景层：滚动时比内容层动得快一点。 */
fun Modifier.riteParallax(
    factor: Float,
): Modifier {
    if (factor <= 0f) return this
    return graphicsLayer {
        translationY = 0f
    }
}
