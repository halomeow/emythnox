/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.pages.workshop

import android.content.Context
import android.content.Intent
import android.webkit.MimeTypeMap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.emyth.app.data.db.entity.WorkshopMessageEntity
import dev.emyth.app.data.model.Assistant
import dev.emyth.app.data.datastore.findModelById
import dev.emyth.app.data.model.Avatar
import dev.emyth.app.data.db.entity.WorkshopSessionEntity
import dev.emyth.app.data.workshop.WorkshopPromptPack
import dev.emyth.app.ui.components.nav.BackButton
import dev.emyth.app.ui.components.rite.riteEdgeLine
import dev.emyth.app.ui.components.rite.RiteHeader
import dev.emyth.app.ui.components.rite.RiteSheetHandle
import androidx.compose.foundation.shape.RoundedCornerShape
import dev.emyth.app.ui.components.rite.RiteGlyph
import dev.emyth.app.ui.components.ai.ModelSelector
import dev.emyth.app.ui.components.ui.UIAvatar
import dev.emyth.app.ui.theme.CustomColors
import dev.emyth.app.ui.theme.RiteScrim
import dev.emyth.app.ui.theme.RiteSheetShape
import me.rerere.ai.provider.ModelType
import dev.emyth.app.utils.plus
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.Add01
import me.rerere.hugeicons.stroke.ArrowUp01
import me.rerere.hugeicons.stroke.Copy01
import me.rerere.hugeicons.stroke.Delete01
import me.rerere.hugeicons.stroke.Download01
import me.rerere.hugeicons.stroke.File02
import me.rerere.hugeicons.stroke.FileImport
import me.rerere.hugeicons.stroke.FloppyDisk
import me.rerere.hugeicons.stroke.Folder01
import me.rerere.hugeicons.stroke.Image02
import me.rerere.hugeicons.stroke.Tools
import org.koin.androidx.compose.koinViewModel
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.TopAppBar
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.sp
import dev.emyth.app.R
import dev.emyth.app.ui.components.ui.DotLoading
import dev.emyth.app.ui.theme.Rite
import dev.emyth.app.ui.components.rite.GhostKeyContent

/**
 * 工作间：一间点着灯的工房。
 *
 * - 侧栏一册施工单，一张施工单一个对话
 * - 施工区里跟机来回改，回复可存进文件区
 * - 文件区是一页账，成品能导入玩具箱或直接打开
 *
 * 通篇直角石板、0.8dp 银线、衬线字，不出现任何 Material 圆角与实心主色块。
 */
