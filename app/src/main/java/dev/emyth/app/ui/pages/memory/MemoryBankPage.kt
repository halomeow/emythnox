/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.pages.memory

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.emyth.app.ui.components.rite.riteEdgeLine
import dev.emyth.app.ui.components.rite.RiteGlyph
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.Database02
import me.rerere.hugeicons.stroke.DatabaseSync
import me.rerere.hugeicons.stroke.Delete02
import me.rerere.hugeicons.stroke.Refresh01
import me.rerere.hugeicons.stroke.Search01
import dev.emyth.app.data.db.dao.TagStat
import dev.emyth.app.data.db.entity.MemoryBankEntity
import dev.emyth.app.data.service.MemoryBankService
import dev.emyth.app.data.service.MemoryTagger
import org.koin.androidx.compose.koinViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.TopAppBar
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.emyth.app.R
import dev.emyth.app.data.db.entity.MemoryEntryEntity
import dev.emyth.app.data.db.entity.MemoryTagEntity
import dev.emyth.app.ui.components.nav.BackButton
import dev.emyth.app.ui.theme.Rite
import dev.emyth.app.ui.theme.RiteCtl
import me.rerere.hugeicons.stroke.Cancel01
import me.rerere.hugeicons.stroke.PencilEdit01
import me.rerere.hugeicons.stroke.Sparkles
import dev.emyth.app.ui.theme.CustomColors
import dev.emyth.app.ui.components.rite.GhostKeyContent

private val MemoryShape = RoundedCornerShape(1.dp)

