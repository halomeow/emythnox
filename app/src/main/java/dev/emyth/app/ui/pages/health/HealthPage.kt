/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.pages.health

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.emyth.app.ui.components.rite.riteEdgeLine
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.Alert01
import me.rerere.hugeicons.stroke.Pulse01
import me.rerere.hugeicons.stroke.Zap
import dev.emyth.app.data.gadgetbridge.DailySummary
import dev.emyth.app.data.gadgetbridge.HealthUiState
import dev.emyth.app.data.gadgetbridge.SleepSummary
import dev.emyth.app.data.gadgetbridge.StepsRange
import dev.emyth.app.ui.components.nav.BackButton
import dev.emyth.app.ui.theme.CustomColors
import dev.emyth.app.utils.plus
import org.koin.androidx.compose.koinViewModel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBar
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import dev.emyth.app.R
import dev.emyth.app.ui.components.ui.DotLoading
import dev.emyth.app.ui.theme.Rite

/**
 * 脉息：手环里记下的心跳、步数、睡眠，摊成一册脉案。
 * 全直角银线，图表也只用银蓝到银白的层次，不出现饱和红蓝紫。
 */
private val SlabShape = RoundedCornerShape(2.dp)

/** 图表里的三档银：重（高）、中（均）、轻（低） */
private val RiteHigh = Color(0xFFDDE4F0)
private val RiteMid = Color(0xFF9DB2CE)
private val RiteLow = Color(0xFF5C6B82)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HealthPage(vm: HealthVM = koinViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        vm.onPermissionResult(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                android.os.Environment.isExternalStorageManager()
            } else true
        )
    }

    Scaffold(
        containerColor = Rite.Void,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        color = Rite.Silver,
                        fontFamily = FontFamily.Serif,
                        letterSpacing = 3.sp,
                        fontSize = 18.sp,
                        text = "脉　息",
            )
        },
                navigationIcon = { BackButton() },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            HealthBackdrop()
        when {
            state.isLoading -> {
                Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) { DotLoading(size = 7.dp, color = Rite.SilverBlue) }
            }

            !vm.hasManageStoragePermission() -> {
                    NoticePane(
                        icon = HugeIcons.Alert01,
                        title = "需要存储权限读取脉案",
                        body = "用于读取手环导出的数据库文件。",
                        actionText = "授予权限",
                        onAction = {
                        vm.requestStoragePermissionIntent()?.let { permissionLauncher.launch(it) }
                        },
                )
            }

            !state.dbFileExists -> {
                    NoticePane(
                        icon = HugeIcons.Alert01,
                        title = "未找到手环数据库",
                        body = "请在 Gadgetbridge 设置中开启自动导出数据库。\n预期路径：/sdcard/Download/手环/Gadgetbridge.db",
                        hint = state.error,
                        actionText = "再看一次",
                        onAction = { vm.checkAndLoad() },
                )
            }

            state.error != null -> {
                    NoticePane(
                        icon = HugeIcons.Alert01,
                        title = "脉案打不开",
                        body = state.error!!,
                        actionText = "再试一次",
                        onAction = { vm.checkAndLoad() },
                )
            }

            else -> {
                HealthContent(
                    state = state,
                    onStepsRangeChange = { vm.setStepsRange(it) },
                )
            }
        }
    }
}
}

/* --------------------------------------------------------------------------- */

@Composable
private fun HealthBackdrop() {
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF0B0C10), Rite.Void, Color(0xFF07080A))
            )
                )
        )
        val transition = rememberInfiniteTransition(label = "health")
        val breath by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(3600, easing = LinearOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "health-breath",
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Rite.SilverBlueDeep.copy(alpha = 0.34f + breath * 0.12f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.5f, -size.height * 0.03f),
                    radius = size.height * 0.46f,
                ),
                radius = size.height * 0.46f,
                center = Offset(size.width * 0.5f, -size.height * 0.03f),
            )
            val x = size.width * 0.5f
            drawLine(
                brush = Brush.verticalGradient(
                    listOf(
                        Color.Transparent,
                        Rite.SilverLine.copy(alpha = 0.10f + breath * 0.04f),
                        Color.Transparent,
                    )
                ),
                start = Offset(x, 0f),
                end = Offset(x, size.height * 0.5f),
                strokeWidth = 0.8f,
            )
        }
    }
}

