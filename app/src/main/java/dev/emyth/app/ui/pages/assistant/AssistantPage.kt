/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.pages.assistant

import dev.emyth.app.ui.components.rite.riteEdgeLine
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.Copy01
import me.rerere.hugeicons.stroke.Add01
import me.rerere.hugeicons.stroke.Search01
import me.rerere.hugeicons.stroke.Delete01
import me.rerere.hugeicons.stroke.Cancel01
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.rerere.hugeicons.stroke.MoreVertical
import dev.emyth.app.R
import dev.emyth.app.Screen
import dev.emyth.app.data.datastore.DEFAULT_ASSISTANTS_IDS
import dev.emyth.app.data.datastore.Settings
import dev.emyth.app.data.model.Assistant
import dev.emyth.app.data.model.AssistantMemory
import dev.emyth.app.ui.components.nav.BackButton
import dev.emyth.app.ui.components.ui.FormItem
import dev.emyth.app.ui.components.ui.Tag
import dev.emyth.app.ui.components.ui.TagType
import dev.emyth.app.ui.components.ui.UIAvatar
import dev.emyth.app.ui.context.LocalNavController
import dev.emyth.app.ui.hooks.EditState
import dev.emyth.app.ui.hooks.EditStateContent
import dev.emyth.app.ui.hooks.heroAnimation
import dev.emyth.app.ui.hooks.useEditState
import dev.emyth.app.ui.modifier.onClick
import dev.emyth.app.ui.pages.assistant.detail.AssistantImporter
import dev.emyth.app.ui.theme.CustomColors
import org.koin.androidx.compose.koinViewModel
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import kotlin.uuid.Uuid
import androidx.compose.foundation.lazy.items as lazyItems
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBar
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import dev.emyth.app.ui.theme.Rite

private val SlabShape = RoundedCornerShape(1.dp)

/**
 * 伴生：住在 App 里的那些本体。
 *
 * 每一张是一块直角石板，左缘一道竖银线；头像上方悬一颗极慢呼吸的银点，
 * 名字用衬线宽字距。整页没有 Card、没有 FilterChip、没有实心主色块。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssistantPage(vm: AssistantVM = koinViewModel()) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val createState = useEditState<Assistant> {
        vm.addAssistant(it)
    }
    val navController = LocalNavController.current

    var searchQuery by remember { mutableStateOf("") }
    var selectedTagIds by remember { mutableStateOf(emptySet<Uuid>()) }
    var actionSheetAssistant by remember { mutableStateOf<Assistant?>(null) }

    val filteredAssistants = remember(settings.assistants, selectedTagIds, searchQuery) {
        settings.assistants.filter { assistant ->
            val matchesSearch = searchQuery.isBlank() ||
                assistant.name.contains(searchQuery, ignoreCase = true)
            val matchesTags = selectedTagIds.isEmpty() ||
                assistant.tags.any { tagId -> tagId in selectedTagIds }
            matchesSearch && matchesTags
        }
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
                        text = "伴生",
                    )
                },
                navigationIcon = { BackButton() },
                actions = {
                    IconButton(shape = RoundedCornerShape(1.dp), onClick = { createState.open(Assistant()) }) {
                        Icon(
                            imageVector = HugeIcons.Add01,
                            contentDescription = stringResource(R.string.assistant_page_add),
                            tint = Rite.SilverDim,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            CompanionBackdrop()

            Column(modifier = Modifier.fillMaxSize()) {
                CompanionHeader()

            val lazyListState = rememberLazyListState()
            val isFiltering = selectedTagIds.isNotEmpty() || searchQuery.isNotBlank()
            val reorderableState = rememberReorderableLazyListState(lazyListState) { from, to ->
                if (!isFiltering) {
                    val newAssistants = settings.assistants.toMutableList().apply {
                        add(to.index, removeAt(from.index))
                    }
                    vm.updateSettings(settings.copy(assistants = newAssistants))
                }
            }
            val haptic = LocalHapticFeedback.current

                CompanionSearch(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                    modifier = Modifier.padding(horizontal = 18.dp),
            )

                if (settings.assistantTags.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    CompanionTags(
                settings = settings,
                vm = vm,
                selectedTagIds = selectedTagIds,
                        onUpdateSelectedTagIds = { selectedTagIds = it },
                    )
                }

                Spacer(Modifier.height(10.dp))

                if (filteredAssistants.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = 60.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (isFiltering) "这里没有那个名字" else "还没有伴生。点右上角，请一个进来。",
                            color = Rite.SilverDim.copy(alpha = 0.42f),
                            fontFamily = FontFamily.Serif,
                            fontSize = 12.sp,
                            letterSpacing = 1.2.sp,
            )
                    }
                } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding(),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                state = lazyListState,
            ) {
                lazyItems(filteredAssistants, key = { assistant -> assistant.id }) { assistant ->
                    ReorderableItem(
                        state = reorderableState,
                        key = assistant.id,
                    ) { isDragging ->
                        val memories by vm.getMemories(assistant).collectAsStateWithLifecycle(
                            initialValue = emptyList(),
                        )
                                CompanionSlab(
                            assistant = assistant,
                            settings = settings,
                            memories = memories,
                            onEdit = {
                                        navController.navigate(
                                            Screen.AssistantDetail(id = assistant.id.toString())
                                        )
                            },
                                    onShowActions = { actionSheetAssistant = assistant },
                            modifier = Modifier
                                        .scale(if (isDragging) 0.96f else 1f)
                                .fillMaxWidth()
                                .animateItem()
                                .then(
                                    if (!isFiltering) {
                                        Modifier.longPressDraggableHandle(
                                            onDragStarted = {
                                                        haptic.performHapticFeedback(
                                                            HapticFeedbackType.GestureThresholdActivate
                                                        )
                                            },
                                            onDragStopped = {
                                                        haptic.performHapticFeedback(
                                                            HapticFeedbackType.GestureEnd
                                                        )
                                                    },
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                        )
                    }
                }
                        item("tail") { Spacer(Modifier.height(24.dp)) }
                    }
                }
            }
        }
    }

    AssistantCreationSheet(createState)

    actionSheetAssistant?.let { assistant ->
        CompanionActionSheet(
            assistant = assistant,
            onDismiss = { actionSheetAssistant = null },
            onCopy = {
                vm.copyAssistant(assistant)
                actionSheetAssistant = null
            },
            onDelete = {
                vm.removeAssistant(assistant)
                actionSheetAssistant = null
            },
        )
    }
}

/* --------------------------------------------------------------------------- */

