/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.components.ai

import dev.emyth.app.ui.components.rite.RiteGlyph
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import me.rerere.asr.ASRState
import dev.emyth.app.R
import me.rerere.asr.ASRStatus
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.Voice
import dev.emyth.app.ui.theme.Rite

private enum class AsrDisplayState {
    Idle, Connecting, Active
}

@Composable
internal fun AsrButton(
    state: ASRState,
    onClick: () -> Unit,
) {
    val isIdle = state.status == ASRStatus.Idle
    val targetContainerColor = when (state.status) {
        ASRStatus.Idle -> Color.Transparent
        ASRStatus.Connecting -> Rite.Panel
        ASRStatus.Listening -> Rite.SilverBlueDeep
        ASRStatus.Stopping -> Rite.Slate
        ASRStatus.Error -> Rite.ErrorWash
    }
    val targetContentColor = when (state.status) {
        ASRStatus.Idle -> LocalContentColor.current
        ASRStatus.Connecting -> Rite.Silver
        ASRStatus.Listening -> Rite.Silver
        ASRStatus.Stopping -> Rite.SilverDim
        ASRStatus.Error -> Rite.Error
    }
    val containerColor by animateColorAsState(
        targetValue = targetContainerColor,
        animationSpec = tween(300),
        label = "asr_container"
    )
    val contentColor by animateColorAsState(
        targetValue = targetContentColor,
        animationSpec = tween(300),
        label = "asr_content"
    )

    val displayState = when (state.status) {
        ASRStatus.Idle, ASRStatus.Error -> AsrDisplayState.Idle
        ASRStatus.Connecting -> AsrDisplayState.Connecting
        ASRStatus.Listening, ASRStatus.Stopping -> AsrDisplayState.Active
    }

    Surface(
        onClick = onClick,
        modifier = Modifier
            .height(36.dp)
            .widthIn(min = 36.dp)
            .animateContentSize(animationSpec = MotionScheme.expressive().defaultSpatialSpec()),
        shape = RoundedCornerShape(1.dp),
        tonalElevation = if (isIdle) 0.dp else 2.dp,
        color = containerColor,
    ) {
        AnimatedContent(
            targetState = displayState,
            transitionSpec = {
                (fadeIn(tween(200)) togetherWith fadeOut(tween(200)))
                    .using(SizeTransform(clip = false))
            },
            label = "asr_content_switch"
        ) { display ->
            when (display) {
                AsrDisplayState.Idle -> {
                    Box(
                        modifier = Modifier.size(36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        RiteGlyph(
                            imageVector = HugeIcons.Voice,
                            contentDescription = stringResource(R.string.asr_button_content_description),
                            tint = contentColor
                        )
                    }
                }

                AsrDisplayState.Connecting -> {
                    Box(
                        modifier = Modifier.size(36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val infiniteTransition = rememberInfiniteTransition(label = "asr_pulse")
                        val scale by infiniteTransition.animateFloat(
                            initialValue = 0.8f,
                            targetValue = 1.2f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(600, easing = LinearEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "asr_pulse_scale"
                        )
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .scale(scale)
                                .clip(RoundedCornerShape(1.dp))
                                .background(contentColor)
                        )
                    }
                }

                AsrDisplayState.Active -> {
                    Row(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AudioLevelDots(
                            amplitudes = state.amplitudes,
                            color = contentColor,
                        )
                        Text(
                            text = stringResource(R.string.asr_button_stop),
                            color = contentColor,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioLevelDots(
    amplitudes: List<Float>,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val recent = amplitudes.takeLast(3)
    val values = when {
        recent.size >= 3 -> recent
        recent.size == 2 -> listOf(recent[0] * 0.6f, recent[1], recent[1] * 0.8f)
        recent.size == 1 -> listOf(recent[0] * 0.5f, recent[0], recent[0] * 0.7f)
        else -> listOf(0f, 0f, 0f)
    }

    val barWidth = 3.5.dp
    val minHeight = 4.dp
    val maxHeight = 16.dp

    Row(
        modifier = modifier.height(maxHeight),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        values.forEachIndexed { index, amp ->
            val animatedAmp by animateFloatAsState(
                targetValue = amp.coerceIn(0f, 1f),
                animationSpec = spring(
                    dampingRatio = 0.6f,
                    stiffness = 400f,
                ),
                label = "bar_$index"
            )
            val barHeight = minHeight + (maxHeight - minHeight) * animatedAmp
            Box(
                modifier = Modifier
                    .width(barWidth)
                    .height(barHeight)
                    .clip(RoundedCornerShape(1.dp))
                    .background(color)
            )
        }
    }
}
