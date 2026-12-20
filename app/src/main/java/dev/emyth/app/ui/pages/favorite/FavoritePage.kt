/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.pages.favorite

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.emyth.app.R
import dev.emyth.app.ui.components.nav.BackButton
import dev.emyth.app.ui.components.rite.BreathingOrnament
import dev.emyth.app.ui.components.rite.Colophon
import dev.emyth.app.ui.components.rite.GhostKey
import dev.emyth.app.ui.components.rite.RiteDivider
import dev.emyth.app.ui.components.rite.RiteFrameBox
import dev.emyth.app.ui.components.rite.RiteHeader
import dev.emyth.app.ui.components.rite.RiteInkSeal
import dev.emyth.app.ui.components.rite.clickableNoRipple
import dev.emyth.app.ui.context.LocalNavController
import dev.emyth.app.ui.theme.CustomColors
import dev.emyth.app.ui.theme.Rite
import dev.emyth.app.ui.theme.RiteCtl
import dev.emyth.app.ui.theme.RitePanelShape
import dev.emyth.app.ui.theme.themeFrame
import dev.emyth.app.utils.navigateToChatPage
import dev.emyth.app.utils.plus
import dev.emyth.app.utils.toLocalDateTime
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import java.time.Instant

/**
 * 珍藏 —— 一本收藏册。
 *
 * 每条收藏是一张贴在本子里的贴纸：
 *   - 贴纸本体：一张空心相框，框有厚度、正面原样贴（只位移不改色）
 *   - 框下面：本子上的题签，写着这条收藏的名字
 *     （用户命名了就用用户的，没命名就取内容前五个字）
 *   - 右上角：一枚封蜡
 *
 * 交互：
 *   - 点一下贴纸 → 打开这一条的详情卡（不跳走）
 *   - 长按贴纸 → 定位到聊天记录里那一条
 *   - 详情卡里能复制内容、能加分类标签、能改名、能取消收藏
 *   - 顶部一条分类标签，可新建 / 改名 / 删除；点标签筛选
 */