/** 居中的提示页：垂银 + 图标 + 两行字 + 一枚银键 */
@Composable
private fun NoticePane(
    icon: ImageVector,
    title: String,
    body: String,
    actionText: String,
    onAction: () -> Unit,
    hint: String? = null,
) {
        Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 34.dp),
        verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(34.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Rite.SilverLine.copy(alpha = 0.4f))
                    )
                )
        )
        Spacer(Modifier.height(16.dp))
            Icon(
            imageVector = icon,
                contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = Rite.SilverDim.copy(alpha = 0.7f),
            )
        Spacer(Modifier.height(14.dp))
            Text(
            text = title,
            color = Rite.Silver,
            fontFamily = FontFamily.Serif,
            fontSize = 13.5.sp,
            letterSpacing = 2.sp,
                textAlign = TextAlign.Center,
            )
        Spacer(Modifier.height(8.dp))
            Text(
            text = body,
            color = Rite.SilverDim.copy(alpha = 0.55f),
            fontFamily = FontFamily.Serif,
            fontSize = 11.sp,
            lineHeight = 18.sp,
                textAlign = TextAlign.Center,
            )
        if (hint != null) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = hint,
                color = Rite.Error.copy(alpha = 0.8f),
                fontFamily = FontFamily.Serif,
                fontSize = 10.sp,
                lineHeight = 16.sp,
                textAlign = TextAlign.Center,
                    )
        }
        Spacer(Modifier.height(20.dp))
        Row(
            modifier = Modifier
                .clip(SlabShape)
                .riteEdgeLine(Rite.SilverLine.copy(alpha = 0.4f))
                .clickable(onClick = onAction)
                .padding(horizontal = 18.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                text = actionText,
                color = Rite.Silver,
                fontFamily = FontFamily.Serif,
                fontSize = 12.sp,
                letterSpacing = 2.sp,
                    )
        }
    }
}

@Composable
private fun HealthContent(
    state: HealthUiState,
    onStepsRangeChange: (StepsRange) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 26.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item("head") { PulseHeader() }
        item("pulse") {
            PulseSlab(
                heartRate = state.currentHeartRate,
            )
        }
        item("today") {
            TodaySlab(
                steps = state.todaySteps,
                calories = state.todayCalories,
                spo2 = state.latestSpo2,
                stress = state.latestStress,
            )
        }
        item("steps") {
            StepsSlab(
                summaries = if (state.stepsRange == StepsRange.SEVEN_DAYS) state.dailySummaries7 else state.dailySummaries30,
                range = state.stepsRange,
                onRangeChange = onStepsRangeChange,
            )
        }
        item("hr") {
            HeartRateSlab(summaries = state.dailySummaries7)
        }
        item("sleep") {
            SleepSlab(summaries = state.sleepSummaries)
        }
        item("spo2") {
            Spo2StressSlab(
                spo2 = state.latestSpo2,
                stress = state.latestStress,
            )
        }
    }
}

@Composable
private fun PulseHeader() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(30.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Rite.SilverLine.copy(alpha = 0.5f))
                    )
                )
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = "脉　案",
            color = Rite.Silver,
            fontFamily = FontFamily.Serif,
            fontSize = 19.sp,
            letterSpacing = 7.sp,
        )
        Spacer(Modifier.height(5.dp))
        Text(
            text = "手环记下的日子 · PULSE",
            color = Rite.SilverDim.copy(alpha = 0.5f),
            fontFamily = FontFamily.Serif,
            fontSize = 9.sp,
            letterSpacing = 2.4.sp,
        )
        Spacer(Modifier.height(10.dp))
    }
}

/** 板：直角石板 + 0.8dp 银线 + 左缘竖银线 */
@Composable
private fun RiteSlab(
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
        Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(SlabShape)
            .background(Rite.Slate.copy(alpha = 0.72f))
            .riteEdgeLine(Rite.SilverLine.copy(alpha = 0.13f)),
    ) {
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(64.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            Rite.SilverLine.copy(alpha = 0.4f),
                            Color.Transparent,
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 13.dp, end = 14.dp, top = 13.dp, bottom = 13.dp),
            content = content,
        )
    }
}