/**
 * 记忆柜（星海档案）。
 *
 * 这一页现在读的就是 AI 真正用的那张表，所以「它记得什么」和「你看到什么」是同一份。
 * 版式上：顶部一条银线垂下来写着「星海档案」，统计只留三个数字（全部 / 今日 / 手记），
 * 下面是可搜索的条目列表；每条左边挂一个银蓝小水晶，右边是四轴标签与它记下的时间。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemoryBankPage(
    onBack: () -> Unit,
) {
    val vm: MemoryBankVM = koinViewModel()
    val entries by vm.entries.collectAsStateWithLifecycle()
    val tags by vm.tags.collectAsStateWithLifecycle()
    val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
    val selectedAssistantId by vm.selectedAssistantId.collectAsStateWithLifecycle()
    val assistantIds by vm.assistantIds.collectAsStateWithLifecycle()
    val assistantLabels by vm.assistantLabels.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    val total by vm.total.collectAsStateWithLifecycle()
    val todayCount by vm.todayCount.collectAsStateWithLifecycle()
    val view by vm.view.collectAsStateWithLifecycle()
    val diaries by vm.diaries.collectAsStateWithLifecycle()
    val tagStats by vm.tagStats.collectAsStateWithLifecycle()
    val tagFilter by vm.tagFilter.collectAsStateWithLifecycle()

    var showDelete by remember { mutableStateOf<MemoryEntryEntity?>(null) }
    var editing by remember { mutableStateOf<MemoryEntryEntity?>(null) }
    var editText by remember { mutableStateOf("") }
    var writing by remember { mutableStateOf(false) }
    var writeText by remember { mutableStateOf("") }
    var tagging by remember { mutableStateOf<MemoryEntryEntity?>(null) }
    var tagAxis by remember { mutableStateOf(MemoryTagger.AXIS_TOPIC) }
    var tagDraft by remember { mutableStateOf("") }
    var renamingTag by remember { mutableStateOf<TagStat?>(null) }
    var renameDraft by remember { mutableStateOf("") }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        color = Rite.Silver,
                        fontFamily = FontFamily.Serif,
                        letterSpacing = 3.sp,
                        fontSize = 18.sp,
                        text = "星海档案",
                    )
                },
                navigationIcon = { BackButton() },
                actions = {
                    if (loading) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .size(16.dp),
                            strokeWidth = 1.5.dp,
                            color = Rite.SilverBlue,
                        )
                    }
                },
                colors = CustomColors.topBarColors,
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            MemoryBackdrop()

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item("header") {
                    ArchiveHeader(
                        total = total,
                        today = todayCount,
                        onWrite = {
                            writeText = ""
                            writing = true
                        },
                    )
            }

                item("search") {
                    ArchiveSearchBar(
                        value = searchQuery,
                        onValueChange = { vm.setSearchQuery(it) },
                    )
                }

            if (assistantIds.isNotEmpty()) {
                    item("assistant") {
                        AssistantRail(
                            selected = selectedAssistantId,
                            ids = assistantIds,
                            labels = assistantLabels,
                            onSelect = { vm.setSelectedAssistantId(it) },
                    )
                }
            }

                item("mode") {
                    MemoryModeSwitch(
                        view = view,
                        onSwitch = { vm.setView(it) },
                    )
                }

                tagFilter?.let { filter ->
                    item("tagFilter") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "筛：${axisLabel(filter.axis)} · ${filter.tag}",
                                color = Rite.SilverBlue.copy(alpha = 0.85f),
                                fontFamily = FontFamily.Serif,
                                fontSize = 10.sp,
                                letterSpacing = 1.sp,
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "取消",
                                color = Rite.SilverDim.copy(alpha = 0.6f),
                                fontFamily = FontFamily.Serif,
                                fontSize = 10.sp,
                                letterSpacing = 1.sp,
                                modifier = Modifier.clickable { vm.clearTagFilter() },
                            )
                        }
                    }
                }

                if (view == MemoryBankVM.View.TAGS) {
                    if (tagStats.isEmpty() && !loading) {
                        item("emptyTags") {
                            Text(
                                text = "还没有标签。记忆入库时会给它打上主题、情绪、人物。",
                                color = Rite.SilverDim.copy(alpha = 0.55f),
                                fontSize = 11.5.sp,
                                fontFamily = FontFamily.Serif,
                            )
                        }
                    }
                    items(tagStats, key = { "tag_${it.axis}_${it.tag}" }) { stat ->
                        TagStatRow(
                            stat = stat,
                            onFilter = { vm.filterByTag(stat.axis, stat.tag) },
                            onRename = {
                                renameDraft = stat.tag
                                renamingTag = stat
                            },
                            onDelete = { vm.deleteTagValue(stat.axis, stat.tag) },
                        )
                    }
                } else if (view == MemoryBankVM.View.DIARY) {
                    if (diaries.isEmpty() && !loading) {
                        item("emptyDiary") {
                            Text(
                                text = "还没有日记。只写过完的日子，当天没往记忆里留下东西就不写。",
                                color = Rite.SilverDim.copy(alpha = 0.55f),
                                fontSize = 11.5.sp,
                                fontFamily = FontFamily.Serif,
                            )
                        }
                    }
                    items(diaries, key = { "diary_${it.id}" }) { diary ->
                        DiaryCard(
                            entry = diary,
                            onEdit = {
                                editText = diary.detail
                                editing = diary
                            },
                            onForget = { showDelete = diary },
                        )
                    }
                } else {
                    if (entries.isEmpty() && !loading) {
                        item("empty") {
                            EmptyArchive(searchQuery.isNotBlank())
                        }
                    }

                    items(entries, key = { it.id }) { entry ->
                        MemoryArchiveCard(
                            entry = entry,
                            tags = tags[entry.id].orEmpty(),
                            onEdit = {
                                editText = entry.detail
                                editing = entry
                            },
                            onForget = { showDelete = entry },
                            onAddTag = {
                                tagAxis = MemoryTagger.AXIS_TOPIC
                                tagDraft = ""
                                tagging = entry
                            },
                            onRemoveTag = { tag -> vm.removeTag(tag.id) },
                        )
                    }
                }
            }
        }
    }

    showDelete?.let { entry ->
        AlertDialog(
            onDismissRequest = { showDelete = null },
            containerColor = Rite.Float,
            shape = MemoryShape,
            title = {
                Text(
                    color = Rite.Silver,
                    fontFamily = FontFamily.Serif,
                    letterSpacing = 3.sp,
                    fontSize = 18.sp,
                    text = "从记忆里抹去",
                )
            },
            text = {
                Text(
                    text = "这一条不会再被想起。它不会被立刻销毁，只是从此沉入水底。",
                    fontFamily = FontFamily.Serif,
                    color = Rite.SilverDim,
                    fontSize = 13.sp,
                )
            },
            confirmButton = {
                GhostKeyContent(onClick = {
                    vm.forget(entry.id)
                    showDelete = null
                }) {
                    Text("抹去", color = Rite.Error, fontFamily = FontFamily.Serif)
                }
            },
            dismissButton = {
                GhostKeyContent(onClick = { showDelete = null }) {
                    Text("留着", color = Rite.SilverDim, fontFamily = FontFamily.Serif)
                }
            },
                )
            }

    editing?.let { entry ->
        AlertDialog(
            onDismissRequest = { editing = null },
            containerColor = Rite.Float,
            shape = MemoryShape,
            title = {
                Text(
                    color = Rite.Silver,
                    fontFamily = FontFamily.Serif,
                    letterSpacing = 3.sp,
                    fontSize = 18.sp,
                    text = "改写这段记忆",
                )
            },
            text = {
                OutlinedTextField(
                    value = editText,
                    onValueChange = { editText = it },
                    modifier = Modifier.fillMaxWidth(),
                    textStyle = MaterialTheme.typography.bodySmall.copy(
                        color = Rite.Silver,
                        fontFamily = FontFamily.Serif,
                    ),
                    colors = RiteCtl.outlined(),
                )
            },
            confirmButton = {
                GhostKeyContent(onClick = {
                    if (editText.isNotBlank()) vm.rewrite(entry.id, editText.trim())
                    editing = null
                }) {
                    Text("写入", color = Rite.Silver, fontFamily = FontFamily.Serif)
                }
            },
            dismissButton = {
                GhostKeyContent(onClick = { editing = null }) {
                    Text("取消", color = Rite.SilverDim, fontFamily = FontFamily.Serif)
                }
            },
        )
    }

    if (writing) {
        AlertDialog(
            onDismissRequest = { writing = false },
            containerColor = Rite.Float,
            shape = MemoryShape,
            title = {
                Text(
                    color = Rite.Silver,
                    fontFamily = FontFamily.Serif,
                    letterSpacing = 3.sp,
                    fontSize = 18.sp,
                    text = "亲手记下一件事",
                )
            },
            text = {
                Column {
                    Text(
                        text = "它会被当作你的话记住，下次相关的话题会想起。",
                        fontFamily = FontFamily.Serif,
                        color = Rite.SilverDim,
                        fontSize = 12.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = writeText,
                        onValueChange = { writeText = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = {
                            Text(
                                "例如：她讨厌被人叫全名。",
                                fontFamily = FontFamily.Serif,
                                color = Rite.SilverDim.copy(alpha = 0.5f),
                            )
                        },
                        textStyle = MaterialTheme.typography.bodySmall.copy(
                            color = Rite.Silver,
                            fontFamily = FontFamily.Serif,
                        ),
                        colors = RiteCtl.outlined(),
                    )
                }
            },
            confirmButton = {
                GhostKeyContent(onClick = {
                    if (writeText.isNotBlank()) vm.remember(writeText.trim())
                    writing = false
                }) {
                    Text("记下", color = Rite.Silver, fontFamily = FontFamily.Serif)
                }
            },
            dismissButton = {
                GhostKeyContent(onClick = { writing = false }) {
                    Text("取消", color = Rite.SilverDim, fontFamily = FontFamily.Serif)
                }
            },
        )
    }

    // 给一条记忆加标签：轴选一个，值自己填
    tagging?.let { entry ->
        AlertDialog(
            onDismissRequest = { tagging = null },
            containerColor = Rite.Float,
            shape = MemoryShape,
            title = {
                Text(
                    color = Rite.Silver,
                    fontFamily = FontFamily.Serif,
                    letterSpacing = 3.sp,
                    fontSize = 18.sp,
                    text = "加一个标签",
                )
            },
            text = {
                Column {
                    Text(
                        text = "标签是以后想起这条记忆的钩子。手加的标签不会被重新打标冲掉。",
                        fontFamily = FontFamily.Serif,
                        color = Rite.SilverDim,
                        fontSize = 12.sp,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        listOf(
                            MemoryTagger.AXIS_TOPIC,
                            MemoryTagger.AXIS_EMOTION,
                            MemoryTagger.AXIS_PERSON,
                        ).forEach { axis ->
                            AssistantChip(
                                label = axisLabel(axis),
                                active = tagAxis == axis,
                                onClick = { tagAxis = axis },
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = tagDraft,
                        onValueChange = { tagDraft = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = {
                            Text(
                                "例如：工作、妈妈、失眠",
                                fontFamily = FontFamily.Serif,
                                color = Rite.SilverDim.copy(alpha = 0.5f),
                            )
                        },
                        textStyle = MaterialTheme.typography.bodySmall.copy(
                            color = Rite.Silver,
                            fontFamily = FontFamily.Serif,
                        ),
                        colors = RiteCtl.outlined(),
                    )
                }
            },
            confirmButton = {
                GhostKeyContent(onClick = {
                    val value = tagDraft.trim()
                    if (value.isNotEmpty()) vm.addTag(entry.id, tagAxis, value)
                    tagging = null
                }) {
                    Text("加上", color = Rite.Silver, fontFamily = FontFamily.Serif)
                }
            },
            dismissButton = {
                GhostKeyContent(onClick = { tagging = null }) {
                    Text("取消", color = Rite.SilverDim, fontFamily = FontFamily.Serif)
                }
            },
        )
    }

    // 标签体系里改名：所有挂着它的记忆一起改
    renamingTag?.let { stat ->
        AlertDialog(
            onDismissRequest = { renamingTag = null },
            containerColor = Rite.Float,
            shape = MemoryShape,
            title = {
                Text(
                    color = Rite.Silver,
                    fontFamily = FontFamily.Serif,
                    letterSpacing = 3.sp,
                    fontSize = 18.sp,
                    text = "改这个标签",
                )
            },
            text = {
                Column {
                    Text(
                        text = "挂在「${stat.tag}」上的 ${stat.entryCount} 条记忆会一起改名。",
                        fontFamily = FontFamily.Serif,
                        color = Rite.SilverDim,
                        fontSize = 12.sp,
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = renameDraft,
                        onValueChange = { renameDraft = it },
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = MaterialTheme.typography.bodySmall.copy(
                            color = Rite.Silver,
                            fontFamily = FontFamily.Serif,
                        ),
                        colors = RiteCtl.outlined(),
                    )
                }
            },
            confirmButton = {
                GhostKeyContent(onClick = {
                    val value = renameDraft.trim()
                    if (value.isNotEmpty()) vm.renameTagValue(stat.axis, stat.tag, value)
                    renamingTag = null
                }) {
                    Text("改名", color = Rite.Silver, fontFamily = FontFamily.Serif)
                }
            },
            dismissButton = {
                GhostKeyContent(onClick = { renamingTag = null }) {
                    Text("取消", color = Rite.SilverDim, fontFamily = FontFamily.Serif)
                }
            },
        )
    }
}

/** 星海底：一道极暗的银蓝径向光 + 一层细密的点，像远处的星 */
@Composable
private fun MemoryBackdrop() {
    val transition = rememberInfiniteTransition(label = "archive-stars")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(24000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "archive-drift",
    )
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Rite.SilverBlueDeep.copy(alpha = 0.55f),
                    Color.Transparent,
                ),
                center = Offset(size.width * 0.2f, size.height * 0.08f),
                radius = size.maxDimension * 0.6f,
            )
        )
        // 稀疏的星点：位置由索引决定，缓慢整体上下浮动
        val step = 46.dp.toPx()
        var y = step * 0.5f + drift * 8.dp.toPx()
        var row = 0
        while (y < size.height) {
            var x = ((row % 2) * step * 0.5f)
            while (x < size.width) {
                drawCircle(
                    color = Rite.SilverLine.copy(alpha = 0.05f),
                    radius = 0.7.dp.toPx(),
                    center = Offset(x, y),
                )
                x += step
            }
            y += step
            row++
        }
    }
}