private val SealShape = RoundedCornerShape(1.dp)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritePage(vm: FavoriteVM = koinViewModel()) {
    val navController = LocalNavController.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val clipboard = LocalClipboardManager.current

    val favorites = vm.nodeFavorites.collectAsStateWithLifecycle().value
    val allTags = vm.tags.collectAsStateWithLifecycle().value

    val favoriteRemovedText = stringResource(R.string.favorite_page_removed)
    val undoText = stringResource(R.string.history_page_undo)
    val copiedText = stringResource(R.string.favorite_page_copied)

    // 当前选中的分类标签；null = 全部
    var activeTag by remember { mutableStateOf<String?>(null) }
    // 打开的详情条目
    var openedItem by remember { mutableStateOf<NodeFavoriteListItem?>(null) }
    // 正在改名的条目
    var renamingItem by remember { mutableStateOf<NodeFavoriteListItem?>(null) }
    // 长按弹出的操作菜单针对的条目
    var actioningItem by remember { mutableStateOf<NodeFavoriteListItem?>(null) }
    // 标签管理
    var managingTags by remember { mutableStateOf(false) }
    var creatingTag by remember { mutableStateOf(false) }
    var editingTag by remember { mutableStateOf<String?>(null) }

    val visible = remember(favorites, activeTag) {
        if (activeTag == null) favorites else favorites.filter { it.tags.contains(activeTag) }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                navigationIcon = { BackButton() },
                title = {
                    Text(
                        color = Rite.SilverDim,
                        fontFamily = FontFamily.Serif,
                        letterSpacing = 4.sp,
                        fontSize = 13.sp,
                        text = stringResource(R.string.favorite_page_title),
                    )
                },
                actions = {
                    GhostKey(
                        text = "标签",
                        onClick = { managingTags = true },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                },
                colors = CustomColors.topBarColors,
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            CabinetBackdrop()

            if (favorites.isEmpty()) {
                EmptyCabinet()
            } else {
                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Fixed(2),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 30.dp),
                    horizontalArrangement = Arrangement.spacedBy(11.dp),
                    verticalItemSpacing = 11.dp,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    item(span = androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan.FullLine) {
                        Column {
                            RiteHeader(
                                title = "珍　藏",
                                latin = "THE RELIQUARY",
                                titleSize = 19,
                            )
                            Row(
                                Modifier.fillMaxWidth().padding(bottom = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.rite_frame_oval_wide),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(30.dp).alpha(0.22f),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "共 ${visible.size} 件 · 均已归档",
                                    color = Rite.SilverDim.copy(alpha = 0.6f),
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 10.sp,
                                    letterSpacing = 1.6.sp,
                                )
                                Spacer(Modifier.weight(1f))
                                Image(
                                    painter = painterResource(R.drawable.rite_wreath),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(26.dp).alpha(0.16f),
                                )
                            }

                            // 分类标签：可新建 / 改名 / 删除；点一下筛选
                            TagStrip(
                                tags = allTags,
                                active = activeTag,
                                onSelect = { tag -> activeTag = if (activeTag == tag) null else tag },
                                onManage = { managingTags = true },
                            )
                        }
                    }

                    items(visible.size) { index ->
                        val item = visible[index]
                        StickerCard(
                            item = item,
                            frame = themeFrame("favoriteFrame", R.drawable.rite_frame_case),
                            onOpen = { openedItem = item },
                            onLongPress = { actioningItem = item },
                            allTags = allTags,
                        )
                    }

                    item(span = androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan.FullLine) {
                        Colophon("CABINET OF SMALL ETERNITIES")
                    }
                }
            }
        }
    }

    /* ---------------- 长按操作菜单 ---------------- */

    actioningItem?.let { item ->
        AlertDialog(
            onDismissRequest = { actioningItem = null },
            title = {
                Text(
                    color = Rite.Silver,
                    fontFamily = FontFamily.Serif,
                    fontSize = 14.sp,
                    letterSpacing = 2.5.sp,
                    text = item.displayTitle,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = item.preview.ifBlank { "（没有正文）" },
                        color = Rite.SilverDim.copy(alpha = 0.70f),
                        fontFamily = FontFamily.Serif,
                        fontSize = 11.5.sp,
                        lineHeight = 18.sp,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                    )
                    RiteDivider(alpha = 0.2f)
                    Text(
                        text = "加入分类标签",
                        color = Rite.SilverDim.copy(alpha = 0.62f),
                        fontFamily = FontFamily.Serif,
                        fontSize = 11.sp,
                        letterSpacing = 1.6.sp,
                    )
                    TagPickRow(
                        allTags = allTags,
                        selected = item.tags,
                        onToggle = { tag -> vm.toggleTag(item.refKey, tag) },
                    )
                    Text(
                        text = "来自「${item.conversationTitle.ifBlank { "未命名会话" }}」",
                        color = Rite.SilverDim.copy(alpha = 0.36f),
                        fontFamily = FontFamily.Serif,
                        fontSize = 9.5.sp,
                        letterSpacing = 0.6.sp,
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    GhostKey(
                        text = "去聊天",
                        onClick = {
                            actioningItem = null
                            navigateToChatPage(navController, chatId = item.conversationId, nodeId = item.nodeId)
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    )
                    GhostKey(
                        text = "改名",
                        onClick = {
                            actioningItem = null
                            renamingItem = item
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            },
            dismissButton = {
                GhostKey(
                    text = "取消收藏",
                    danger = true,
                    onClick = {
                        actioningItem = null
                        scope.launch {
                            val entity = vm.getEntityByRefKey(item.refKey)
                            vm.removeFavorite(item.refKey)
                            val result = snackbarHostState.showSnackbar(
                                message = favoriteRemovedText,
                                actionLabel = undoText,
                                withDismissAction = true,
                            )
                            if (result == SnackbarResult.ActionPerformed && entity != null) {
                                vm.restoreFavorite(entity)
                            }
                        }
                    },
                )
            },
            shape = RitePanelShape,
            containerColor = Rite.Panel,
        )
    }

    /* ---------------- 详情卡 ---------------- */

    openedItem?.let { item ->
        FavoriteDetailDialog(
            item = item,
            allTags = allTags,
            onDismiss = { openedItem = null },
            onCopy = {
                clipboard.setText(AnnotatedString(item.preview))
                scope.launch { snackbarHostState.showSnackbar(copiedText) }
            },
            onUnfavorite = {
                scope.launch {
                    val entity = vm.getEntityByRefKey(item.refKey)
                    vm.removeFavorite(item.refKey)
                    openedItem = null
                    val result = snackbarHostState.showSnackbar(
                        message = favoriteRemovedText,
                        actionLabel = undoText,
                        withDismissAction = true,
                    )
                    if (result == SnackbarResult.ActionPerformed && entity != null) {
                        vm.restoreFavorite(entity)
                    }
                }
            },
            onToggleTag = { tag -> vm.toggleTag(item.refKey, tag) },
            onRename = {
                openedItem = null
                renamingItem = item
            },
            onGotoChat = {
                openedItem = null
                navigateToChatPage(navController, chatId = item.conversationId, nodeId = item.nodeId)
            },
        )
    }

    /* ---------------- 改名 ---------------- */

    renamingItem?.let { item ->
        var text by remember { mutableStateOf(item.customName.orEmpty()) }
        AlertDialog(
            onDismissRequest = { renamingItem = null },
            title = {
                Text(
                    color = Rite.Silver,
                    fontFamily = FontFamily.Serif,
                    fontSize = 14.sp,
                    letterSpacing = 2.5.sp,
                    text = "命名这一件",
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "留空则显示内容的前五个字：${item.preview.trim().take(5).ifBlank { "未命名" }}",
                        color = Rite.SilverDim.copy(alpha = 0.55f),
                        fontFamily = FontFamily.Serif,
                        fontSize = 11.sp,
                    )
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = RiteCtl.outlined(),
                    )
                }
            },
            confirmButton = {
                GhostKey(text = "保存", onClick = {
                    vm.rename(item.refKey, text.trim())
                    renamingItem = null
                })
            },
            dismissButton = {
                GhostKey(text = "取消", onClick = { renamingItem = null })
            },
            shape = RitePanelShape,
            containerColor = Rite.Panel,
        )
    }

    /* ---------------- 标签管理 ---------------- */

    if (managingTags) {
        AlertDialog(
            onDismissRequest = { managingTags = false },
            title = {
                Text(
                    color = Rite.Silver,
                    fontFamily = FontFamily.Serif,
                    fontSize = 14.sp,
                    letterSpacing = 2.5.sp,
                    text = "分类标签",
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (allTags.isEmpty()) {
                        Text(
                            text = "还没有标签。点下面「新建」建一个。",
                            color = Rite.SilverDim.copy(alpha = 0.55f),
                            fontFamily = FontFamily.Serif,
                            fontSize = 11.5.sp,
                        )
                    }
                    allTags.forEach { tag ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = tag,
                                color = Rite.Silver,
                                fontFamily = FontFamily.Serif,
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f),
                            )
                            GhostKey(
                                text = "改名",
                                onClick = { editingTag = tag },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            GhostKey(
                                text = "删除",
                                onClick = { vm.deleteTag(tag) },
                                danger = true,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            },
            confirmButton = {
                GhostKey(text = "新建", onClick = { creatingTag = true })
            },
            dismissButton = {
                GhostKey(text = "完成", onClick = { managingTags = false })
            },
            shape = RitePanelShape,
            containerColor = Rite.Panel,
        )
    }

    if (creatingTag) {
        var text by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { creatingTag = false },
            title = {
                Text(
                    color = Rite.Silver,
                    fontFamily = FontFamily.Serif,
                    fontSize = 14.sp,
                    letterSpacing = 2.5.sp,
                    text = "新建标签",
                )
            },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = RiteCtl.outlined(),
                )
            },
            confirmButton = {
                GhostKey(text = "创建", onClick = {
                    vm.createTag(text.trim())
                    creatingTag = false
                })
            },
            dismissButton = {
                GhostKey(text = "取消", onClick = { creatingTag = false })
            },
            shape = RitePanelShape,
            containerColor = Rite.Panel,
        )
    }

    editingTag?.let { old ->
        var text by remember { mutableStateOf(old) }
        AlertDialog(
            onDismissRequest = { editingTag = null },
            title = {
                Text(
                    color = Rite.Silver,
                    fontFamily = FontFamily.Serif,
                    fontSize = 14.sp,
                    letterSpacing = 2.5.sp,
                    text = "改标签名",
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "改完名，挂着这个标签的收藏会一起改。",
                        color = Rite.SilverDim.copy(alpha = 0.55f),
                        fontFamily = FontFamily.Serif,
                        fontSize = 11.sp,
                    )
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = RiteCtl.outlined(),
                    )
                }
            },
            confirmButton = {
                GhostKey(text = "保存", onClick = {
                    vm.renameTag(old, text.trim())
                    editingTag = null
                })
            },
            dismissButton = {
                GhostKey(text = "取消", onClick = { editingTag = null })
            },
            shape = RitePanelShape,
            containerColor = Rite.Panel,
        )
    }
}