/** 板名：一小段横银线 + 中文 + 英文 */
@Composable
private fun SlabTitle(title: String, caption: String? = null, icon: ImageVector? = null) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(12.dp)
                .height(0.9.dp)
                .background(Rite.SilverLine.copy(alpha = 0.45f))
        )
        Spacer(Modifier.width(8.dp))
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(13.dp),
                tint = Rite.SilverBlue.copy(alpha = 0.8f),
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = title,
            color = Rite.SilverDim.copy(alpha = 0.88f),
            fontFamily = FontFamily.Serif,
            fontSize = 11.sp,
            letterSpacing = 2.sp,
        )
        if (caption != null) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = caption,
                color = Rite.SilverDim.copy(alpha = 0.3f),
                fontFamily = FontFamily.Serif,
                fontSize = 7.5.sp,
                letterSpacing = 1.6.sp,
            )
        }
    }
}

/** 实时心率：一圈缓慢呼吸的银环 + 大号衬线数字 */
@Composable
private fun PulseSlab(heartRate: Int?) {
    val transition = rememberInfiniteTransition(label = "pulse")
    val beat by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(920), RepeatMode.Reverse),
        label = "pulse-beat",
    )
    RiteSlab {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier = Modifier.size(60.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.size(60.dp)) {
                    val stroke = 1.2f
                    val radius = (size.minDimension - stroke) / 2
                    drawCircle(
                        color = Rite.SilverBlueDeep.copy(alpha = 0.55f),
                        radius = radius,
                        style = Stroke(width = stroke),
                    )
                    drawCircle(
                        color = Rite.SilverBlue.copy(alpha = 0.10f + beat * 0.36f),
                        radius = radius,
                        style = Stroke(width = stroke * 1.6f),
                    )
                }
                Icon(
                    imageVector = HugeIcons.Pulse01,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    tint = Rite.Silver.copy(alpha = 0.82f),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "实时心率",
                    color = Rite.SilverDim.copy(alpha = 0.55f),
                    fontFamily = FontFamily.Serif,
                    fontSize = 9.5.sp,
                    letterSpacing = 2.sp,
                )
                Spacer(Modifier.height(5.dp))
                if (heartRate != null && heartRate > 0) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            text = "$heartRate",
                            color = Rite.Silver,
                            fontFamily = FontFamily.Serif,
                            fontSize = 34.sp,
                            letterSpacing = 1.sp,
                        )
                        Text(
                            text = "BPM",
                            color = Rite.SilverDim.copy(alpha = 0.45f),
                            fontFamily = FontFamily.Serif,
                            fontSize = 9.sp,
                            letterSpacing = 1.6.sp,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                    }
                } else {
                    Text(
                        text = "暂无数据",
                        color = Rite.SilverDim.copy(alpha = 0.45f),
                        fontFamily = FontFamily.Serif,
                        fontSize = 15.sp,
                    )
                }
            }
        }
    }
}

/** 今日四格：步数 / 卡路里 / 血氧 / 压力 */
@Composable
private fun TodaySlab(steps: Int, calories: Int?, spo2: Int?, stress: Int?) {
    RiteSlab {
        SlabTitle("今日概览", "TODAY")
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
) {
            OverviewItem(label = "步数", value = steps.toString(), icon = HugeIcons.Zap)
            OverviewItem(label = "卡路里", value = calories?.toString() ?: "--", icon = HugeIcons.Zap)
            OverviewItem(label = "血氧", value = if (spo2 != null) "$spo2%" else "--", icon = HugeIcons.Pulse01)
            OverviewItem(label = "压力", value = stress?.toString() ?: "--", icon = HugeIcons.Alert01)
        }
    }
}

@Composable
private fun OverviewItem(icon: ImageVector, label: String, value: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            tint = Rite.SilverBlue.copy(alpha = 0.72f),
        )
        Text(
            text = value,
            color = Rite.Silver,
            fontFamily = FontFamily.Serif,
            fontSize = 15.sp,
            letterSpacing = 0.6.sp,
        )
        Text(
            text = label,
            color = Rite.SilverDim.copy(alpha = 0.4f),
            fontFamily = FontFamily.Serif,
            fontSize = 8.5.sp,
            letterSpacing = 1.4.sp,
        )
    }
}