private val SlabShape = RoundedCornerShape(1.dp)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkshopPage() {
    val vm: WorkshopVM = koinViewModel()
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    var tab by remember { mutableStateOf(0) }
    var input by remember { mutableStateOf("") }
    var showBlueprint by remember { mutableStateOf(false) }
    var showNewPack by remember { mutableStateOf(false) }
    var selectedPackIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var pendingDelete by remember { mutableStateOf<WorkshopSessionEntity?>(null) }
    var renaming by remember { mutableStateOf<WorkshopSessionEntity?>(null) }

    // 聊天页的 AI 会在后台往施工单里写文件，回到本页时刷新一下文件区
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) vm.refreshFiles()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // 相册图片
    val imageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) vm.addAttachments(listOf(uri))
    }
    // 任意附件
    val fileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) vm.addAttachments(uris)
    }

    LaunchedEffect(state.notice) {
        state.notice?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearNotice()
        }
    }
    LaunchedEffect(state.error) {
        state.error?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearError()
        }
    }
    LaunchedEffect(state.messages.size, tab) {
        if (tab == 0 && state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.lastIndex)
        }
    }

    val currentTitle = state.sessions.firstOrNull { it.id == state.currentSessionId }?.title
        ?: "工作间"

    ModalNavigationDrawer(
        drawerState = drawerState,
        scrimColor = Rite.Void.copy(alpha = 0.72f),
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = Color(0xF0050507),
                drawerShape = RoundedCornerShape(topEnd = 1.dp, bottomEnd = 1.dp),
            ) {
                // 单册头：一线垂银 + 计数 + 新建
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 10.dp, top = 22.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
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
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "施工单",
                            color = Rite.Silver,
                            fontFamily = FontFamily.Serif,
                            fontSize = 15.sp,
                            letterSpacing = 3.sp,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "${state.sessions.size} 张 · 点开切换",
                            color = Rite.SilverDim.copy(alpha = 0.5f),
                            fontFamily = FontFamily.Serif,
                            fontSize = 9.5.sp,
                            letterSpacing = 1.2.sp,
                        )
                    }
                    RiteSquareKey(
                        icon = HugeIcons.Add01,
                        onClick = {
                        vm.newSession()
                        scope.launch { drawerState.close() }
                        },
                    )
                    }
                SilverRule()
                if (state.sessions.isEmpty()) {
                    Text(
                        text = "还没有施工单，点上面的 + 开一张。",
                        color = Rite.SilverDim.copy(alpha = 0.55f),
                        fontFamily = FontFamily.Serif,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(18.dp),
                    )
                }
                LazyColumn(modifier = Modifier.weight(1f)) {
                    items(state.sessions, key = { it.id }) { session ->
                        SessionRow(
                            session = session,
                            selected = session.id == state.currentSessionId,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            onClick = {
                                vm.selectSession(session.id)
                                tab = 0
                                scope.launch { drawerState.close() }
                            },
                            onLongClick = { renaming = session },
                            onDelete = { pendingDelete = session },
                        )
                    }
                }
                SilverRule()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    RiteTextKey(
                        "清理空单",
                        onClick = {
                        vm.cleanup()
                        scope.launch { drawerState.close() }
                        },
                    )
                    RiteTextKey(
                        "施工话术",
                        onClick = {
                        showBlueprint = true
                        scope.launch { drawerState.close() }
                        },
                    )
                }
            }
        },
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    androidx.compose.material3.Snackbar(
                        snackbarData = data,
                        shape = SlabShape,
                        containerColor = Rite.Float,
                        contentColor = Rite.Silver,
                    )
                }
            },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            color = Rite.Silver,
                            fontFamily = FontFamily.Serif,
                            letterSpacing = 3.sp,
                            fontSize = 18.sp,
                            text = currentTitle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    navigationIcon = { BackButton() },
                    actions = {
                        RiteSquareKey(
                            icon = HugeIcons.Tools,
                            onClick = { scope.launch { drawerState.open() } },
                        )
                        RiteSquareKey(icon = HugeIcons.Add01, onClick = { vm.newSession() })
                        RiteSquareKey(
                            icon = HugeIcons.Copy01,
                            onClick = { showBlueprint = true },
                        )
                        RiteSquareKey(icon = HugeIcons.Delete01, onClick = { vm.cleanup() })
                        Spacer(Modifier.width(6.dp))
                    },
                    colors = CustomColors.topBarColors,
                )
            },
            bottomBar = {
                if (tab == 0) {
                    InputBar(
                        value = input,
                        onValueChange = { input = it },
                        attachments = state.attachments,
                        onPickImage = {
                            imageLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onPickFile = { fileLauncher.launch(arrayOf("*/*")) },
                        onRemoveAttachment = vm::removeAttachment,
                        sending = state.sending,
                        enabled = state.currentSessionId != null,
                        onSend = {
                            val text = input
                            input = ""
                            vm.send(text)
                        },
                        onStop = vm::stop,
                    )
                }
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                WorkshopBackdrop()

                Column(modifier = Modifier.fillMaxSize()) {
                    RiteHeader(
                        title = "工　坊",
                        latin = "THE ATELIER",
                        titleSize = 15,
                        ornament = true,
                        modifier = Modifier.padding(top = 2.dp, bottom = 2.dp),
                    )
                    ChamberTabs(
                        tab = tab,
                        fileCount = state.files.size,
                        onSelect = { tab = it },
                    )
                    AtelierStrip(
                        assistants = state.assistants,
                        assistantId = state.assistantId,
                        providers = state.providers,
                        modelId = state.modelId,
                        onSelectAssistant = vm::selectAssistant,
                        onSelectModel = { vm.selectModel(it) },
                    )
                when (tab) {
                    0 -> ChatArea(
                        sessions = state.sessions,
                        currentSessionId = state.currentSessionId,
                        messages = state.messages,
                        streaming = state.streaming,
                        sending = state.sending,
                        listState = listState,
                        onDeleteMessage = vm::deleteMessage,
                        onSaveMessage = vm::saveMessageToFiles,
                        onNewSession = vm::newSession,
                    )

                    else -> FileArea(
                        files = state.files,
                        sessionId = state.currentSessionId,
                        onImport = { vm.importFile(it) },
                        onDelete = vm::deleteFile,
                        onOpen = { openFile(context, it) },
                        onRefresh = vm::refreshFiles,
                    )
                }
            }
        }
    }
    }

    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = Rite.Float,
            shape = SlabShape,
            title = { RiteDialogTitle("撕掉这张施工单") },
            text = {
                Text(
                    text = "「${pendingDelete?.title}」的对话和文件会一起撕掉，找不回来。",
                    color = Rite.SilverDim,
                    fontFamily = FontFamily.Serif,
                    fontSize = 12.sp,
                    lineHeight = 19.sp,
                )
            },
            confirmButton = {
                GhostKeyContent(onClick = {
                    pendingDelete?.let { vm.deleteSession(it.id) }
                    pendingDelete = null
                }) {
                    RiteDialogConfirm("撕掉", Rite.Error) 
                }
            },
            dismissButton = {
                GhostKeyContent(onClick = { pendingDelete = null }) {
                    RiteDialogDismiss("留着") 
                }
            },
        )
    }

    if (renaming != null) {
        val session = renaming!!
        var title by remember(session.id) { mutableStateOf(session.title) }
        AlertDialog(
            onDismissRequest = { renaming = null },
            containerColor = Rite.Float,
            shape = SlabShape,
            title = { RiteDialogTitle("改个名字") },
            text = {
                RiteUnderlineField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = "施工单名字",
                )
            },
            confirmButton = {
                GhostKeyContent(onClick = {
                    vm.renameSession(session.id, title)
                    renaming = null
                }, enabled = title.isNotBlank()) {
                    RiteDialogConfirm("记下", if (title.isNotBlank()) Rite.Silver else Rite.SilverDim) 
                }
            },
            dismissButton = {
                GhostKeyContent(onClick = { renaming = null }) {
                    RiteDialogDismiss("算了") 
                }
            },
        )
    }

    if (showBlueprint) {
        PromptPackDialog(
            packs = state.promptPacks,
            selected = selectedPackIds,
            onToggle = { id ->
                selectedPackIds =
                    if (id in selectedPackIds) selectedPackIds - id else selectedPackIds + id
            },
            onAddToInput = {
                val picked = state.promptPacks.filter { it.id in selectedPackIds }
                if (picked.isNotEmpty()) {
                    input = buildString {
                        if (input.isNotBlank()) {
                            append(input.trimEnd())
                            append("\n\n")
                        }
                        append(picked.joinToString("\n\n") { it.content })
                    }
                }
                selectedPackIds = emptySet()
                showBlueprint = false
            },
            onNew = { showNewPack = true },
            onDelete = { pack ->
                selectedPackIds = selectedPackIds - pack.id
                vm.deletePromptPack(pack.id)
            },
            onDismiss = { showBlueprint = false },
        )
    }

    if (showNewPack) {
        NewPromptPackDialog(
            onSave = { title, content ->
                vm.addPromptPack(title, content)
                showNewPack = false
            },
            onDismiss = { showNewPack = false },
        )
    }
}