/** 底：极暗渐变 + 上方一片冷光 + 稀疏星点 + 右上角一只呼吸的蛾 */
@Composable
private fun CompanionBackdrop() {
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF0B0C10),
                            Rite.Ink,
                            Rite.Void,
                        )
                    )
                )
        )

        val transition = rememberInfiniteTransition(label = "companion")
        val breath by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(6400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "companion-breath",
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Rite.SilverBlueDeep.copy(alpha = 0.40f + breath * 0.10f),
                        Color.Transparent,
                    ),
                    center = androidx.compose.ui.geometry.Offset(size.width * 0.78f, size.height * 0.04f),
                    radius = size.height * 0.46f,
                ),
                radius = size.height * 0.46f,
                center = androidx.compose.ui.geometry.Offset(size.width * 0.78f, size.height * 0.04f),
            )
            // 星点：固定间距、按行列错开半格，随呼吸整体明灭
            val step = 42.dp.toPx()
            var row = 0
            var y = step * 0.5f
            while (y < size.height) {
                var x = (row % 2) * step * 0.5f
                while (x < size.width) {
                    drawCircle(
                        color = Rite.SilverLine.copy(alpha = 0.035f + breath * 0.03f),
                        radius = 0.7.dp.toPx(),
                        center = androidx.compose.ui.geometry.Offset(x, y),
                    )
                    x += step
                }
                y += step
                row++
            }
        }

        Image(
            painter = painterResource(R.drawable.home_moth),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 12.dp, top = 40.dp)
                .width(72.dp)
                .graphicsLayer {
                    alpha = 0.11f
                    rotationZ = -14f + breath * 10f
                    scaleX = 0.94f + breath * 0.10f
                    translationY = breath * 6f
                },
        )
    }
}

/** 标题：一线垂银 + 伴生 + 小字 */
@Composable
private fun CompanionHeader() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(26.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Rite.SilverLine.copy(alpha = 0.42f))
                    )
                )
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "伴　生",
            color = Rite.Silver,
            fontFamily = FontFamily.Serif,
            fontSize = 15.sp,
            letterSpacing = 6.sp,
        )
        Spacer(Modifier.height(4.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .width(20.dp)
                    .height(0.8.dp)
                    .background(Rite.SilverLine.copy(alpha = 0.22f))
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "COMPANIONS",
                color = Rite.SilverDim.copy(alpha = 0.34f),
                fontFamily = FontFamily.Serif,
                fontSize = 7.5.sp,
                letterSpacing = 3.sp,
            )
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .width(20.dp)
                    .height(0.8.dp)
                    .background(Rite.SilverLine.copy(alpha = 0.22f))
            )
        }
        Spacer(Modifier.height(12.dp))
    }
}