/** 顶部：银线 + 三个数字 */
@Composable
private fun ArchiveHeader(total: Int, today: Int, onWrite: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(34.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Rite.SilverLine.copy(alpha = 0.45f))
                    )
                )
        )
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 2.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ArchiveStat(total.toString(), "记得的事")
            ArchiveDivider()
            ArchiveStat(today.toString(), "今天记下")
            ArchiveDivider()
            Box(
                modifier = Modifier
                    .clip(MemoryShape)
                    .clickable(onClick = onWrite)
                    .padding(horizontal = 14.dp, vertical = 7.dp),
            ) {
                        Text(
                    text = "手记",
                    color = Rite.SilverDim.copy(alpha = 0.85f),
                    fontFamily = FontFamily.Serif,
                    fontSize = 10.sp,
                    letterSpacing = 2.sp,
                        )
                    }
        }
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.8.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Rite.SilverLine.copy(alpha = 0.20f),
                            Color.Transparent,
                        )
                    )
                )
                        )
                    }
                }

@Composable
private fun ArchiveStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
            text = value,
            color = Rite.Silver,
            fontFamily = FontFamily.Serif,
            fontSize = 19.sp,
            letterSpacing = 1.sp,
                        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            color = Rite.SilverDim.copy(alpha = 0.6f),
            fontFamily = FontFamily.Serif,
            fontSize = 9.sp,
            letterSpacing = 1.8.sp,
                        )
                    }
                }