/* --------------------------------------------------------------------------- */

/** 底：极暗竖降 + 两条垂银 + 左上角一片呼吸的旧纸 */
@Composable
private fun WorkshopBackdrop() {
    Box(modifier = Modifier.fillMaxSize()) {

        val transition = rememberInfiniteTransition(label = "workshop")
        val breath by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(6800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "workshop-breath",
        )

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val w = maxWidth
            val h = maxHeight

            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Rite.SilverBlueDeep.copy(alpha = 0.34f + breath * 0.10f),
                            Color.Transparent,
                        ),
                        center = androidx.compose.ui.geometry.Offset(size.width * 0.24f, -size.height * 0.05f),
                        radius = size.height * 0.48f,
                    ),
                    radius = size.height * 0.48f,
                    center = androidx.compose.ui.geometry.Offset(size.width * 0.24f, -size.height * 0.05f),
                )

                val xs = listOf(0.16f, 0.84f)
                xs.forEachIndexed { index, fx ->
                    val x = size.width * fx
                    drawLine(
                        brush = Brush.verticalGradient(
                            listOf(
                                Color.Transparent,
                                Rite.SilverLine.copy(alpha = 0.11f + breath * 0.04f),
                                Color.Transparent,
                            )
                        ),
                        start = androidx.compose.ui.geometry.Offset(x, 0f),
                        end = androidx.compose.ui.geometry.Offset(x, size.height * 0.68f),
                        strokeWidth = if (index == 0) 0.9f else 0.6f,
                    )
                }
            }

            Image(
                painter = painterResource(R.drawable.home_bow_back),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .width(96.dp)
                    .offset(x = w * 0.60f, y = h * 0.30f + (breath * 7).dp)
                    .alpha(0.10f)
                    .graphicsLayer { rotationZ = 4f - breath * 5f },
            )
        }
    }
}

/** 两个隔间：施工区 / 文件区，选中项一条压下的银线 */
@Composable
private fun ChamberTabs(tab: Int, fileCount: Int, onSelect: (Int) -> Unit) {
    val labels = listOf("施工区" to "SITE", "文件区" to "FILES")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(22.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        labels.forEachIndexed { index, (label, caption) ->
            val selected = tab == index
            val ink = animateColorAsState(
                targetValue = if (selected) Rite.Silver else Rite.SilverDim.copy(alpha = 0.45f),
                label = "chamberInk$index",
            )
            val ruleWidth = animateDpAsState(
                targetValue = if (selected) 26.dp else 0.dp,
                animationSpec = tween(220),
                label = "chamberRule$index",
            )
            Column(
                modifier = Modifier
                    .clip(SlabShape)
                    .combinedClickable(onClick = { onSelect(index) })
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.Start,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = label,
                        color = ink.value,
                        fontFamily = FontFamily.Serif,
                        fontSize = 12.5.sp,
                        letterSpacing = 2.sp,
                    )
                    if (index == 1 && fileCount > 0) {
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "$fileCount",
                            color = Rite.SilverDim.copy(alpha = 0.5f),
                            fontFamily = FontFamily.Serif,
                            fontSize = 9.sp,
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .width(ruleWidth.value)
                        .height(1.dp)
                        .background(Rite.SilverLine.copy(alpha = 0.75f))
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = caption,
                    color = Rite.SilverDim.copy(alpha = 0.28f),
                    fontFamily = FontFamily.Serif,
                    fontSize = 7.sp,
                    letterSpacing = 1.6.sp,
                )
            }
        }
    }
    SilverRule(modifier = Modifier.padding(horizontal = 18.dp))
}

