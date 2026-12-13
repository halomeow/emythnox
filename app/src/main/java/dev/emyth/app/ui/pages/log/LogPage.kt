/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.pages.log

import dev.emyth.app.ui.components.rite.riteEdgeLine
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.Delete01
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import me.rerere.common.android.LogEntry
import me.rerere.common.android.Logging
import dev.emyth.app.ui.components.nav.BackButton
import dev.emyth.app.ui.components.ui.JsonTree
import dev.emyth.app.ui.theme.CustomColors
import dev.emyth.app.ui.theme.JetbrainsMono
import dev.emyth.app.utils.JsonInstantPretty
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBar
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import dev.emyth.app.R
import dev.emyth.app.ui.theme.Rite
import dev.emyth.app.ui.theme.RiteScrim

/**
 * 通讯簿：所有过境的请求与留言都落在这里，一行一笔账。
 * 直角石板 + 银线 + 等宽字，状态码用银蓝/暗红两色区分好坏。
 */
private val SlabShape = RoundedCornerShape(1.dp)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogPage() {
    var logs by remember { mutableStateOf(Logging.getRecentLogs()) }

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
                        text = "通讯簿",
                    )
                },
                navigationIcon = { BackButton() },
                actions = {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(SlabShape)
                            .riteEdgeLine(Rite.SilverLine.copy(alpha = 0.26f))
                            .clickable {
                            Logging.clear()
                            logs = Logging.getRecentLogs()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            HugeIcons.Delete01,
                            contentDescription = stringResource(R.string.delete),
                            modifier = Modifier.size(15.dp),
                            tint = Rite.SilverDim,
                        )
                        }
                    Spacer(Modifier.width(10.dp))
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
    ) { contentPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding),
        ) {
            LogBackdrop()
            UnifiedLogList(logs = logs, modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun LogBackdrop() {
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
        val transition = rememberInfiniteTransition(label = "log")
        val breath by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(7400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "log-breath",
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Rite.SilverBlueDeep.copy(alpha = 0.28f + breath * 0.10f),
                        Color.Transparent,
                    ),
                    center = androidx.compose.ui.geometry.Offset(size.width * 0.5f, -size.height * 0.03f),
                    radius = size.height * 0.45f,
                ),
                radius = size.height * 0.45f,
                center = androidx.compose.ui.geometry.Offset(size.width * 0.5f, -size.height * 0.03f),
            )
            val x = size.width * 0.5f
            drawLine(
                brush = Brush.verticalGradient(
                    listOf(
                        Color.Transparent,
                        Rite.SilverLine.copy(alpha = 0.09f + breath * 0.03f),
                        Color.Transparent,
                    )
                ),
                start = androidx.compose.ui.geometry.Offset(x, 0f),
                end = androidx.compose.ui.geometry.Offset(x, size.height * 0.55f),
                strokeWidth = 0.8f,
        )
    }
}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UnifiedLogList(logs: List<LogEntry>, modifier: Modifier = Modifier) {
    var selectedLog by remember { mutableStateOf<LogEntry.RequestLog?>(null) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val sortedLogs = remember(logs) { logs.sortedByDescending { it.timestamp } }

    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(7.dp),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 24.dp),
    ) {
        if (sortedLogs.isEmpty()) {
            item("empty") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 80.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(32.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Rite.SilverLine.copy(alpha = 0.35f))
                                )
                            )
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "还没有过境的记录",
                        color = Rite.SilverDim.copy(alpha = 0.55f),
                        fontFamily = FontFamily.Serif,
                        fontSize = 12.sp,
                        letterSpacing = 2.sp,
                    )
                }
            }
        }
        items(sortedLogs, key = { it.id }, contentType = { it.javaClass.simpleName }) { log ->
            when (log) {
                is LogEntry.RequestLog -> RequestLogSlab(
                    log = log,
                    onClick = {
                        selectedLog = log
                        scope.launch { sheetState.show() }
                    }
                )

                is LogEntry.TextLog -> TextLogSlab(log = log)
            }
        }
    }

    selectedLog?.let { log ->
        ModalBottomSheet(
            onDismissRequest = { selectedLog = null },
            sheetState = sheetState,
            containerColor = Rite.Float,
            contentColor = Rite.Silver,
            shape = SlabShape,
            dragHandle = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp, bottom = 2.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .width(56.dp)
                            .height(1.dp)
                            .background(Rite.SilverLine.copy(alpha = 0.45f))
                    )
                }
            },
            scrimColor = RiteScrim,
        ) {
            RequestLogDetail(log)
        }
    }
}