/** 步数柱：七根竖银牌，越高越亮，底部一道银基线 */
@Composable
private fun StepsSlab(
    summaries: List<DailySummary>,
    range: StepsRange,
    onRangeChange: (StepsRange) -> Unit,
) {
    RiteSlab {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
            SlabTitle("步数", "STEPS", HugeIcons.Zap)
            Spacer(Modifier.weight(1f))
            RangeKey(
                label = "7",
                selected = range == StepsRange.SEVEN_DAYS,
                onClick = { onRangeChange(StepsRange.SEVEN_DAYS) },
            )
            Spacer(Modifier.width(6.dp))
            RangeKey(
                label = "30",
                selected = range == StepsRange.THIRTY_DAYS,
                onClick = { onRangeChange(StepsRange.THIRTY_DAYS) },
            )
                }
        Spacer(Modifier.height(14.dp))
            if (summaries.isEmpty()) {
            EmptyRow("暂无数据")
            } else {
            StepsBarChart(
                summaries = summaries,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp),
            )
        }
    }
}

@Composable
private fun RangeKey(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(SlabShape)
            .background(if (selected) Rite.SilverBlueDeep.copy(alpha = 0.6f) else Color.Transparent)
            .border(
                0.8.dp,
                if (selected) Rite.SilverLine.copy(alpha = 0.45f) else Rite.Outline,
                SlabShape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 4.dp),
) {
        Text(
            text = label,
            color = if (selected) Rite.Silver else Rite.SilverDim.copy(alpha = 0.5f),
            fontFamily = FontFamily.Serif,
            fontSize = 9.5.sp,
            letterSpacing = 1.sp,
        )
    }
}

@Composable
private fun EmptyRow(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(90.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = Rite.SilverDim.copy(alpha = 0.4f),
            fontFamily = FontFamily.Serif,
            fontSize = 11.sp,
            letterSpacing = 1.6.sp,
        )
    }
}

@Composable
private fun StepsBarChart(summaries: List<DailySummary>, modifier: Modifier = Modifier) {
    val textMeasurer = rememberTextMeasurer()
    val labelColor = Rite.SilverDim.copy(alpha = 0.42f)
    val dateFormatter = remember { DateTimeFormatter.ofPattern("M/d") }
    val maxSteps = summaries.maxOfOrNull { it.steps }?.coerceAtLeast(1) ?: 1

    Canvas(modifier = modifier) {
        val baseY = size.height - 22f
        val barAreaHeight = baseY - 12f
        val slot = size.width / summaries.size
        val barWidth = slot * 0.44f

        // 基线：一整道银线
        drawLine(
            brush = Brush.horizontalGradient(
                listOf(
                    Color.Transparent,
                    Rite.SilverLine.copy(alpha = 0.28f),
                    Color.Transparent,
                )
            ),
            start = Offset(0f, baseY),
            end = Offset(size.width, baseY),
            strokeWidth = 1f,
        )

        summaries.forEachIndexed { index, summary ->
            val x = index * slot + (slot - barWidth) / 2
            val barHeight = (summary.steps.toFloat() / maxSteps) * barAreaHeight

            // 柱体：由暗银往上走到银白
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(
                        Rite.Silver.copy(alpha = 0.86f),
                        Rite.SilverBlue.copy(alpha = 0.42f),
                    ),
                    startY = baseY - barHeight,
                    endY = baseY,
                ),
                topLeft = Offset(x, baseY - barHeight),
                size = Size(barWidth, barHeight),
            )
            // 柱顶一线亮银
            drawLine(
                color = Rite.Silver.copy(alpha = 0.9f),
                start = Offset(x, baseY - barHeight),
                end = Offset(x + barWidth, baseY - barHeight),
                strokeWidth = 1.2f,
            )

            // 日期只在柱子稀疏时标，避免糊成一片
            if (summaries.size <= 10) {
            val dateText = summary.date.format(dateFormatter)
                val layout = textMeasurer.measure(
                dateText,
                    style = TextStyle(color = labelColor, fontSize = with(density) { 8.5.dp.toSp() }),
            )
            drawText(
                    layout,
                    topLeft = Offset(x + barWidth / 2 - layout.size.width / 2, baseY + 5f),
                )
            }
        }
    }
}