@Composable
private fun SessionRow(
    session: WorkshopSessionEntity,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(SlabShape)
            .background(if (selected) Rite.SilverBlueDeep.copy(alpha = 0.42f) else Color.Transparent)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(start = 0.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
        // 行标：一段竖银线，选中时更亮
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(24.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            Rite.SilverLine.copy(alpha = if (selected) 0.7f else 0.24f),
                            Color.Transparent,
                        )
                    )
                )
        )
        Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                text = session.title,
                color = if (selected) Rite.Silver else Rite.SilverDim,
                fontFamily = FontFamily.Serif,
                fontSize = 12.5.sp,
                letterSpacing = 0.8.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            Spacer(Modifier.height(2.dp))
                Text(
                text = formatTime(session.updatedAt),
                color = Rite.SilverDim.copy(alpha = 0.38f),
                fontFamily = FontFamily.Serif,
                fontSize = 9.sp,
                letterSpacing = 1.sp,
                )
            }
        Box(
            modifier = Modifier
                .size(30.dp)
                .combinedClickable(onClick = onDelete),
            contentAlignment = Alignment.Center,
        ) {
                RiteGlyph(
                    HugeIcons.Delete01,
                contentDescription = "撕掉这张",
                modifier = Modifier.size(13.dp),
                tint = Rite.SilverDim.copy(alpha = 0.55f),
                )
        }
    }
}

@Composable
private fun ChatArea(
    sessions: List<WorkshopSessionEntity>,
    currentSessionId: String?,
    messages: List<WorkshopMessageEntity>,
    streaming: String,
    sending: Boolean,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onDeleteMessage: (String) -> Unit,
    onSaveMessage: (WorkshopMessageEntity) -> Unit,
    onNewSession: () -> Unit,
) {
    if (currentSessionId == null || sessions.isEmpty()) {
        EmptyHint(
            title = "先开一张施工单",
            body = "每张施工单都是一间独立的屋子：跟机说你要做什么，它按玩具箱的格式交付，成品自动落进文件区。",
            actionText = "开一张",
            onAction = onNewSession,
        )
        return
    }
    if (messages.isEmpty() && !sending) {
        EmptyHint(
            title = "从这里开工",
            body = "直接说要做的东西，比如「做一个番茄钟，能后台计时，深色界面」。机知道文件该怎么摆，不用解释格式。",
        )
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(messages, key = { it.id }) { message ->
            MessageSlab(
                message = message,
                onDelete = { onDeleteMessage(message.id) },
                onSave = { onSaveMessage(message) },
            )
        }
        if (sending && streaming.isNotBlank()) {
            item("streaming") {
                StreamingSlab(text = streaming)
            }
        }
    }
}

/** 正在生成中的那张施工单：和落库后的石片同一副样子，下面挂一行「落笔中」。 */
@Composable
private fun StreamingSlab(text: String) {
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.Start) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .riteEdgeLine(Rite.SilverLine.copy(alpha = 0.20f))
                .padding(horizontal = 13.dp, vertical = 10.dp),
        ) {
            Text(
                text = text,
                color = Rite.SilverDim,
                fontFamily = FontFamily.Serif,
                fontSize = 12.5.sp,
                lineHeight = 20.sp,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(top = 4.dp, start = 4.dp),
        ) {
            DotLoading(size = 5.dp, color = Rite.SilverBlue)
            Text(
                text = "落笔中",
                color = Rite.SilverDim.copy(alpha = 0.45f),
                fontFamily = FontFamily.Serif,
                fontSize = 8.5.sp,
                letterSpacing = 1.6.sp,
            )
        }
    }
}