@Composable
private fun ArchiveDivider() {
    Box(
        modifier = Modifier
            .width(0.8.dp)
            .height(22.dp)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.Transparent,
                        Rite.SilverLine.copy(alpha = 0.22f),
                        Color.Transparent,
                    )
                )
            )
    )
}

/** 搜索：一条银线压底，无边框 */
@Composable
private fun ArchiveSearchBar(value: String, onValueChange: (String) -> Unit) {
    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                .padding(horizontal = 2.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RiteGlyph(
                imageVector = HugeIcons.Search01,
                contentDescription = null,
                tint = Rite.SilverDim.copy(alpha = 0.65f),
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(10.dp))
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = Rite.Silver,
                    fontFamily = FontFamily.Serif,
                    fontSize = 13.sp,
                    letterSpacing = 0.6.sp,
                ),
                cursorBrush = SolidColor(Rite.SilverBlue),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    Box {
                        if (value.isEmpty()) {
                            Text(
                                text = "翻找某一段记忆…",
                                color = Rite.SilverDim.copy(alpha = 0.42f),
                                fontFamily = FontFamily.Serif,
                                fontSize = 12.5.sp,
                                letterSpacing = 1.sp,
                            )
                        }
                        inner()
                    }
                },
            )
            if (value.isNotEmpty()) {
                RiteGlyph(
                    imageVector = HugeIcons.Cancel01,
                    contentDescription = "清空",
                    tint = Rite.SilverDim.copy(alpha = 0.5f),
                    modifier = Modifier
                        .size(14.dp)
                        .clickable { onValueChange("") },
                        )
                    }
                }
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .height(0.8.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Rite.SilverLine.copy(alpha = 0.45f),
                            Rite.SilverLine.copy(alpha = 0.08f),
                            Color.Transparent,
                        )
                    )
                )
                    )
                }
}

