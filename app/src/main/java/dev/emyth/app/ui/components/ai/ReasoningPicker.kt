/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.components.ai

import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.Canvas
import dev.emyth.app.ui.components.rite.paperBackground
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import me.rerere.ai.core.ReasoningLevel
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.Idea
import me.rerere.hugeicons.stroke.Idea01
import dev.emyth.app.R
import dev.emyth.app.ui.components.ui.ToggleSurface
import dev.emyth.app.ui.components.ui.icons.ReasoningHigh
import dev.emyth.app.ui.components.ui.icons.ReasoningLow
import dev.emyth.app.ui.components.ui.icons.ReasoningMedium
import kotlin.math.roundToInt
import dev.emyth.app.ui.components.rite.RiteSheetHandle
import dev.emyth.app.ui.components.rite.RiteGlyph
import dev.emyth.app.ui.theme.Rite
import dev.emyth.app.ui.theme.RiteCtl
import dev.emyth.app.ui.theme.RiteScrim
import dev.emyth.app.ui.theme.RiteSheetShape

private val levels = ReasoningLevel.entries
private val levelCount = levels.size

@Composable
fun ReasoningButton(
    modifier: Modifier = Modifier,
    onlyIcon: Boolean = false,
    reasoningLevel: ReasoningLevel,
    onUpdateReasoningLevel: (ReasoningLevel) -> Unit,
) {
    var showPicker by remember { mutableStateOf(false) }

    if (showPicker) {
        ReasoningPicker(
            reasoningLevel = reasoningLevel,
            onDismissRequest = { showPicker = false },
            onUpdateReasoningLevel = onUpdateReasoningLevel
        )
    }

    ToggleSurface(
        checked = reasoningLevel.isEnabled,
        onClick = { showPicker = true },
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier.size(24.dp),
                contentAlignment = Alignment.Center
            ) {
                ReasoningIcon(reasoningLevel)
            }
            if (!onlyIcon) Text(stringResource(R.string.setting_provider_page_reasoning))
        }
    }
}

@Composable
fun ReasoningPicker(
    reasoningLevel: ReasoningLevel,
    onDismissRequest: () -> Unit = {},
    onUpdateReasoningLevel: (ReasoningLevel) -> Unit,
) {
    val currentIndex = levels.indexOf(reasoningLevel).coerceAtLeast(0)
    var sliderValue by remember { mutableFloatStateOf(currentIndex.toFloat()) }

    LaunchedEffect(currentIndex) {
        sliderValue = currentIndex.toFloat()
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RiteSheetShape,
        containerColor = Rite.Panel,
        scrimColor = RiteScrim,
        dragHandle = { RiteSheetHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .paperBackground()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 标题
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(R.string.reasoning_picker_title),
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = stringResource(R.string.reasoning_picker_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }

            // 当前等级展示
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val iconColor by animateColorAsState(
                    if (reasoningLevel.isEnabled) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface
                )
                RiteGlyph(
                    imageVector = when (reasoningLevel) {
                        ReasoningLevel.OFF -> HugeIcons.Idea
                        ReasoningLevel.AUTO -> HugeIcons.Idea01
                        ReasoningLevel.LOW -> ReasoningLow
                        ReasoningLevel.MEDIUM -> ReasoningMedium
                        ReasoningLevel.HIGH -> ReasoningHigh
                        ReasoningLevel.XHIGH -> ReasoningHigh
                    },
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                    tint = iconColor,
                )
                Text(
                    text = reasoningLevel.label(),
                    style = MaterialTheme.typography.titleMedium,
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Material Slider 的粗轨道 + 方块滑钮是整套界面里最像原生控件的一处。
                // 换成一条极细银线：已选段亮、未选段暗，每档一枚刻点，滑钮是一枚银珠。
                val levelCountF = (levelCount - 1).toFloat()
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    val knobSize = 16.dp
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                    ) {
                        val y = size.height / 2f
                        val progress = (sliderValue / levelCountF).coerceIn(0f, 1f)
                        if (progress > 0f) {
                            drawLine(
                                color = Rite.SilverLine.copy(alpha = 0.68f),
                                start = Offset(0f, y),
                                end = Offset(size.width * progress, y),
                                strokeWidth = 1.dp.toPx(),
                            )
                        }
                        drawLine(
                            color = Rite.SilverLine.copy(alpha = 0.14f),
                            start = Offset(size.width * progress, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx(),
                        )
                        for (i in 0 until levelCount) {
                            val x = size.width * (i / levelCountF)
                            drawCircle(
                                color = Rite.SilverLine.copy(
                                    alpha = if (i <= sliderValue.roundToInt()) 0.55f else 0.18f
                                ),
                                radius = 1.5.dp.toPx(),
                                center = Offset(x, y),
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .offset(x = (maxWidth - knobSize) * (sliderValue / levelCountF))
                            .size(knobSize)
                            .drawBehind {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        listOf(
                                            Rite.Silver,
                                            Rite.SilverDim,
                                            Rite.SilverLine.copy(alpha = 0.24f),
                                        )
                                    ),
                                    radius = size.minDimension / 2f,
                                )
                            }
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .pointerInput(levelCountF) {
                                detectTapGestures { pos ->
                                    val w = size.width.toFloat()
                                    if (w > 0f) {
                                        val idx = ((pos.x / w) * levelCountF)
                                            .roundToInt().coerceIn(0, levelCount - 1)
                                        sliderValue = idx.toFloat()
                                        onUpdateReasoningLevel(levels[idx])
                                    }
                                }
                            }
                            .pointerInput(levelCountF) {
                                detectDragGestures(
                                    onDragEnd = {
                                        val idx = sliderValue.roundToInt().coerceIn(0, levelCount - 1)
                                        sliderValue = idx.toFloat()
                                        onUpdateReasoningLevel(levels[idx])
                                    }
                                ) { change, _ ->
                                    change.consume()
                                    val w = size.width.toFloat()
                                    if (w > 0f) {
                                        sliderValue = (change.position.x / w).coerceIn(0f, 1f) * levelCountF
                                    }
                                }
                            }
                    )
                }

                ReasoningScale(
                    selectedLevel = reasoningLevel,
                    onSelect = { level ->
                        sliderValue = levels.indexOf(level).toFloat()
                        onUpdateReasoningLevel(level)
                    }
                )
            }
        }
    }
}