/** 施工区顶端的实录栏：当前助手 + 模型。点名字换助手，点模型换模型。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AtelierStrip(
    assistants: List<Assistant>,
    assistantId: kotlin.uuid.Uuid?,
    providers: List<me.rerere.ai.provider.ProviderSetting>,
    modelId: kotlin.uuid.Uuid?,
    onSelectAssistant: (Assistant) -> Unit,
    onSelectModel: (me.rerere.ai.provider.Model) -> Unit,
) {
    val assistant = assistants.find { it.id == assistantId } ?: assistants.firstOrNull()
    var showAssistants by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 18.dp, end = 14.dp, top = 4.dp, bottom = 0.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // 当前助手
        Row(
            modifier = Modifier
                .clip(SlabShape)
                .combinedClickable(onClick = { showAssistants = true })
                .padding(vertical = 4.dp, horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            UIAvatar(
                name = assistant?.name.orEmpty(),
                value = assistant?.avatar ?: Avatar.Dummy,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = assistant?.name?.ifBlank { null } ?: "默认助手",
                color = Rite.Silver.copy(alpha = 0.86f),
                fontFamily = FontFamily.Serif,
                fontSize = 11.sp,
                letterSpacing = 1.2.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 110.dp),
            )
        }
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(12.dp)
                .background(Rite.SilverLine.copy(alpha = 0.22f))
        )
        // 当前模型：一枚银件开模型列表，右侧是模型名
        ModelSelector(
            modelId = modelId,
            providers = providers,
            type = ModelType.CHAT,
            onlyIcon = true,
            onSelect = onSelectModel,
        )
        val modelName = modelId?.let { providers.findModelById(it)?.displayName }
        if (!modelName.isNullOrBlank()) {
            Text(
                text = modelName,
                color = Rite.SilverDim.copy(alpha = 0.82f),
                fontFamily = FontFamily.Serif,
                fontSize = 10.5.sp,
                letterSpacing = 1.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 132.dp),
            )
        }
        Spacer(Modifier.weight(1f))
    }

    if (showAssistants) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val scope = rememberCoroutineScope()
        ModalBottomSheet(
            onDismissRequest = { showAssistants = false },
            sheetState = sheetState,
            shape = RiteSheetShape,
            containerColor = Rite.Panel,
            scrimColor = RiteScrim,
            dragHandle = { RiteSheetHandle() },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .padding(bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "换一位来施工",
                    color = Rite.Silver,
                    fontFamily = FontFamily.Serif,
                    fontSize = 13.sp,
                    letterSpacing = 2.4.sp,
                    modifier = Modifier.padding(bottom = 10.dp),
                )
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    items(assistants, key = { it.id.toString() }) { item ->
                        val selected = item.id == assistantId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(SlabShape)
                                .background(if (selected) Rite.SilverBlueDeep.copy(alpha = 0.42f) else Color.Transparent)
                                .combinedClickable(onClick = {
                                    onSelectAssistant(item)
                                    scope.launch {
                                        sheetState.hide()
                                        showAssistants = false
                                    }
                                })
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            UIAvatar(
                                name = item.name,
                                value = item.avatar,
                                modifier = Modifier.size(24.dp),
                            )
                            Text(
                                text = item.name.ifBlank { "默认助手" },
                                color = if (selected) Rite.Silver else Rite.SilverDim,
                                fontFamily = FontFamily.Serif,
                                fontSize = 12.sp,
                                letterSpacing = 1.2.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageSlab(
    message: WorkshopMessageEntity,
    onDelete: () -> Unit,
    onSave: () -> Unit,
) {
    val isUser = message.role == "user"
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(if (isUser) 0.84f else 1f)
                .riteEdgeLine(if (isUser) Rite.SilverBlue.copy(alpha = 0.30f) else Rite.SilverLine.copy(alpha = 0.20f))
                .padding(horizontal = 13.dp, vertical = 10.dp),
        ) {
            Text(
                text = message.content,
                color = if (isUser) Rite.Silver else Rite.SilverDim,
                fontFamily = FontFamily.Serif,
                fontSize = 12.5.sp,
                lineHeight = 20.sp,
            )
            // 右上角一小段银线，像账页的眉
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .width(8.dp)
                    .height(0.8.dp)
                    .background(Rite.SilverLine.copy(alpha = 0.22f)),
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(top = 2.dp),
        ) {
            Text(
                text = formatTime(message.createdAt),
                color = Rite.SilverDim.copy(alpha = 0.32f),
                fontFamily = FontFamily.Serif,
                fontSize = 8.5.sp,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            if (!isUser) {
                RiteTextKey(
                    "存入文件区",
                    icon = HugeIcons.FloppyDisk,
                    onClick = onSave,
                )
                }
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .combinedClickable(onClick = onDelete),
                contentAlignment = Alignment.Center,
            ) {
                RiteGlyph(
                    HugeIcons.Delete01,
                    contentDescription = "删掉这条",
                    modifier = Modifier.size(12.dp),
                    tint = Rite.SilverDim.copy(alpha = 0.4f),
                )
            }
        }
    }
}

@Composable
private fun FileArea(
    files: List<File>,
    sessionId: String?,
    onImport: (File) -> Unit,
    onDelete: (File) -> Unit,
    onOpen: (File) -> Unit,
    onRefresh: () -> Unit,
) {
    if (sessionId == null) {
        EmptyHint(
            title = "还没有施工单",
            body = "文件挂在施工单下面，先去施工区开一张。",
        )
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item("ledger") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${files.size} 件成品",
                    color = Rite.SilverDim,
                    fontFamily = FontFamily.Serif,
                    fontSize = 11.sp,
                    letterSpacing = 1.6.sp,
                    modifier = Modifier.weight(1f),
                )
                RiteTextKey(text = "重新点账", onClick = onRefresh)
            }
        }
        if (files.isEmpty()) {
            item("empty") {
                Text(
                    text = "文件区还是空的。机回复后点「存入文件区」，带路径的代码块会按目录结构落进来。",
                    color = Rite.SilverDim.copy(alpha = 0.45f),
                    fontFamily = FontFamily.Serif,
                    fontSize = 11.sp,
                    lineHeight = 18.sp,
                )
            }
        }
        items(files, key = { it.absolutePath }) { file ->
            val relative = file.absolutePath.substringAfter("/workshop/$sessionId/", file.name)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .riteEdgeLine(Rite.SilverLine.copy(alpha = 0.18f))
                    .padding(start = 0.dp, end = 6.dp, top = 10.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(24.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Rite.SilverLine.copy(alpha = 0.4f), Color.Transparent)
                            )
                        )
                )
                Spacer(Modifier.width(11.dp))
                        RiteGlyph(
                            HugeIcons.Folder01,
                            null,
                    modifier = Modifier.size(14.dp),
                    tint = Rite.SilverDim.copy(alpha = 0.7f),
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                        .padding(start = 9.dp),
                        ) {
                            Text(
                        text = relative,
                        color = Rite.Silver,
                        fontFamily = FontFamily.Serif,
                        fontSize = 12.sp,
                        letterSpacing = 0.4.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                    Spacer(Modifier.height(2.dp))
                            Text(
                        text = formatSize(file.length()),
                        color = Rite.SilverDim.copy(alpha = 0.4f),
                        fontFamily = FontFamily.Serif,
                        fontSize = 9.sp,
                        letterSpacing = 1.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        RiteTextKey(
                            "导入玩具箱",
                            icon = HugeIcons.FileImport,
                            onClick = { onImport(file) },
                        )
                        RiteTextKey(
                            "打开",
                            icon = HugeIcons.Download01,
                            onClick = { onOpen(file) },
                            )
                        }
                    }
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .combinedClickable(onClick = { onDelete(file) }),
                    contentAlignment = Alignment.Center,
                    ) {
                            RiteGlyph(
                                HugeIcons.Delete01,
                        contentDescription = "删掉这个文件",
                        modifier = Modifier.size(12.dp),
                        tint = Rite.SilverDim.copy(alpha = 0.45f),
                            )
                }
            }
        }
    }
}

@Composable
private fun InputBar(
    value: String,
    onValueChange: (String) -> Unit,
    attachments: List<File>,
    onPickImage: () -> Unit,
    onPickFile: () -> Unit,
    onRemoveAttachment: (File) -> Unit,
    sending: Boolean,
    enabled: Boolean,
    onSend: () -> Unit,
    onStop: () -> Unit = {},
) {
    val canSend = enabled && !sending && (value.isNotBlank() || attachments.isNotEmpty())
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0A0B0F))
            .imePadding(),
    ) {
        // 上缘一线
        Box(
            modifier = Modifier
                .fillMaxWidth()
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 12.dp),
        ) {
            if (attachments.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    attachments.forEach { file ->
                        Row(
                            modifier = Modifier
                                .riteEdgeLine(Rite.SilverLine.copy(alpha = 0.18f)),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                                Text(
                                text = file.name,
                                color = Rite.SilverDim,
                                fontFamily = FontFamily.Serif,
                                fontSize = 10.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                    .padding(start = 9.dp)
                                    .widthIn(max = 140.dp),
                                )
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .combinedClickable(onClick = { onRemoveAttachment(file) }),
                                contentAlignment = Alignment.Center,
                                ) {
                                    RiteGlyph(
                                        HugeIcons.Delete01,
                                        contentDescription = "移除",
                                    modifier = Modifier.size(11.dp),
                                    tint = Rite.SilverDim.copy(alpha = 0.5f),
                                    )
                            }
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    RiteSquareKey(
                        icon = HugeIcons.Image02,
                    onClick = onPickImage,
                    enabled = enabled && !sending,
                    )
                    RiteSquareKey(
                        icon = HugeIcons.File02,
                    onClick = onPickFile,
                    enabled = enabled && !sending,
                    )
                }
                // 输入：无外框，底下一道银线收口
                Column(modifier = Modifier.weight(1f)) {
                    BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    enabled = enabled && !sending,
                    maxLines = 5,
                        textStyle = androidx.compose.ui.text.TextStyle(
                            color = Rite.Silver,
                            fontFamily = FontFamily.Serif,
                            fontSize = 13.sp,
                            lineHeight = 21.sp,
                        ),
                        cursorBrush = SolidColor(Rite.SilverBlue),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 26.dp),
                        decorationBox = { inner ->
                            Box {
                                if (value.isEmpty()) {
                                    Text(
                                        text = if (enabled) "说清楚要做什么就行" else "先开一张施工单",
                                        color = Rite.SilverDim.copy(alpha = 0.35f),
                                        fontFamily = FontFamily.Serif,
                                        fontSize = 13.sp,
                )
                                }
                                inner()
                            }
                        },
                        )
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(0.8.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Rite.SilverLine.copy(alpha = 0.40f),
                                        Rite.SilverLine.copy(alpha = 0.06f),
                                    )
                                )
                            )
                    )
                }
                SendKey(canSend = canSend, sending = sending, onSend = onSend, onStop = onStop)
                    }
                }
            }
}

/** 寄出键：沉默待发，有字时银线呼吸 */
@Composable
private fun SendKey(canSend: Boolean, sending: Boolean, onSend: () -> Unit, onStop: () -> Unit = {}) {
    val transition = rememberInfiniteTransition(label = "send")
    val glow by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600), RepeatMode.Reverse),
        label = "send-glow",
    )
    // 不铺石板、不描边：寄出是一枚压在施工单页脚的银印，
    // 只有能寄的时候它才透出一点呼吸的光。
    Box(
        modifier = Modifier
            .size(42.dp)
            .combinedClickable(enabled = canSend || sending, onClick = { if (sending) onStop() else onSend() }),
        contentAlignment = Alignment.Center,
    ) {
        if (canSend && !sending) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                Rite.SilverBlue.copy(alpha = 0.10f * glow),
                                Color.Transparent,
                            )
                        )
                    )
            )
        }
        if (sending) {
            DotLoading(size = 6.dp, color = Rite.SilverBlue)
        } else {
            RiteGlyph(
                HugeIcons.ArrowUp01,
                contentDescription = "寄出",
                modifier = Modifier.size(17.dp),
                tint = if (canSend) Rite.Silver else Rite.SilverDim.copy(alpha = 0.35f),
            )
        }
    }
}