/** 助手筛选：一排极简的银字，选中的那条下面压一道线 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AssistantRail(
    selected: String?,
    ids: List<String>,
    labels: Map<String, String>,
    onSelect: (String?) -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        AssistantChip(
            label = "全部",
            active = selected == null,
            onClick = { onSelect(null) },
        )
        ids.forEach { id ->
            val label = if (id == MemoryBankService.GLOBAL_FILTER) "全局"
                else labels[id] ?: id.take(8)
            AssistantChip(
                label = label,
                active = selected == id,
                onClick = { onSelect(id) },
            )
        }
    }
}

@Composable
private fun AssistantChip(label: String, active: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
                        Text(
            text = label,
            color = if (active) Rite.Silver else Rite.SilverDim.copy(alpha = 0.55f),
            fontFamily = FontFamily.Serif,
            fontSize = 11.sp,
            letterSpacing = 1.4.sp,
        )
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .width(if (active) 18.dp else 0.dp)
                .height(1.dp)
                .background(Rite.SilverLine.copy(alpha = 0.85f))
        )
    }
}

/**
 * 一条记忆。
 *
 * 左侧是一颗银蓝小水晶（随呼吸明暗），右侧从上到下：摘要（没有摘要就用正文开头）、
 * 四轴标签、时间。长按可以改写或抹去——不挂常驻按钮，列表更干净。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MemoryArchiveCard(
    entry: MemoryEntryEntity,
    tags: List<MemoryTagEntity>,
    onEdit: () -> Unit,
    onForget: () -> Unit,
    onAddTag: (() -> Unit)? = null,
    onRemoveTag: ((MemoryTagEntity) -> Unit)? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    val headline = entry.summary.ifBlank { entry.detail.take(40) }

    Column(
                            modifier = Modifier
                                .fillMaxWidth()
            .clip(MemoryShape)
            .drawBehind {
                // 左缘一道银线，越往下越淡
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            Rite.SilverBlue.copy(alpha = 0.55f),
                            Rite.SilverBlue.copy(alpha = 0.08f),
                        )
                    ),
                    topLeft = Offset(0f, 0f),
                    size = androidx.compose.ui.geometry.Size(1.dp.toPx(), size.height),
                )
            }
            .padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            CrystalMark(active = !expanded)
            Spacer(Modifier.width(10.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable { expanded = !expanded },
            ) {
                Text(
                    text = headline,
                    color = Rite.Silver.copy(alpha = 0.94f),
                    fontFamily = FontFamily.Serif,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    letterSpacing = 0.4.sp,
                    maxLines = if (expanded) Int.MAX_VALUE else 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (expanded && entry.summary.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = entry.detail,
                        color = Rite.SilverDim.copy(alpha = 0.85f),
                        fontFamily = FontFamily.Serif,
                        fontSize = 12.sp,
                        lineHeight = 19.sp,
                    )
                }
            }
        }

        // 展开后：标签可以就地摘掉，也可以加一个新的
        AnimatedVisibility(
            visible = expanded && (onAddTag != null || onRemoveTag != null),
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            FlowRow(
                modifier = Modifier.padding(start = 22.dp, top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                tags.filter { it.axis != "keyword" }.forEach { tag ->
                    Text(
                        text = "${tag.tag} ×",
                        color = Rite.SilverBlue.copy(alpha = 0.8f),
                        fontFamily = FontFamily.Serif,
                        fontSize = 9.5.sp,
                        letterSpacing = 0.8.sp,
                        modifier = Modifier
                            .clickable(enabled = onRemoveTag != null) { onRemoveTag?.invoke(tag) }
                            .padding(vertical = 3.dp),
                    )
                }
                if (onAddTag != null) {
                    Text(
                        text = "＋ 加标签",
                        color = Rite.SilverDim.copy(alpha = 0.55f),
                        fontFamily = FontFamily.Serif,
                        fontSize = 9.5.sp,
                        letterSpacing = 0.8.sp,
                        modifier = Modifier
                            .clickable(onClick = onAddTag)
                            .padding(vertical = 3.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.padding(start = 22.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (entry.createdAt > 0L) {
                val stamp = remember(entry.createdAt) {
                    SimpleDateFormat("MM/dd HH:mm", Locale.getDefault()).format(Date(entry.createdAt))
                }
                Text(
                    text = stamp,
                    color = Rite.SilverDim.copy(alpha = 0.5f),
                    fontFamily = FontFamily.Serif,
                    fontSize = 9.sp,
                    letterSpacing = 1.sp,
                )
            } else {
                Text(
                    text = "手记",
                    color = Rite.SilverDim.copy(alpha = 0.5f),
                    fontFamily = FontFamily.Serif,
                    fontSize = 9.sp,
                    letterSpacing = 1.sp,
                )
            }
            val axisTags = tags.filter { it.axis != "keyword" }.take(3)
            axisTags.forEach { tag ->
                Text(
                    text = tag.tag,
                    color = Rite.SilverBlue.copy(alpha = 0.8f),
                    fontFamily = FontFamily.Serif,
                    fontSize = 9.sp,
                    letterSpacing = 0.8.sp,
                )
            }
            Spacer(Modifier.weight(1f))
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    RiteGlyph(
                        imageVector = HugeIcons.PencilEdit01,
                        contentDescription = "改写",
                        tint = Rite.SilverDim.copy(alpha = 0.7f),
                        modifier = Modifier
                            .size(15.dp)
                            .clickable(onClick = onEdit),
                    )
                    RiteGlyph(
                        imageVector = HugeIcons.Delete02,
                        contentDescription = "抹去",
                        tint = Rite.Error.copy(alpha = 0.8f),
                        modifier = Modifier
                            .size(15.dp)
                            .clickable(onClick = onForget),
                        )
                    }
                }
            }
        }
    }

/** 银蓝小水晶：一颗菱形，缓慢呼吸 */
@Composable
private fun CrystalMark(active: Boolean) {
    val transition = rememberInfiniteTransition(label = "crystal")
    val pulse by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "crystal-pulse",
    )
    val scale by animateFloatAsState(
        targetValue = if (active) 1f else 0.82f,
        animationSpec = tween(300),
        label = "crystal-scale",
    )
    Canvas(
        modifier = Modifier
            .size(16.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                }
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension / 2f
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(cx, cy - r)
            lineTo(cx + r * 0.62f, cy)
            lineTo(cx, cy + r)
            lineTo(cx - r * 0.62f, cy)
            close()
                }
        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                listOf(
                    Rite.SilverLine.copy(alpha = 0.85f * pulse),
                    Rite.SilverBlue.copy(alpha = 0.55f * pulse),
                )
            ),
        )
        drawPath(
            path = path,
            color = Rite.Silver.copy(alpha = 0.5f * pulse),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 0.6.dp.toPx()),
        )
    }
}