/* ---------------------------------------------------------------------------
 * 贴纸卡：一张相框贴纸 + 框下的题签
 * ------------------------------------------------------------------------- */

@Composable
private fun StickerCard(
    item: NodeFavoriteListItem,
    frame: Int,
    onOpen: () -> Unit,
    onLongPress: () -> Unit,
    allTags: List<String>,
) {
    val interactionSource = remember { MutableInteractionSource() }
    // 点击时贴纸轻轻按下去一点，像真的贴纸被按到
    val press by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (press) 0.97f else 1f,
        animationSpec = tween(140),
        label = "sticker-press",
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        // 贴纸本体
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = { onOpen() },
                    onLongClick = { onLongPress() },
                )
        ) {
            RiteFrameBox(
                frame = frame,
                thickness = 2,
                thicknessStep = 1.dp,
                sheen = true,
                contentPadding = 8.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                // 贴纸里的东西：这段内容的一小截
                Box(
                    Modifier
                        .fillMaxSize()
                        .clip(SealShape)
                        .background(Brush.verticalGradient(listOf(Rite.Panel, Rite.Slate)))
                )
                Column(
                    Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = item.preview.ifBlank { "…" },
                        color = Rite.SilverDim.copy(alpha = 0.62f),
                        fontFamily = FontFamily.Serif,
                        fontSize = 10.5.sp,
                        lineHeight = 15.sp,
                        maxLines = 5,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
                // 右上角一枚封蜡
                Image(
                    painter = painterResource(R.drawable.rite_ring_pearl),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 6.dp, end = 6.dp)
                        .size(12.dp)
                        .alpha(0.5f),
                )
            }
        }

        // 框下的题签：名字写在框外，不塞在框里
        Spacer(Modifier.height(6.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(1.dp))
                .clickableNoRipple { onOpen() }
        ) {
            Text(
                text = item.displayTitle,
                color = Rite.Silver,
                fontFamily = FontFamily.Serif,
                fontSize = 12.sp,
                letterSpacing = 0.8.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = Instant.ofEpochMilli(item.createdAt).toLocalDateTime(),
                    color = Rite.SilverDim.copy(alpha = 0.30f),
                    fontFamily = FontFamily.Serif,
                    fontSize = 8.sp,
                    letterSpacing = 0.6.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (item.tags.isNotEmpty()) {
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "· ${item.tags.joinToString(" ")}",
                        color = Rite.SilverDim.copy(alpha = 0.34f),
                        fontFamily = FontFamily.Serif,
                        fontSize = 8.sp,
                        letterSpacing = 0.6.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/* ---------------------------------------------------------------------------
 * 详情卡：打开收藏后看到的那一张单独的卡
 * ------------------------------------------------------------------------- */

@Composable
private fun FavoriteDetailDialog(
    item: NodeFavoriteListItem,
    allTags: List<String>,
    onDismiss: () -> Unit,
    onCopy: () -> Unit,
    onUnfavorite: () -> Unit,
    onToggleTag: (String) -> Unit,
    onRename: () -> Unit,
    onGotoChat: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                color = Rite.Silver,
                fontFamily = FontFamily.Serif,
                fontSize = 14.sp,
                letterSpacing = 2.5.sp,
                text = item.displayTitle,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // 原文
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(SealShape)
                        .background(Rite.Slate.copy(alpha = 0.55f))
                        .padding(12.dp)
                ) {
                    SelectionContainer {
                        Text(
                            text = item.preview.ifBlank { "（没有正文）" },
                            color = Rite.SilverDim.copy(alpha = 0.78f),
                            fontFamily = FontFamily.Serif,
                            fontSize = 12.sp,
                            lineHeight = 19.sp,
                        )
                    }
                }

                Text(
                    text = "来自「${item.conversationTitle.ifBlank { "未命名会话" }}」",
                    color = Rite.SilverDim.copy(alpha = 0.40f),
                    fontFamily = FontFamily.Serif,
                    fontSize = 10.sp,
                    letterSpacing = 0.8.sp,
                )

                RiteDivider(alpha = 0.2f)

                // 分类标签
                Text(
                    text = "分类标签",
                    color = Rite.SilverDim.copy(alpha = 0.62f),
                    fontFamily = FontFamily.Serif,
                    fontSize = 11.sp,
                    letterSpacing = 1.6.sp,
                )
                TagPickRow(
                    allTags = allTags,
                    selected = item.tags,
                    onToggle = onToggleTag,
                )

                Text(
                    text = "长按贴纸可打开操作菜单：去聊天定位 / 加分类标签 / 改名 / 取消收藏。",
                    color = Rite.SilverDim.copy(alpha = 0.32f),
                    fontFamily = FontFamily.Serif,
                    fontSize = 9.5.sp,
                    letterSpacing = 0.6.sp,
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                GhostKey(text = "复制", onClick = onCopy, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp))
                GhostKey(text = "改名", onClick = onRename, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp))
                GhostKey(text = "去聊天", onClick = onGotoChat, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp))
            }
        },
        dismissButton = {
            GhostKey(text = "取消收藏", onClick = onUnfavorite, danger = true)
        },
        shape = RitePanelShape,
        containerColor = Rite.Panel,
    )
}

