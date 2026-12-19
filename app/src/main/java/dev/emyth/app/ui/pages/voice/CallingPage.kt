/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.pages.voice

import dev.emyth.app.ui.components.rite.RiteGlyph
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.Cancel01
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import dev.emyth.app.R

// 跟通话页同一套冷银：底、深、银、暗银、银线
// 中性灰：原来这几个值都带蓝（B 通道比 R 高 20 以上），
// 整页看过去发紫。现在三通道等值，只剩灰阶。
private val RiteBase = Color(0xFF0B0B0C)
private val RiteDeep = Color(0xFF151517)
private val Silver = Color(0xFFECECEE)
private val SilverDim = Color(0xFF9C9CA1)
private val SilverLine = Color(0xFFCFCFD4)

/**
 * 呼叫中界面（用户主动呼叫我，等待 AI 自主决定接/拒）。
 *
 * 版式照搬接通页的那一套仪式：顶部一道银线垂下来，正中光环 + 金属相框，
 * 相框里不是头像而是一只缓慢扇翅的白蛾——它是「信号正在飞过去」的那个东西。
 * 取消键是同一块金属盘，只是外圈更亮，不再用一块红色实心圆。
 */
@Composable
fun CallingPage(
    assistantName: String,
    onCancel: () -> Unit,
) {
    // 返回键 = 取消呼叫
    BackHandler { onCancel() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RiteBase)
            .drawBehind {
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(RiteBase, RiteDeep, Color(0xFF09090A))
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF26303F).copy(alpha = 0.55f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.82f, size.height * 0.18f),
                        radius = size.maxDimension * 0.7f
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            SilverLine.copy(alpha = 0.10f),
                            Color.Transparent
                        ),
                        center = Offset(size.width / 2f, size.height * 0.42f),
                        radius = size.maxDimension * 0.6f
                    )
                )
            }
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 顶部：一道垂下的银线 + 呼叫提示
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 34.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(52.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, SilverLine.copy(alpha = 0.55f))
                            )
                        )
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "CALLING...",
                    color = SilverDim,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Serif,
                    letterSpacing = 4.sp,
                )
                Spacer(modifier = Modifier.size(14.dp))
                Text(
                    text = assistantName.ifBlank { "AI 助手" }.uppercase(),
                    color = Silver,
                    fontSize = 15.sp,
                    fontFamily = FontFamily.Serif,
                    letterSpacing = 7.sp,
                )
            }

            // 中部：光环 + 相框 + 扇翅的蛾
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                    modifier = Modifier.size(272.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                    CallingRipple(Modifier.size(272.dp))
                    Image(
                        painter = painterResource(R.drawable.voice_halo),
                        contentDescription = null,
                        modifier = Modifier
                            .size(238.dp)
                            .alpha(0.16f)
                            .slowSpin(),
                        contentScale = ContentScale.Fit,
                    )
                    // 一圈极淡的银线：不描形、不画椭圆，只作为呼吸的环
                    Box(
                        modifier = Modifier
                            .size(168.dp)
                            .drawBehind {
                                drawCircle(
                                    color = SilverLine.copy(alpha = 0.24f),
                                    radius = size.minDimension / 2f - 1.dp.toPx(),
                                    style = Stroke(width = 1.dp.toPx()),
                                )
                            },
                    )
                    CallingMoth(size = 128.dp)
                }
            }

            // 底部：取消盘
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(bottom = 64.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.35f))
                        .drawBehind {
                            drawCircle(
                                color = SilverLine.copy(alpha = 0.5f),
                                radius = size.minDimension / 2f - 1.dp.toPx(),
                                style = Stroke(width = 1.dp.toPx())
                            )
                        }
                        .clickable(onClick = onCancel),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(R.drawable.voice_plate),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize().alpha(0.5f),
                        contentScale = ContentScale.Crop,
                    )
                        RiteGlyph(
                            imageVector = HugeIcons.Cancel01,
                            contentDescription = "取消呼叫",
                        tint = Silver,
                        modifier = Modifier.size(24.dp)
                        )
                    }
                Spacer(modifier = Modifier.size(14.dp))
                Text(
                    text = "取消",
                    color = SilverDim.copy(alpha = 0.8f),
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Serif,
                    letterSpacing = 3.sp,
                )
            }
        }
    }
}

/**
 * 三圈极慢向外推进的银环：比接通页更慢，表示「还在等」。
 */
@Composable
private fun CallingRipple(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "calling-ripple")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(6200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "calling-ripple-phase"
    )
    Canvas(modifier = modifier) {
        val maxRadius = size.minDimension / 2f
        val stroke = 1.dp.toPx()
        repeat(3) { index ->
            val frac = (progress + index / 3f) % 1f
            val radius = maxRadius * (0.42f + 0.58f * frac)
            val a = 0.45f * (1f - frac)
            if (a > 0.01f) {
                drawCircle(
                    color = SilverLine.copy(alpha = a * 0.7f),
                    radius = radius,
                    style = Stroke(width = stroke)
                )
            }
        }
    }
}

/**
 * 相框里的白蛾：一直轻扇，翅膀开合的幅度很小，像在喘。
 */
@Composable
private fun CallingMoth(size: androidx.compose.ui.unit.Dp) {
    val transition = rememberInfiniteTransition(label = "calling-moth")
    val flutter by transition.animateFloat(
        initialValue = 0.62f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1180, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "calling-moth-flutter"
    )
    val drift by transition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "calling-moth-drift"
    )
    Image(
        painter = painterResource(R.drawable.home_moth),
        contentDescription = null,
        colorFilter = ColorFilter.tint(Silver.copy(alpha = 0.9f)),
        contentScale = ContentScale.Fit,
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                scaleX = flutter
                rotationZ = drift
            },
    )
}

/**
 * 极慢自转，用在光环上。
 */
@Composable
private fun Modifier.slowSpin(durationMs: Int = 42000): Modifier {
    val transition = rememberInfiniteTransition(label = "slow-spin")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "slow-spin-angle"
    )
    return this.graphicsLayer { rotationZ = angle }
}