/** 搜索：无框，只有底缘一道左浓右淡的银线 */
@Composable
private fun CompanionSearch(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = HugeIcons.Search01,
                contentDescription = null,
                tint = Rite.SilverDim.copy(alpha = 0.6f),
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(10.dp))
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = Rite.Silver,
                    fontFamily = FontFamily.Serif,
                    fontSize = 13.sp,
                    letterSpacing = 0.8.sp,
                ),
                cursorBrush = SolidColor(Rite.SilverBlue),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    Box {
                        if (value.isEmpty()) {
                            Text(
                                text = "找一个名字…",
                                color = Rite.SilverDim.copy(alpha = 0.38f),
                                fontFamily = FontFamily.Serif,
                                fontSize = 12.5.sp,
                                letterSpacing = 1.2.sp,
                            )
                        }
                        inner()
                    }
                },
            )
            if (value.isNotEmpty()) {
                Spacer(Modifier.width(8.dp))
                Icon(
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
                .fillMaxWidth()
                .height(0.8.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Rite.SilverLine.copy(alpha = 0.40f),
                            Rite.SilverLine.copy(alpha = 0.07f),
                        )
                    )
                )
        )
    }
}

/** 标签筛选：直角钤印，选中的银字亮起并带一道内框 */
@Composable
private fun CompanionTags(
    settings: Settings,
    vm: AssistantVM,
    selectedTagIds: Set<Uuid>,
    onUpdateSelectedTagIds: (Set<Uuid>) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
        val tagsListState = rememberLazyListState()
        val tagsReorderableState = rememberReorderableLazyListState(tagsListState) { from, to ->
            val newTags = settings.assistantTags.toMutableList().apply {
                add(to.index, removeAt(from.index))
            }
            vm.updateSettings(settings.copy(assistantTags = newTags))
        }

        LazyRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(horizontal = 18.dp),
        modifier = Modifier.fillMaxWidth(),
        state = tagsListState,
        ) {
            lazyItems(items = settings.assistantTags, key = { tag -> tag.id }) { tag ->
            ReorderableItem(state = tagsReorderableState, key = tag.id) { isDragging ->
                val selected = tag.id in selectedTagIds
                Box(
                    modifier = Modifier
                        .scale(if (isDragging) 0.94f else 1f)
                        .clip(SlabShape)
                        .background(
                            if (selected) Rite.SilverBlueDeep.copy(alpha = 0.55f)
                            else Color.Transparent
                        )
                        .riteEdgeLine(Rite.SilverLine.copy(alpha = if (selected) 0.50f else 0.16f))
                        .clickable {
                                onUpdateSelectedTagIds(
                                if (selected) selectedTagIds - tag.id else selectedTagIds + tag.id
                            )
                                    }
                                .longPressDraggableHandle(
                                    onDragStarted = {
                                        haptic.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                                    },
                                    onDragStopped = {
                                        haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                                    },
                                )
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = tag.name,
                        color = if (selected) Rite.Silver else Rite.SilverDim.copy(alpha = 0.66f),
                        fontFamily = FontFamily.Serif,
                        fontSize = 10.sp,
                        letterSpacing = 1.4.sp,
                        )
                    }
                }
            }
        }
    }