/** 心率三条线：高/均/低 */
@Composable
private fun HeartRateSlab(summaries: List<DailySummary>) {
    RiteSlab {
        SlabTitle("心率趋势", "近七日 · PULSE", HugeIcons.Pulse01)
        Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
            LegendItem(color = RiteHigh, label = "最高")
            LegendItem(color = RiteMid, label = "平均")
            LegendItem(color = RiteLow, label = "最低")
            }
        Spacer(Modifier.height(12.dp))
            val hasData = summaries.any { it.hrMax != null || it.hrAvg != null || it.hrMin != null }
            if (!hasData) {
            EmptyRow("暂无数据")
            } else {
            HeartRateChart(
                summaries = summaries,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp),
            )
        }
    }
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(width = 12.dp, height = 1.6.dp)
                .background(color)
        )
        Text(
            text = label,
            color = Rite.SilverDim.copy(alpha = 0.45f),
            fontFamily = FontFamily.Serif,
            fontSize = 9.sp,
            letterSpacing = 1.2.sp,
        )
    }
}

@Composable
private fun HeartRateChart(summaries: List<DailySummary>, modifier: Modifier = Modifier) {
    val textMeasurer = rememberTextMeasurer()
    val dateFormatter = remember { DateTimeFormatter.ofPattern("M/d") }
    val labelColor = Rite.SilverDim.copy(alpha = 0.38f)

    val hrValues = summaries.mapNotNull { listOfNotNull(it.hrMax, it.hrAvg, it.hrMin) }.flatten()
    val minHr = hrValues.minOrNull()?.coerceAtMost(40) ?: 40
    val maxHr = hrValues.maxOrNull()?.coerceAtLeast(100) ?: 100
    val hrRange = (maxHr - minHr).coerceAtLeast(1)

    Canvas(modifier = modifier) {
        val chartHeight = size.height - 22f
        val chartWidth = size.width
        val stepX = if (summaries.size > 1) chartWidth / (summaries.size - 1) else chartWidth / 2f

        fun hrToY(hr: Int): Float =
            chartHeight - ((hr - minHr).toFloat() / hrRange) * chartHeight * 0.9f - chartHeight * 0.05f

        // 横向银格线
        val gridSteps = 4
        for (i in 0..gridSteps) {
            val y = chartHeight * i / gridSteps
            drawLine(
                color = Rite.SilverLine.copy(alpha = 0.09f),
                start = Offset(0f, y),
                end = Offset(chartWidth, y),
                strokeWidth = 1f,
            )
        }

        fun drawSeries(values: List<Int?>, color: Color, width: Float) {
            val points = values.mapIndexedNotNull { index, hr ->
                if (hr != null && hr > 0) Offset(index * stepX, hrToY(hr)) else null
            }
            if (points.size < 2) return
            val path = Path().apply {
                moveTo(points.first().x, points.first().y)
                for (i in 1 until points.size) lineTo(points[i].x, points[i].y)
                }
            drawPath(path, color, style = Stroke(width = width, cap = StrokeCap.Round))
            points.forEach { point ->
                drawCircle(Rite.Void, radius = 3.2f, center = point)
                drawCircle(color, radius = 2.2f, center = point)
            }
        }

        drawSeries(summaries.map { it.hrMin }, RiteLow.copy(alpha = 0.85f), 1.2f)
        drawSeries(summaries.map { it.hrAvg }, RiteMid, 1.6f)
        drawSeries(summaries.map { it.hrMax }, RiteHigh, 2f)

        if (summaries.size <= 10) {
        summaries.forEachIndexed { index, summary ->
                val layout = textMeasurer.measure(
                    summary.date.format(dateFormatter),
                    style = TextStyle(color = labelColor, fontSize = with(density) { 8.5.dp.toSp() }),
            )
            val x = if (summaries.size > 1) index * stepX else chartWidth / 2f
            drawText(
                    layout,
                    topLeft = Offset(x - layout.size.width / 2, chartHeight + 5f),
                )
            }
        }
    }
}