@Composable
private fun EmptyHint(
    title: String,
    body: String,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .fillMaxHeight()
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
                        listOf(Color.Transparent, Rite.SilverLine.copy(alpha = 0.35f))
                    )
                )
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = title,
            color = Rite.SilverDim,
            fontFamily = FontFamily.Serif,
            fontSize = 13.sp,
            letterSpacing = 2.5.sp,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = body,
            color = Rite.SilverDim.copy(alpha = 0.42f),
            fontFamily = FontFamily.Serif,
            fontSize = 11.sp,
            lineHeight = 19.sp,
        )
        if (actionText != null && onAction != null) {
            Spacer(Modifier.height(18.dp))
            RiteTextKey(text = actionText, onClick = onAction)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PromptPackDialog(
    packs: List<WorkshopPromptPack>,
    selected: Set<String>,
    onToggle: (String) -> Unit,
    onAddToInput: () -> Unit,
    onNew: () -> Unit,
    onDelete: (WorkshopPromptPack) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Rite.Float,
        shape = SlabShape,
        title = { RiteDialogTitle("施工话术") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = "可以多选，点「加到输入框」拼在一起，再补上你这次具体要改什么。",
                    color = Rite.SilverDim.copy(alpha = 0.6f),
                    fontFamily = FontFamily.Serif,
                    fontSize = 11.sp,
                    lineHeight = 18.sp,
                )
                Spacer(Modifier.height(10.dp))
                packs.forEach { pack ->
                    val checked = pack.id in selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RiteCheck(
                            checked = checked,
                            onClick = { onToggle(pack.id) },
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = pack.title.ifBlank { "没名字的话术" },
                                color = if (checked) Rite.Silver else Rite.SilverDim,
                                fontFamily = FontFamily.Serif,
                                fontSize = 12.sp,
                                letterSpacing = 0.6.sp,
                            )
                            Text(
                                text = pack.content.replace("\n", " ").take(56) + "…",
                                color = Rite.SilverDim.copy(alpha = 0.42f),
                                fontFamily = FontFamily.Serif,
                                fontSize = 10.sp,
                                lineHeight = 16.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (!pack.builtin) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .combinedClickable(onClick = { onDelete(pack) }),
                                contentAlignment = Alignment.Center,
                            ) {
                                RiteGlyph(
                                    HugeIcons.Delete01,
                                    contentDescription = "删掉这包",
                                    modifier = Modifier.size(12.dp),
                                    tint = Rite.SilverDim.copy(alpha = 0.5f),
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                RiteTextKey(
                    "新写一包",
                    icon = HugeIcons.Add01,
                    onClick = onNew,
                    )
            }
        },
        confirmButton = {
            GhostKeyContent(onClick = onAddToInput, enabled = selected.isNotEmpty()) {
                RiteDialogConfirm(
                    text = if (selected.isEmpty()) "加到输入框" else "加到输入框（${selected.size}）",
                    color = if (selected.isEmpty()) Rite.SilverDim.copy(alpha = 0.4f) else Rite.Silver,
                )
            }
        },
        dismissButton = {
            GhostKeyContent(onClick = onDismiss) {
                RiteDialogDismiss("收起") 
            }
        },
    )
}

@Composable
private fun NewPromptPackDialog(
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Rite.Float,
        shape = SlabShape,
        title = { RiteDialogTitle("新写一包话术") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                RiteUnderlineField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = "名字，比如「改记忆模块」",
                )
                RiteUnderlineField(
                    value = content,
                    onValueChange = { content = it },
                    placeholder = "整段施工指令，越具体越好",
                    minLines = 5,
                    maxLines = 9,
                )
            }
        },
        confirmButton = {
            GhostKeyContent(onClick = { onSave(title, content) }, enabled = title.isNotBlank() && content.isNotBlank()) {
                RiteDialogConfirm(
                    "存下",
                    color = if (title.isNotBlank() && content.isNotBlank()) Rite.Silver
                    else Rite.SilverDim.copy(alpha = 0.4f),
                )
            }
        },
        dismissButton = {
            GhostKeyContent(onClick = onDismiss) {
                RiteDialogDismiss("算了") 
            }
        },
    )
}