/** 空态：一片沉默的银字，带一枚小素材 */
@Composable
private fun EmptyArchive(searched: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painter = painterResource(R.drawable.home_deco_moon),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(72.dp)
                .graphicsLayer { alpha = 0.4f },
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = if (searched) "档案里没有这一段" else "它还没有记住任何事",
            color = Rite.SilverDim.copy(alpha = 0.7f),
            fontFamily = FontFamily.Serif,
            fontSize = 12.sp,
            letterSpacing = 2.sp,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (searched) "换一个词试试" else "聊过的话会自己沉到这一层",
            color = Rite.SilverDim.copy(alpha = 0.4f),
            fontFamily = FontFamily.Serif,
            fontSize = 10.sp,
            letterSpacing = 1.4.sp,
            )
        }
    }

/** 顶部的「记忆 / 日记 / 标签」开关：沿用助手筛选那一档字，选中的那条带银线 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MemoryModeSwitch(view: MemoryBankVM.View, onSwitch: (MemoryBankVM.View) -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        AssistantChip(label = "记忆", active = view == MemoryBankVM.View.MEMORY, onClick = { onSwitch(MemoryBankVM.View.MEMORY) })
        AssistantChip(label = "日记", active = view == MemoryBankVM.View.DIARY, onClick = { onSwitch(MemoryBankVM.View.DIARY) })
        AssistantChip(label = "标签", active = view == MemoryBankVM.View.TAGS, onClick = { onSwitch(MemoryBankVM.View.TAGS) })
    }
}

/** 轴的显示名 */
private fun axisLabel(axis: String): String = when (axis) {
    MemoryTagger.AXIS_TOPIC -> "主题"
    MemoryTagger.AXIS_EMOTION -> "情绪"
    MemoryTagger.AXIS_PERSON -> "人物"
    MemoryTagger.AXIS_KEYWORD -> "关键词"
    else -> axis
}