/** 睡眠：一行一记，左深中浅右 REM，全是银的层次 */
@Composable
private fun SleepSlab(summaries: List<SleepSummary>) {
    if (summaries.isEmpty()) return

    RiteSlab {
        SlabTitle("最近睡眠", "SLEEP", HugeIcons.Alert01)
        Spacer(Modifier.height(12.dp))
        val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }
        val dateFormatter = remember { DateTimeFormatter.ofPattern("M/d") }
        val shown = summaries.take(7)

        shown.forEachIndexed { index, summary ->
            val zone = ZoneId.systemDefault()
            val startDate = Instant.ofEpochMilli(summary.timestamp).atZone(zone).toLocalDate()
                .format(dateFormatter)
            val startTime = Instant.ofEpochMilli(summary.timestamp).atZone(zone).toLocalTime()
                .format(timeFormatter)
            val endTime = Instant.ofEpochMilli(summary.wakeupTime).atZone(zone).toLocalTime()
                .format(timeFormatter)
            val hours = summary.totalDuration / 60
            val mins = summary.totalDuration % 60

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = if (summary.isNap) "小憩" else "睡眠",
                        color = Rite.Silver,
                        fontFamily = FontFamily.Serif,
                        fontSize = 12.sp,
                        letterSpacing = 1.4.sp,
                    )
                    Text(
                        text = "$startDate $startTime - $endTime",
                        color = Rite.SilverDim.copy(alpha = 0.4f),
                        fontFamily = FontFamily.Serif,
                        fontSize = 9.5.sp,
                        letterSpacing = 0.8.sp,
                    )
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "${hours}h ${mins}min",
                        color = Rite.Silver,
                        fontFamily = FontFamily.Serif,
                        fontSize = 11.5.sp,
                        letterSpacing = 0.8.sp,
                    )
                    if (!summary.isNap && summary.totalDuration > 0) {
                        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            Text(
                                text = "深${summary.deepSleep}m",
                                color = RiteHigh.copy(alpha = 0.85f),
                                fontFamily = FontFamily.Serif,
                                fontSize = 8.5.sp,
                            )
                            Text(
                                text = "浅${summary.lightSleep}m",
                                color = RiteMid.copy(alpha = 0.85f),
                                fontFamily = FontFamily.Serif,
                                fontSize = 8.5.sp,
                            )
                            Text(
                                text = "REM${summary.remSleep}m",
                                color = RiteLow.copy(alpha = 1f),
                                fontFamily = FontFamily.Serif,
                                fontSize = 8.5.sp,
                            )
                        }
                    }
                }
            }
            if (index < shown.size - 1) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.7.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Rite.SilverLine.copy(alpha = 0.18f),
                                    Color.Transparent,
                                )
                            )
                        )
                )
            }
        }
    }
}

/** 血氧 & 压力：两圈银环 */
@Composable
private fun Spo2StressSlab(spo2: Int?, stress: Int?) {
    RiteSlab {
        SlabTitle("血氧 · 压力", "OXYGEN / STRESS")
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            RingGauge(
                value = spo2,
                maxValue = 100,
                minValue = 90,
                label = "血氧",
                unit = "%",
                ring = RiteHigh,
            )
            RingGauge(
                value = stress,
                maxValue = 100,
                minValue = 0,
                label = "压力",
                unit = "",
                ring = RiteMid,
            )
        }
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun RingGauge(
    value: Int?,
    maxValue: Int,
    minValue: Int,
    label: String,
    unit: String,
    ring: Color,
) {
    val progress by animateFloatAsState(
        targetValue = if (value != null) {
            ((value - minValue).toFloat() / (maxValue - minValue).coerceAtLeast(1)).coerceIn(0f, 1f)
        } else 0f,
        animationSpec = tween(900, easing = FastOutSlowInEasing),
        label = "gauge-$label",
    )
    Box(
        modifier = Modifier.size(96.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(96.dp)) {
            val stroke = 1.6f
            val radius = (size.minDimension - stroke) / 2
            val center = Offset(size.width / 2, size.height / 2)

            drawCircle(
                color = Rite.Outline.copy(alpha = 0.85f),
                radius = radius,
                center = center,
                style = Stroke(width = stroke),
            )
            if (value != null) {
                drawArc(
                    color = ring,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2, radius * 2),
                    style = Stroke(width = stroke * 1.8f, cap = StrokeCap.Round),
                )
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
                Text(
                text = if (value != null) "$value$unit" else "--",
                color = if (value != null) Rite.Silver else Rite.SilverDim.copy(alpha = 0.4f),
                fontFamily = FontFamily.Serif,
                fontSize = 19.sp,
                letterSpacing = 0.6.sp,
                )
            Text(
                text = label,
                color = Rite.SilverDim.copy(alpha = 0.42f),
                fontFamily = FontFamily.Serif,
                fontSize = 8.5.sp,
                letterSpacing = 1.6.sp,
            )
        }
    }
}