/* --------------------------------- 银件 ----------------------------------- */

/** 全线：渐隐的横银线 */
@Composable
private fun SilverRule(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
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

/** 银印：一枚没有底面也没有框的记号，压在施工单的页角上 */
@Composable
private fun RiteSquareKey(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    enabled: Boolean = true,
    description: String? = null,
) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .combinedClickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        RiteGlyph(
            icon,
            contentDescription = description,
            size = 14.dp,
            tint = (if (enabled) Rite.SilverDim else Rite.SilverDim.copy(alpha = 0.3f)),
        )
    }
}

/** 文字小键：图标 + 银字，无框 */
@Composable
private fun RiteTextKey(
    text: String,
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    Row(
        modifier = Modifier
            .clip(SlabShape)
            .combinedClickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            RiteGlyph(
                icon,
                contentDescription = null,
                modifier = Modifier.size(11.dp),
                tint = Rite.SilverDim.copy(alpha = 0.65f),
            )
            Spacer(Modifier.width(4.dp))
        }
        Text(
            text = text,
            color = Rite.SilverDim.copy(alpha = 0.75f),
            fontFamily = FontFamily.Serif,
            fontSize = 10.sp,
            letterSpacing = 1.2.sp,
        )
    }
}

/** 银线勾选钤 */
@Composable
private fun RiteCheck(checked: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(15.dp)
            .clip(SlabShape)
            .background(if (checked) Rite.SilverBlueDeep else Color.Transparent)
            .combinedClickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .background(Rite.Silver, RoundedCornerShape(1.dp))
            )
        }
    }
}