/** 标签体系的一行：轴 · 标签 · 条数；点一下筛出它们，点右边两个小图标改名/删掉 */
@Composable
private fun TagStatRow(
    stat: TagStat,
    onFilter: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = axisLabel(stat.axis),
                color = Rite.SilverDim.copy(alpha = 0.45f),
                fontFamily = FontFamily.Serif,
                fontSize = 9.sp,
                letterSpacing = 2.sp,
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = stat.tag,
                color = Rite.Silver.copy(alpha = 0.92f),
                fontFamily = FontFamily.Serif,
                fontSize = 12.5.sp,
                letterSpacing = 0.6.sp,
                modifier = Modifier.clickable { expanded = !expanded },
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stat.entryCount.toString(),
                color = Rite.SilverBlue.copy(alpha = 0.75f),
                fontFamily = FontFamily.Serif,
                fontSize = 9.5.sp,
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "筛",
                color = Rite.SilverDim.copy(alpha = 0.55f),
                fontFamily = FontFamily.Serif,
                fontSize = 9.5.sp,
                letterSpacing = 1.sp,
                modifier = Modifier.clickable(onClick = onFilter),
            )
            Spacer(Modifier.weight(1f))
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    RiteGlyph(
                        imageVector = HugeIcons.PencilEdit01,
                        contentDescription = "改标签",
                        tint = Rite.SilverDim.copy(alpha = 0.7f),
                        modifier = Modifier
                            .size(15.dp)
                            .clickable(onClick = onRename),
                    )
                    RiteGlyph(
                        imageVector = HugeIcons.Delete02,
                        contentDescription = "删标签",
                        tint = Rite.Error.copy(alpha = 0.8f),
                        modifier = Modifier
                            .size(15.dp)
                            .clickable(onClick = onDelete),
                    )
                }
            }
        }
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 7.dp)
                .height(0.6.dp)
                .background(Rite.SilverLine.copy(alpha = 0.14f))
        )
    }
}