/** 一个伴生：直角石板 + 左缘竖银线 + 头像 + 名字 + 记忆数 + 标签 */
@Composable
private fun CompanionSlab(
    assistant: Assistant,
    settings: Settings,
    memories: List<AssistantMemory>,
    onEdit: () -> Unit,
    onShowActions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(SlabShape)
            .background(Rite.Slate.copy(alpha = 0.78f))
            .riteEdgeLine(Rite.SilverLine.copy(alpha = 0.13f))
            .clickable(onClick = onEdit)
            .padding(top = 12.dp, bottom = 12.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(38.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            Rite.SilverLine.copy(alpha = 0.52f),
                            Color.Transparent,
                        )
                    )
                )
        )
        Spacer(Modifier.width(12.dp))
        UIAvatar(
            name = assistant.name.ifBlank { stringResource(R.string.assistant_page_default_assistant) },
            value = assistant.avatar,
            modifier = Modifier
                .size(42.dp)
                .heroAnimation("assistant_${assistant.id}"),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 11.dp),
        ) {
            Text(
                text = assistant.name.ifBlank {
                    stringResource(R.string.assistant_page_default_assistant)
                },
                color = Rite.Silver,
                fontFamily = FontFamily.Serif,
                fontSize = 14.sp,
                letterSpacing = 0.9.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (assistant.enableMemory) {
                    Text(
                        text = stringResource(R.string.assistant_page_memory_count, memories.size),
                        color = Rite.SilverBlue.copy(alpha = 0.72f),
                        fontFamily = FontFamily.Serif,
                        fontSize = 9.5.sp,
                        letterSpacing = 1.1.sp,
                    )
                }
                if (assistant.tags.isNotEmpty()) {
                    if (assistant.enableMemory) {
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .width(0.8.dp)
                                .height(9.dp)
                                .background(Rite.SilverLine.copy(alpha = 0.20f))
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    assistant.tags.take(2).fastForEach { tagId ->
                        val tag = settings.assistantTags.find { it.id == tagId }
                            ?: return@fastForEach
                        Text(
                            text = tag.name,
                            color = Rite.SilverDim.copy(alpha = 0.58f),
                            fontFamily = FontFamily.Serif,
                            fontSize = 9.5.sp,
                            letterSpacing = 1.sp,
                            modifier = Modifier.padding(end = 7.dp),
                        )
                    }
                    if (assistant.tags.size > 2) {
                        Text(
                            text = "+${assistant.tags.size - 2}",
                            color = Rite.SilverDim.copy(alpha = 0.34f),
                            fontFamily = FontFamily.Serif,
                            fontSize = 9.sp,
                        )
                    }
                }
            }
        }
        IconButton(
            shape = RoundedCornerShape(1.dp),
            onClick = onShowActions,
            modifier = Modifier.size(34.dp),
        ) {
            Icon(
                imageVector = HugeIcons.MoreVertical,
                contentDescription = stringResource(R.string.assistant_page_actions),
                tint = Rite.SilverDim.copy(alpha = 0.6f),
                modifier = Modifier.size(15.dp),
            )
        }
    }
}