/** 对话框标题：衬线银字 */
@Composable
private fun RiteDialogTitle(text: String) {
    Text(
        text = text,
        color = Rite.Silver,
        fontFamily = FontFamily.Serif,
        fontSize = 15.sp,
        letterSpacing = 2.sp,
    )
}

@Composable
private fun RiteDialogConfirm(text: String, color: Color) {
    Text(
        text = text,
        color = color,
        fontFamily = FontFamily.Serif,
        fontSize = 13.sp,
        letterSpacing = 1.4.sp,
    )
}

@Composable
private fun RiteDialogDismiss(text: String) {
    Text(
        text = text,
        color = Rite.SilverDim.copy(alpha = 0.7f),
        fontFamily = FontFamily.Serif,
        fontSize = 13.sp,
        letterSpacing = 1.2.sp,
    )
}

/** 下划线输入：只有一道渐隐的底银线 */
@Composable
private fun RiteUnderlineField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    minLines: Int = 1,
    maxLines: Int = 1,
) {
    Column {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            maxLines = maxLines,
            minLines = minLines,
            textStyle = androidx.compose.ui.text.TextStyle(
                color = Rite.Silver,
                fontFamily = FontFamily.Serif,
                fontSize = 13.sp,
                lineHeight = 20.sp,
            ),
            cursorBrush = SolidColor(Rite.SilverBlue),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            color = Rite.SilverDim.copy(alpha = 0.35f),
                            fontFamily = FontFamily.Serif,
                            fontSize = 13.sp,
                        )
                    }
                    inner()
                }
            },
        )
        Spacer(Modifier.height(5.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.8.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Rite.SilverLine.copy(alpha = 0.45f),
                            Rite.SilverLine.copy(alpha = 0.07f),
                        )
                    )
                )
        )
    }
}

private fun formatTime(time: Long): String =
    SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(time))

private fun formatSize(bytes: Long): String = when {
    bytes >= 1024 * 1024 -> String.format(Locale.US, "%.1f MB", bytes / 1024f / 1024f)
    bytes >= 1024 -> "${bytes / 1024} KB"
    else -> "$bytes B"
}

private fun openFile(context: Context, file: File) {
    runCatching {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val mime = MimeTypeMap.getSingleton()
            .getMimeTypeFromExtension(file.extension.lowercase())
            ?: "*/*"
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