/**
 * 一篇日记。
 *
 * 和记忆卡同一套骨架：左边一颗小水晶，左缘一道银线；点一下展开，
 * 展开后才在右下角出「改写 / 抹去」两枚小图标——不挂常驻按钮。
 */
@Composable
private fun DiaryCard(
    entry: MemoryEntryEntity,
    onEdit: () -> Unit,
    onForget: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val dateLabel = entry.summary.ifBlank { "日记" }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MemoryShape)
            .drawBehind {
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            Rite.SilverBlue.copy(alpha = 0.55f),
                            Rite.SilverBlue.copy(alpha = 0.08f),
                        )
                    ),
                    topLeft = Offset(0f, 0f),
                    size = androidx.compose.ui.geometry.Size(1.dp.toPx(), size.height),
                )
            }
            .padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            CrystalMark(active = !expanded)
            Spacer(Modifier.width(10.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable { expanded = !expanded },
            ) {
                Text(
                    text = dateLabel,
                    color = Rite.Silver.copy(alpha = 0.94f),
                    fontFamily = FontFamily.Serif,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    letterSpacing = 0.4.sp,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = entry.detail,
                    color = Rite.SilverDim.copy(alpha = 0.85f),
                    fontFamily = FontFamily.Serif,
                    fontSize = 12.sp,
                    lineHeight = 19.sp,
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.padding(start = 22.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "日记",
                color = Rite.SilverBlue.copy(alpha = 0.8f),
                fontFamily = FontFamily.Serif,
                fontSize = 9.sp,
                letterSpacing = 0.8.sp,
            )
            Spacer(Modifier.weight(1f))
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    RiteGlyph(
                        imageVector = HugeIcons.PencilEdit01,
                        contentDescription = "改写日记",
                        tint = Rite.SilverDim.copy(alpha = 0.7f),
                        modifier = Modifier
                            .size(15.dp)
                            .clickable(onClick = onEdit),
                    )
                    RiteGlyph(
                        imageVector = HugeIcons.Delete02,
                        contentDescription = "抹去日记",
                        tint = Rite.Error.copy(alpha = 0.8f),
                        modifier = Modifier
                            .size(15.dp)
                            .clickable(onClick = onForget),
                    )
                }
            }
        }
    }
}