/** 新建伴生：底稿抬上来，只有一个无框名字输入 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AssistantCreationSheet(
    state: EditState<Assistant>,
) {
    state.EditStateContent { assistant, update ->
        ModalBottomSheet(
            onDismissRequest = { state.dismiss() },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Rite.Float,
            contentColor = Rite.Silver,
            shape = SlabShape,
            scrimColor = Color.Black.copy(alpha = 0.72f),
            dragHandle = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, bottom = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .width(28.dp)
                            .height(0.8.dp)
                            .background(Rite.SilverLine.copy(alpha = 0.35f))
                    )
                }
            },
            sheetGesturesEnabled = false,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
                    .padding(top = 8.dp, bottom = 30.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "请一位伴生",
                        color = Rite.Silver,
                        fontFamily = FontFamily.Serif,
                        fontSize = 16.sp,
                        letterSpacing = 3.sp,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "NEW COMPANION",
                        color = Rite.SilverDim.copy(alpha = 0.32f),
                        fontFamily = FontFamily.Serif,
                        fontSize = 7.5.sp,
                        letterSpacing = 3.sp,
                    )
                }

                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.8.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color.Transparent,
                                    Rite.SilverLine.copy(alpha = 0.28f),
                                    Color.Transparent,
                                    )
                                )
                        )
                )

                Column {
                    Text(
                        text = stringResource(R.string.assistant_page_name),
                        color = Rite.SilverDim.copy(alpha = 0.5f),
                        fontFamily = FontFamily.Serif,
                        fontSize = 9.5.sp,
                        letterSpacing = 2.sp,
                    )
                    Spacer(Modifier.height(6.dp))
                    BasicTextField(
                        value = assistant.name,
                        onValueChange = { update(assistant.copy(name = it)) },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = Rite.Silver,
                            fontFamily = FontFamily.Serif,
                            fontSize = 15.sp,
                            letterSpacing = 1.sp,
                        ),
                        cursorBrush = SolidColor(Rite.SilverBlue),
                        modifier = Modifier.fillMaxWidth(),
                        decorationBox = { inner ->
                            Box {
                                if (assistant.name.isEmpty()) {
                                    Text(
                                        text = "名字",
                                        color = Rite.SilverDim.copy(alpha = 0.32f),
                                        fontFamily = FontFamily.Serif,
                                        fontSize = 15.sp,
                                        letterSpacing = 1.sp,
                                    )
                                }
                                inner()
                            }
                        },
                    )
                    Spacer(Modifier.height(7.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(0.8.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Rite.SilverLine.copy(alpha = 0.45f),
                                        Rite.SilverLine.copy(alpha = 0.08f),
                                    )
                                )
                            )
                        )
                    }

                    AssistantImporter(
                        onUpdate = {
                            update(it)
                            state.confirm()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(shape = RoundedCornerShape(1.dp), onClick = { state.dismiss() }) {
                        Text(
                            text = stringResource(R.string.assistant_page_cancel),
                            color = Rite.SilverDim,
                            fontFamily = FontFamily.Serif,
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    TextButton(shape = RoundedCornerShape(1.dp), onClick = { state.confirm() }) {
                        Text(
                            text = stringResource(R.string.assistant_page_save),
                            color = Rite.Silver,
                            fontFamily = FontFamily.Serif,
                            letterSpacing = 1.5.sp,
                        )
                    }
                }
            }
        }
    }
}

/** 长按出来的操作：克隆 / 删除，两行银线账 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CompanionActionSheet(
    assistant: Assistant,
    onDismiss: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit,
) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    val displayName = assistant.name.ifBlank {
        stringResource(R.string.assistant_page_default_assistant)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Rite.Float,
        contentColor = Rite.Silver,
        shape = SlabShape,
        scrimColor = Color.Black.copy(alpha = 0.72f),
        dragHandle = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(28.dp)
                        .height(0.8.dp)
                        .background(Rite.SilverLine.copy(alpha = 0.35f))
        )
            }
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .padding(bottom = 30.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
        ) {
            UIAvatar(
                    name = displayName,
                value = assistant.avatar,
                    modifier = Modifier.size(36.dp),
            )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = displayName,
                    color = Rite.Silver,
                    fontFamily = FontFamily.Serif,
                    fontSize = 14.sp,
                    letterSpacing = 1.sp,
                )
                    }

            SilverRule()

            SheetAction(
                label = stringResource(R.string.assistant_page_clone),
                caption = "CLONE",
                tint = Rite.Silver,
                onClick = { onCopy() },
                            ) {
                Icon(
                    imageVector = HugeIcons.Copy01,
                    contentDescription = null,
                    tint = Rite.SilverDim,
                    modifier = Modifier.size(16.dp),
                )
            }

            if (assistant.id !in DEFAULT_ASSISTANTS_IDS) {
                SilverRule()
                SheetAction(
                    label = stringResource(R.string.assistant_page_delete),
                    caption = "DELETE",
                    tint = Rite.Error,
                    onClick = { showDeleteDialog = true },
                ) {
                    Icon(
                        imageVector = HugeIcons.Delete01,
                        contentDescription = null,
                        tint = Rite.Error,
                        modifier = Modifier.size(16.dp),
                                )
                            }
                        }
            SilverRule()
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = Rite.Float,
            shape = SlabShape,
            title = {
                Text(
                    color = Rite.Silver,
                    fontFamily = FontFamily.Serif,
                    letterSpacing = 3.sp,
                    fontSize = 18.sp,
                    text = stringResource(R.string.assistant_page_delete),
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.assistant_page_delete_dialog_text),
                    color = Rite.SilverDim,
                    fontFamily = FontFamily.Serif,
                    fontSize = 13.sp,
                )
            },
            confirmButton = {
                TextButton(
                    shape = RoundedCornerShape(1.dp),
                    onClick = {
                        showDeleteDialog = false
                        onDelete()
                    }
                ) {
                    Text(
                        text = stringResource(R.string.confirm),
                        color = Rite.Error,
                        fontFamily = FontFamily.Serif,
                    )
                }
            },
            dismissButton = {
                TextButton(shape = RoundedCornerShape(1.dp), onClick = { showDeleteDialog = false }) {
                    Text(
                        text = stringResource(R.string.cancel),
                        color = Rite.SilverDim,
                        fontFamily = FontFamily.Serif,
                    )
                }
            },
        )
    }
}

/** 一条左右渐隐的银线 */
@Composable
private fun SilverRule(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .height(0.8.dp)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color.Transparent,
                        Rite.SilverLine.copy(alpha = 0.22f),
                        Color.Transparent,
                    )
                )
            )
    )
}

/** 抽屉式的一行动作：图标 + 中文 + 英文小字 */
@Composable
private fun SheetAction(
    label: String,
    caption: String,
    tint: Color,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon()
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            color = tint,
            fontFamily = FontFamily.Serif,
            fontSize = 13.5.sp,
            letterSpacing = 1.sp,
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = caption,
            color = Rite.SilverDim.copy(alpha = 0.28f),
            fontFamily = FontFamily.Serif,
            fontSize = 8.sp,
            letterSpacing = 2.sp,
        )
    }
}