/* ---------------------------------------------------------------------------
 * 标签条 / 标签选择
 * ------------------------------------------------------------------------- */

@Composable
private fun TagStrip(
    tags: List<String>,
    active: String?,
    onSelect: (String) -> Unit,
    onManage: () -> Unit,
) {
    if (tags.isEmpty()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "还没有分类标签",
                color = Rite.SilverDim.copy(alpha = 0.34f),
                fontFamily = FontFamily.Serif,
                fontSize = 10.sp,
                letterSpacing = 1.2.sp,
            )
            Spacer(Modifier.width(10.dp))
            GhostKey(
                text = "新建",
                onClick = onManage,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 3.dp),
            )
        }
        return
    }
    LazyRow(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        item {
            TagChip(
                text = "全部",
                selected = active == null,
                onClick = { onSelect("") },
            )
        }
        items(tags, key = { it }) { tag ->
            TagChip(
                text = tag,
                selected = active == tag,
                onClick = { onSelect(tag) },
            )
        }
        item {
            GhostKey(
                text = "管理",
                onClick = onManage,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 3.dp),
            )
        }
    }
}

/** 一枚标签。无边框，只靠字色与底色区分选中。 */
@Composable
private fun TagChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(1.dp))
            .background(if (selected) Rite.SilverBlueDeep.copy(alpha = 0.55f) else Color.Transparent)
            .clickableNoRipple { onClick() }
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = text,
            color = if (selected) Rite.Silver else Rite.SilverDim.copy(alpha = 0.58f),
            fontFamily = FontFamily.Serif,
            fontSize = 11.sp,
            letterSpacing = 1.sp,
        )
    }
}