@Composable
private fun ReasoningScale(
    selectedLevel: ReasoningLevel,
    onSelect: (ReasoningLevel) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        levels.forEach { level ->
            val selected = level == selectedLevel
            val tickColor by animateColorAsState(
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outlineVariant
            )
            val labelColor by animateColorAsState(
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant
            )

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ToggleSurface(
                    checked = selected,
                    onClick = { onSelect(level) },
                    modifier = Modifier,
                ) {
                    Column(
                        modifier = Modifier
                            .padding(horizontal = 8.dp, vertical = 10.dp)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(if (selected) 20.dp else 16.dp)
                                .height(if (selected) 6.dp else 4.dp)
                                .clip(RoundedCornerShape(1.dp))
                                .background(tickColor)
                        )
                        Text(
                            text = level.label(),
                            style = MaterialTheme.typography.labelSmall,
                            textAlign = TextAlign.Center,
                            color = labelColor,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReasoningIcon(level: ReasoningLevel) {
    when (level) {
        ReasoningLevel.OFF -> RiteGlyph(HugeIcons.Idea, null)
        ReasoningLevel.AUTO -> RiteGlyph(HugeIcons.Idea01, null)
        ReasoningLevel.LOW -> RiteGlyph(ReasoningLow, null)
        ReasoningLevel.MEDIUM -> RiteGlyph(ReasoningMedium, null)
        ReasoningLevel.HIGH -> RiteGlyph(ReasoningHigh, null)
        ReasoningLevel.XHIGH -> RiteGlyph(ReasoningHigh, null)
    }
}

@Composable
private fun ReasoningLevel.label(): String = when (this) {
    ReasoningLevel.OFF -> stringResource(R.string.reasoning_off)
    ReasoningLevel.AUTO -> stringResource(R.string.reasoning_auto)
    ReasoningLevel.LOW -> stringResource(R.string.reasoning_light)
    ReasoningLevel.MEDIUM -> stringResource(R.string.reasoning_medium)
    ReasoningLevel.HIGH -> stringResource(R.string.reasoning_heavy)
    ReasoningLevel.XHIGH -> stringResource(R.string.reasoning_xhigh)
}

@Composable
@Preview(showBackground = true)
private fun ReasoningPickerPreview() {
    MaterialTheme {
        var level by remember { mutableStateOf(ReasoningLevel.AUTO) }
        ReasoningPicker(
            reasoningLevel = level,
            onUpdateReasoningLevel = { level = it }
        )
    }
}