/** 一条请求：左缘竖银线 + 方法/时标 + URL + 状态/耗时 */
@Composable
private fun RequestLogSlab(log: LogEntry.RequestLog, onClick: () -> Unit) {
    val dateFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SlabShape)
            .background(Rite.Slate.copy(alpha = 0.72f))
            .riteEdgeLine(Rite.SilverLine.copy(alpha = 0.13f))
            .clickable(onClick = onClick)
            .padding(start = 0.dp, end = 13.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(38.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Rite.SilverLine.copy(alpha = 0.42f), Color.Transparent)
                    )
                )
        )
        Spacer(Modifier.width(12.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = log.method,
                    color = Rite.SilverBlue,
                    fontFamily = JetbrainsMono,
                    fontSize = 10.sp,
                    letterSpacing = 1.2.sp,
                )
                Text(
                    text = dateFormat.format(Date(log.timestamp)),
                    color = Rite.SilverDim.copy(alpha = 0.4f),
                    fontFamily = JetbrainsMono,
                    fontSize = 9.sp,
                )
            }

            Text(
                text = log.url,
                color = Rite.SilverDim,
                fontFamily = JetbrainsMono,
                fontSize = 10.5.sp,
                lineHeight = 16.sp,
                maxLines = 2,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                log.responseCode?.let { code ->
                    Text(
                        text = "$code",
                        color = if (code in 200..299) Rite.SilverBlue else Rite.Error,
                        fontFamily = JetbrainsMono,
                        fontSize = 9.sp,
                    )
                }
                log.durationMs?.let { duration ->
                    Text(
                        text = "${duration}ms",
                        color = Rite.SilverDim.copy(alpha = 0.38f),
                        fontFamily = JetbrainsMono,
                        fontSize = 9.sp,
                    )
                }
            }

            log.error?.let { error ->
                Text(
                    text = error,
                    color = Rite.Error.copy(alpha = 0.85f),
                    fontFamily = JetbrainsMono,
                    fontSize = 9.sp,
                    maxLines = 2,
                )
            }
        }
    }
}

@Composable
private fun RequestLogDetail(log: LogEntry.RequestLog) {
    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.getDefault()) }

    SelectionContainer {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 34.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(22.dp)
                            .background(Rite.SilverLine.copy(alpha = 0.5f))
                    )
                    Spacer(Modifier.width(10.dp))
                Text(
                        text = "这一笔",
                        color = Rite.Silver,
                        fontFamily = FontFamily.Serif,
                        fontSize = 15.sp,
                        letterSpacing = 3.sp,
                )
                }
            }

            item { DetailSection("Time", dateFormat.format(Date(log.timestamp))) }
            item { DetailSection("URL", log.url) }
            item { DetailSection("Method", log.method) }

            log.responseCode?.let { code ->
                item { DetailSection("Status Code", code.toString()) }
            }

            log.durationMs?.let { duration ->
                item { DetailSection("Duration", "${duration}ms") }
            }

            log.error?.let { error ->
                item { DetailSection("Error", error) }
            }

            if (log.requestHeaders.isNotEmpty()) {
                item { DetailRule("Request Headers") }
                log.requestHeaders.forEach { (key, value) ->
                    item { HeaderItem(key, value) }
                }
            }

            log.requestBody?.let { body ->
                item {
                    DetailRule("Request Body")
                    val jsonElement = remember(body) {
                        runCatching { JsonInstantPretty.parseToJsonElement(body) }.getOrNull()
                    }
                    if (jsonElement != null) {
                        JsonTree(
                            json = jsonElement,
                            modifier = Modifier.padding(top = 6.dp),
                            initialExpandLevel = 2
                        )
                    } else {
                        Text(
                            text = body,
                            color = Rite.SilverDim,
                            fontFamily = JetbrainsMono,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
            }

            if (log.responseHeaders.isNotEmpty()) {
                item { DetailRule("Response Headers") }
                log.responseHeaders.forEach { (key, value) ->
                    item { HeaderItem(key, value) }
                }
            }
        }
    }
}

@Composable
private fun DetailRule(title: String) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(14.dp)
                    .height(0.8.dp)
                    .background(Rite.SilverLine.copy(alpha = 0.45f))
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = title,
                color = Rite.SilverDim.copy(alpha = 0.8f),
                fontFamily = FontFamily.Serif,
                fontSize = 11.sp,
                letterSpacing = 2.sp,
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun DetailSection(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = label,
            color = Rite.SilverDim.copy(alpha = 0.45f),
            fontFamily = FontFamily.Serif,
            fontSize = 9.sp,
            letterSpacing = 1.6.sp,
        )
        Text(
            text = value,
            color = Rite.Silver,
            fontFamily = JetbrainsMono,
            fontSize = 10.5.sp,
            lineHeight = 16.sp,
        )
    }
}

@Composable
private fun HeaderItem(key: String, value: String) {
    Column(
        modifier = Modifier.padding(start = 22.dp, bottom = 2.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = key,
            color = Rite.SilverBlue.copy(alpha = 0.85f),
            fontFamily = JetbrainsMono,
            fontSize = 9.5.sp,
        )
        Text(
            text = value,
            color = Rite.SilverDim.copy(alpha = 0.7f),
            fontFamily = JetbrainsMono,
            fontSize = 9.5.sp,
            lineHeight = 14.sp,
        )
    }
}

/** 一条留言：tag + 时标 + 正文 */
@Composable
private fun TextLogSlab(log: LogEntry.TextLog) {
    val dateFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SlabShape)
            .background(Rite.Slate.copy(alpha = 0.62f))
            .riteEdgeLine(Rite.SilverLine.copy(alpha = 0.10f))
            .padding(start = 0.dp, end = 13.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(30.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Rite.SilverLine.copy(alpha = 0.28f), Color.Transparent)
                    )
                )
        )
        Spacer(Modifier.width(12.dp))
        SelectionContainer(modifier = Modifier.weight(1f)) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = log.tag,
                        color = Rite.SilverBlue.copy(alpha = 0.9f),
                        fontFamily = JetbrainsMono,
                        fontSize = 9.5.sp,
                        letterSpacing = 1.sp,
                    )
                    Text(
                        text = dateFormat.format(Date(log.timestamp)),
                        color = Rite.SilverDim.copy(alpha = 0.35f),
                        fontFamily = JetbrainsMono,
                        fontSize = 9.sp,
                    )
                }
                Text(
                    text = log.message,
                    color = Rite.SilverDim.copy(alpha = 0.75f),
                    fontFamily = JetbrainsMono,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                )
            }
        }
    }
}