/** 详情卡里的标签选择行：点一下加/去。 */
@Composable
private fun TagPickRow(
    allTags: List<String>,
    selected: List<String>,
    onToggle: (String) -> Unit,
) {
    if (allTags.isEmpty()) {
        Text(
            text = "还没有标签，去顶栏「标签」建一个。",
            color = Rite.SilverDim.copy(alpha = 0.34f),
            fontFamily = FontFamily.Serif,
            fontSize = 10.sp,
        )
        return
    }
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        allTags.forEach { tag ->
            val on = selected.contains(tag)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(1.dp))
                    .background(if (on) Rite.SilverBlueDeep.copy(alpha = 0.55f) else Color.Transparent)
                    .clickableNoRipple { onToggle(tag) }
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Text(
                    text = tag,
                    color = if (on) Rite.Silver else Rite.SilverDim.copy(alpha = 0.52f),
                    fontFamily = FontFamily.Serif,
                    fontSize = 10.5.sp,
                    letterSpacing = 0.8.sp,
                )
            }
        }
    }
}

/* ---------------------------------------------------------------------------
 * 柜底 / 空态
 * ------------------------------------------------------------------------- */

@Composable
private fun CabinetBackdrop() {
    Box(Modifier.fillMaxSize()) {

        Image(
            painter = painterResource(R.drawable.rite_texture_dark),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().alpha(0.05f),
        )
        val t = rememberInfiniteTransition(label = "reliquary")
        val breath by t.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(7600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "breath",
        )
        BoxWithConstraints(Modifier.fillMaxSize()) {
            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                val c = androidx.compose.ui.geometry.Offset(size.width * 0.5f, -size.height * 0.05f)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Rite.SilverBlueDeep.copy(alpha = 0.34f + breath * 0.10f), Color.Transparent),
                        center = c,
                        radius = size.height * 0.46f,
                    ),
                    radius = size.height * 0.46f,
                    center = c,
                )
            }
            // 左下角垂着的蝴蝶结，右上角探出一条枝叶
            Image(
                painter = painterResource(R.drawable.rite_bow_small),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .width(52.dp)
                    .offset(x = (-10).dp, y = maxHeight * 0.30f)
                    .alpha(0.13f)
                    .graphicsLayer { rotationZ = -12f },
            )
            Image(
                painter = painterResource(R.drawable.rite_leaf_branch),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .width(78.dp)
                    .offset(x = maxWidth * 0.62f, y = maxHeight * 0.05f)
                    .alpha(0.07f)
                    .graphicsLayer { rotationZ = 26f },
            )
            Image(
                painter = painterResource(R.drawable.rite_frame_case),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .width(96.dp)
                    .offset(x = maxWidth * 0.80f, y = maxHeight * 0.42f)
                    .alpha(0.05f),
            )
        }
    }
}

@Composable
private fun EmptyCabinet() {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 40.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // 空态：一枚落在纸上的花束（主题包可换）+ 底下极慢呼吸的相框
        RiteInkSeal(
            drawable = themeFrame("emptySeal", R.drawable.rite_bouquet),
            size = 92.dp,
        )
        Spacer(Modifier.height(12.dp))
        BreathingOrnament(R.drawable.rite_frame_baroque_silver, 84.dp, base = 0.10f, swing = 0.07f)
        Spacer(Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.favorite_page_no_favorites),
            color = Rite.SilverDim.copy(alpha = 0.6f),
            fontFamily = FontFamily.Serif,
            fontSize = 12.sp,
            letterSpacing = 1.4.sp,
        )
    }
}
