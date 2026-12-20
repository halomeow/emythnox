/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.pages.chat

import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.layout.width
import dev.emyth.app.ui.components.rite.RiteSeal
import android.net.Uri
import android.content.Context
import android.graphics.BitmapFactory
import android.content.ContentResolver
import android.graphics.Bitmap
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isFinite
import coil3.BitmapImage
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import dev.emyth.app.ui.components.message.LiveBubbleBlurContext
import dev.emyth.app.ui.components.message.LocalLiveBubbleBlur
import dev.emyth.app.data.datastore.DisplayMaterialMode
import dev.emyth.app.ui.theme.LocalLiquidGlassBackdrop
import dev.emyth.app.ui.theme.LocalMaterialMode
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.adaptive.currentWindowDpSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.CompositionLocalProvider
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.Alignment
import dev.emyth.app.ui.components.ui.toComposeColor
import kotlinx.coroutines.delay
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dokar.sonner.ToastType
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import me.rerere.ai.provider.Model
import me.rerere.ai.ui.UIMessagePart
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.Cancel01
import me.rerere.hugeicons.stroke.LeftToRightListBullet
import me.rerere.hugeicons.stroke.Menu03
import me.rerere.hugeicons.stroke.MessageAdd01
import me.rerere.hugeicons.stroke.Voice
import dev.emyth.app.R
import dev.emyth.app.Screen
import dev.emyth.app.data.datastore.Settings
import dev.emyth.app.data.datastore.getAssistantById
import dev.emyth.app.data.datastore.findProvider
import dev.emyth.app.data.datastore.getCurrentAssistant
import dev.emyth.app.data.datastore.getCurrentChatModel
import dev.emyth.app.data.files.FilesManager
import dev.emyth.app.data.model.Conversation
import dev.emyth.app.service.ChatError
import dev.emyth.app.service.VoiceCallService
import dev.emyth.app.ui.components.ai.ChatInput
import dev.emyth.app.ui.context.LocalNavController
import dev.emyth.app.ui.context.LocalToaster
import dev.emyth.app.ui.context.Navigator
import dev.emyth.app.ui.hooks.ChatInputState
import dev.emyth.app.ui.hooks.EditStateContent
import dev.emyth.app.ui.hooks.useEditState
import dev.emyth.app.utils.base64Decode
import dev.emyth.app.utils.navigateToChatPage
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import org.koin.core.parameter.parametersOf
import kotlin.uuid.Uuid
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontFamily
import dev.emyth.app.ui.theme.Rite
import dev.emyth.app.ui.theme.RiteCtl
import dev.emyth.app.ui.theme.RitePanelShape
import androidx.compose.foundation.shape.RoundedCornerShape
import dev.emyth.app.ui.theme.CustomColors
import dev.emyth.app.ui.components.rite.GhostKey
import dev.emyth.app.ui.components.rite.RiteGlyph

private const val CHAT_BACKGROUND_MAX_DIM = 1440

private suspend fun decodeChatBackgroundBitmap(
    context: Context,
    model: String,
): ImageBitmap? = withContext(Dispatchers.IO) {
    val uri = runCatching { Uri.parse(model) }.getOrNull()
    val bitmap = when {
        model.startsWith("/") -> {
            decodeFileSampled(model)
        }

        uri?.scheme == ContentResolver.SCHEME_CONTENT ||
            uri?.scheme == ContentResolver.SCHEME_ANDROID_RESOURCE -> {
            context.contentResolver.openInputStream(uri)?.use { input ->
                decodeStreamSampled(input)
            }
        }

        uri?.scheme == ContentResolver.SCHEME_FILE -> {
            context.contentResolver.openInputStream(uri)?.use { input ->
                decodeStreamSampled(input)
            } ?: uri.path?.let(::decodeFileSampled)
        }

        uri?.scheme == "http" || uri?.scheme == "https" -> {
            loadChatBackgroundViaCoil(context, model)
        }

        else -> {
            decodeFileSampled(model)
                ?: uri?.let {
                    runCatching {
                        context.contentResolver.openInputStream(it)?.use(::decodeStreamSampled)
                    }.getOrNull()
                }
        }
    }
    bitmap?.asImageBitmap()
}

private fun decodeFileSampled(path: String, maxDim: Int = CHAT_BACKGROUND_MAX_DIM): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    val opts = BitmapFactory.Options().apply {
        inSampleSize = computeSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
    }
    return BitmapFactory.decodeFile(path, opts)
}

private fun decodeStreamSampled(input: java.io.InputStream, maxDim: Int = CHAT_BACKGROUND_MAX_DIM): Bitmap? {
    val bytes = readAllBytes(input)
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    val opts = BitmapFactory.Options().apply {
        inSampleSize = computeSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
    }
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
}

private fun readAllBytes(input: java.io.InputStream): ByteArray {
    val out = java.io.ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    var n = input.read(buffer)
    while (n != -1) {
        out.write(buffer, 0, n)
        n = input.read(buffer)
    }
    return out.toByteArray()
}

private fun computeSampleSize(width: Int, height: Int, maxDim: Int): Int {
    var sample = 1
    var w = width
    var h = height
    while (w / 2 >= maxDim || h / 2 >= maxDim) {
        sample *= 2
        w /= 2
        h /= 2
    }
    return sample
}

/**
 * 使用项目现有 Coil 3 ImageLoader 加载同一 model（与 Coil 显示背景使用同一套 fetcher/缓存）。
 * 调用方已处于 Dispatchers.IO，Coil 内部网络/解码不会阻塞主线程。
 */
private suspend fun loadChatBackgroundViaCoil(context: Context, model: String): Bitmap? {
    val loader = SingletonImageLoader.get(context)
    val request = ImageRequest.Builder(context)
        .data(model)
        .size(CHAT_BACKGROUND_MAX_DIM, CHAT_BACKGROUND_MAX_DIM)
        // 硬件位图无法被 asImageBitmap/RenderEffect 采样，关闭硬件加速以保证可读
        .allowHardware(false)
        .build()
    val result = loader.execute(request)
    return (result.image as? BitmapImage)?.bitmap
}

@Composable
fun ChatPage(id: Uuid, text: String?, files: List<Uri>, nodeId: Uuid? = null, autoStartVoice: Boolean = false) {
    val vm: ChatVM = koinViewModel(
        parameters = {
            parametersOf(id.toString())
        }
    )
    val filesManager: FilesManager = koinInject()
    val navController = LocalNavController.current
    val scope = rememberCoroutineScope()

    val setting by vm.settings.collectAsStateWithLifecycle()
    val conversation by vm.conversation.collectAsStateWithLifecycle()
    val loadingJob by vm.conversationJob.collectAsStateWithLifecycle()
    val processingStatus by vm.processingStatus.collectAsStateWithLifecycle()
    val currentChatModel by vm.currentChatModel.collectAsStateWithLifecycle()
    val enableWebSearch by vm.enableWebSearch.collectAsStateWithLifecycle()
    val errors by vm.errors.collectAsStateWithLifecycle()

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val softwareKeyboardController = LocalSoftwareKeyboardController.current

    // Handle back press when drawer is open
    BackHandler(enabled = drawerState.isOpen) {
        scope.launch {
            drawerState.close()
        }
    }

    // Hide keyboard when drawer is open
    LaunchedEffect(drawerState.isOpen) {
        if (drawerState.isOpen) {
            softwareKeyboardController?.hide()
        }
    }

    val windowAdaptiveInfo = currentWindowDpSize()
    val isBigScreen =
        windowAdaptiveInfo.width > windowAdaptiveInfo.height && windowAdaptiveInfo.width >= 1100.dp

    val inputState = vm.inputState

    // 初始化输入状态（处理传入的 files 和 text 参数）
    LaunchedEffect(files, text) {
        if (files.isNotEmpty()) {
            val localFiles = filesManager.createChatFilesByContents(files)
            val contentTypes = files.mapNotNull { file ->
                filesManager.getFileMimeType(file)
            }
            val parts = buildList {
                localFiles.forEachIndexed { index, file ->
                    val type = contentTypes.getOrNull(index)
                    if (type?.startsWith("image/") == true) {
                        add(UIMessagePart.Image(url = file.toString()))
                    } else if (type?.startsWith("video/") == true) {
                        add(UIMessagePart.Video(url = file.toString()))
                    } else if (type?.startsWith("audio/") == true) {
                        add(UIMessagePart.Audio(url = file.toString()))
                    }
                }
            }
            inputState.messageContent = parts
        }
        text?.base64Decode()?.let { decodedText ->
            if (decodedText.isNotEmpty()) {
                inputState.setMessageText(decodedText)
            }
        }
    }

    val chatListState = rememberLazyListState()
    LaunchedEffect(nodeId, conversation.messageNodes.size) {
        if (!vm.chatListInitialized && conversation.messageNodes.isNotEmpty()) {
            if (nodeId != null) {
                val index = conversation.messageNodes.indexOfFirst { it.id == nodeId }
                if (index >= 0) {
                    chatListState.scrollToItem(index)
                }
            } else {
                chatListState.requestScrollToItem(conversation.currentMessages.size + 5)
            }
            vm.chatListInitialized = true
        }
    }

    when {
        isBigScreen -> {
            PermanentNavigationDrawer(
                drawerContent = {
                    ChatDrawerContent(
                        navController = navController,
                        current = conversation,
                        vm = vm,
                        settings = setting
                    )
                }
            ) {
                ChatPageContent(
                    inputState = inputState,
                    loadingJob = loadingJob,
                    processingStatus = processingStatus,
                    setting = setting,
                    conversation = conversation,
                    drawerState = drawerState,
                    navController = navController,
                    vm = vm,
                    chatListState = chatListState,
                    enableWebSearch = enableWebSearch,
                    currentChatModel = currentChatModel,
                    bigScreen = true,
                    autoStartVoice = autoStartVoice,
                    errors = errors,
                    onDismissError = { vm.dismissError(it) },
                    onClearAllErrors = { vm.clearAllErrors() },
                    nodeId = nodeId,
                )
            }
        }

        else -> {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ChatDrawerContent(
                        navController = navController,
                        current = conversation,
                        vm = vm,
                        settings = setting
                    )
                }
            ) {
                ChatPageContent(
                    inputState = inputState,
                    loadingJob = loadingJob,
                    processingStatus = processingStatus,
                    setting = setting,
                    conversation = conversation,
                    drawerState = drawerState,
                    navController = navController,
                    vm = vm,
                    chatListState = chatListState,
                    enableWebSearch = enableWebSearch,
                    currentChatModel = currentChatModel,
                    bigScreen = false,
                    autoStartVoice = autoStartVoice,
                    errors = errors,
                    onDismissError = { vm.dismissError(it) },
                    onClearAllErrors = { vm.clearAllErrors() },
                    nodeId = nodeId,
                )
            }
            BackHandler(drawerState.isOpen) {
                scope.launch { drawerState.close() }
            }
        }
    }
}

@Composable
private fun ChatPageContent(
    inputState: ChatInputState,
    loadingJob: Job?,
    processingStatus: String? = null,
    setting: Settings,
    bigScreen: Boolean,
    conversation: Conversation,
    drawerState: DrawerState,
    navController: Navigator,
    vm: ChatVM,
    chatListState: LazyListState,
    enableWebSearch: Boolean,
    currentChatModel: Model?,
    autoStartVoice: Boolean = false,
    errors: List<ChatError>,
    onDismissError: (Uuid) -> Unit,
    onClearAllErrors: () -> Unit,
    nodeId: Uuid? = null,
) {
    val scope = rememberCoroutineScope()
    val toaster = LocalToaster.current
    var previewMode by rememberSaveable { mutableStateOf(false) }
    val hazeState = rememberHazeState()

    // ===== 普通聊天气泡实时背景模糊 =====
    val actualMaterialMode = LocalMaterialMode.current
    val enableLiveBubbleBlur =
        setting.displaySetting.interfaceRealtimeRendering &&
            setting.displaySetting.chatBubbleRealtimeBlur &&
            actualMaterialMode == DisplayMaterialMode.GLASS &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val chatBackgroundPainter = rememberChatBackgroundPainter(setting)
    val chatBackgroundVisuals = rememberChatBackgroundVisuals(setting)
    val bubbleBlurBackgroundModel = rememberChatBackgroundModel(setting)
    val bubbleBlurContext = LocalContext.current.applicationContext
    var bubbleBlurBackgroundBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(bubbleBlurBackgroundModel) {
        if (bubbleBlurBackgroundModel != null) {
            bubbleBlurBackgroundBitmap = runCatching {
                decodeChatBackgroundBitmap(bubbleBlurContext, bubbleBlurBackgroundModel)
            }.getOrNull()
        } else {
            bubbleBlurBackgroundBitmap = null
        }
    }
    var bubbleBlurBackgroundOrigin by remember { mutableStateOf(Offset.Unspecified) }
    var bubbleBlurBackgroundSize by remember { mutableStateOf(Size.Unspecified) }
    val bubbleBlurRadiusPx = with(LocalDensity.current) { 5.dp.toPx() }
    val liquidGlassBackdrop = rememberLayerBackdrop()

    TTSAutoPlay(vm = vm, setting = setting, conversation = conversation)

    Surface(
        // 不铺实色：全站衬纸在 RouteActivity 底下，这一层必须透明它才透得上来
        color = Color.Transparent,
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coordinates ->
                    val pos = coordinates.positionInWindow()
                    if (pos.isFinite && coordinates.size.width > 0 && coordinates.size.height > 0) {
                        bubbleBlurBackgroundOrigin = pos
                        bubbleBlurBackgroundSize = Size(
                            coordinates.size.width.toFloat(),
                            coordinates.size.height.toFloat(),
                        )
                    }
                }
                .layerBackdrop(liquidGlassBackdrop)
        ) {
            CompositionLocalProvider(
                LocalLiquidGlassBackdrop provides liquidGlassBackdrop,
                LocalLiveBubbleBlur provides LiveBubbleBlurContext(
                    imageBitmap = if (enableLiveBubbleBlur) bubbleBlurBackgroundBitmap else null,
                    backgroundOriginInWindow = bubbleBlurBackgroundOrigin,
                    backgroundSizePx = bubbleBlurBackgroundSize,
                    baseColor = chatBackgroundVisuals.baseColor,
                    imageAlpha = chatBackgroundVisuals.imageAlpha,
                    gradientTopAlpha = chatBackgroundVisuals.gradientTopAlpha,
                    gradientBottomAlpha = chatBackgroundVisuals.gradientBottomAlpha,
                    enabled = enableLiveBubbleBlur,
                    radiusPx = bubbleBlurRadiusPx,
                )
            ) {
                AssistantBackground(setting = setting, backgroundPainter = chatBackgroundPainter)
        Scaffold(
            topBar = {
                TopBar(
                    navController = navController,
                    settings = setting,
                    conversation = conversation,
                    bigScreen = bigScreen,
                    drawerState = drawerState,
                    previewMode = previewMode,
                    onNewChat = {
                        navigateToChatPage(navController)
                    },
                    onClickMenu = {
                        previewMode = !previewMode
                    },
                    onUpdateTitle = {
                        vm.updateTitle(it)
                    },
                    onVoiceCall = {
                        val activeId = VoiceCallService.activeConversationId.value
                        when {
                            activeId == null -> navController.navigate(
                                Screen.Calling(conversation.id.toString())
                            )
                            activeId == conversation.id.toString() -> navController.navigate(
                                Screen.VoiceCall(conversation.id.toString())
                            )
                            else -> {
                                toaster.show("当前有通话进行中，请先挂断", type = ToastType.Warning)
                            }
                        }
                    },
                )
            },
            bottomBar = {
                val lockChat = setting.lockChatSetting
                var lockRemaining by remember(lockChat.lockedUntilMillis) {
                    mutableStateOf(lockChat.lockedUntilMillis - System.currentTimeMillis())
                }
                if (lockRemaining > 0) {
                    LaunchedEffect(lockChat.lockedUntilMillis) {
                        while (lockRemaining > 0) {
                            delay(1000)
                            lockRemaining = lockChat.lockedUntilMillis - System.currentTimeMillis()
                        }
                    }
                    LockChatBar(
                        remaining = lockRemaining,
                        message = lockChat.lockMessage,
                        backgroundColor = lockChat.lockBackgroundColor,
                        onRequestUnlock = {
                            vm.handleMessageSend(listOf(UIMessagePart.Text("我申请解除锁定")))
                        }
                    )
                } else {
                    ChatInput(
                    state = inputState,
                    loading = loadingJob != null,
                    settings = setting,
                    conversation = conversation,
                    mcpManager = vm.mcpManager,
                    hazeState = hazeState,
                    autoStartVoice = autoStartVoice,
                    onCancelClick = {
                        vm.stopGeneration()
                    },
                    enableSearch = enableWebSearch,
                    onToggleSearch = {
                        vm.updateSettings(setting.copy(enableWebSearch = !enableWebSearch))
                    },
                    onSendClick = {
                        if (currentChatModel == null) {
                            toaster.show("请先选择模型", type = ToastType.Error)
                            return@ChatInput
                        }
                        if (inputState.isEditing()) {
                            vm.handleMessageEdit(
                                parts = inputState.getContents(),
                                messageId = inputState.editingMessage!!,
                            )
                        } else {
                            vm.handleMessageSend(inputState.getContents())
                            scope.launch {
                                chatListState.requestScrollToItem(conversation.currentMessages.size + 5)
                            }
                        }
                        inputState.clearInput()
                    },
                    onVoiceMessage = { url, duration, transcript ->
                        if (currentChatModel == null) {
                            toaster.show("请先选择模型", type = ToastType.Error)
                            return@ChatInput
                        }
                        vm.handleMessageSend(
                            listOf(
                                UIMessagePart.VoiceMessage(
                                    url = url,
                                    duration = duration,
                                    transcript = transcript,
                                )
                            )
                        )
                        scope.launch {
                            chatListState.requestScrollToItem(conversation.currentMessages.size + 5)
                        }
                    },
                    onLongSendClick = {
                        if (inputState.isEditing()) {
                            vm.handleMessageEdit(
                                parts = inputState.getContents(),
                                messageId = inputState.editingMessage!!,
                            )
                        } else {
                            vm.handleMessageSend(content = inputState.getContents(), answer = false)
                            scope.launch {
                                chatListState.requestScrollToItem(conversation.currentMessages.size + 5)
                            }
                        }
                        inputState.clearInput()
                    },
                    onUpdateChatModel = {
                        vm.setChatModel(assistant = setting.getCurrentAssistant(), model = it)
                    },
                    onUpdateAssistant = {
                        vm.updateSettings(
                            setting.copy(
                                assistants = setting.assistants.map { assistant ->
                                    if (assistant.id == it.id) {
                                        it
                                    } else {
                                        assistant
                                    }
                                }
                            )
                        )
                    },
                    onUpdateSearchService = { index ->
                        vm.updateSettings(
                            setting.copy(
                                searchServiceSelected = index
                            )
                        )
                    },
                    onCompressContext = { additionalPrompt, targetTokens, keepRecentMessages, saveToMemory ->
                        vm.handleCompressContext(additionalPrompt, targetTokens, keepRecentMessages, saveToMemory)
                    },
                    )
                }
            },
            containerColor = Color.Transparent,
        ) { innerPadding ->
            ChatList(
                innerPadding = innerPadding,
                conversation = conversation,
                state = chatListState,
                loading = loadingJob != null,
                processingStatus = processingStatus,
                previewMode = previewMode,
                settings = setting,
                hazeState = hazeState,
                errors = errors,
                onDismissError = onDismissError,
                onClearAllErrors = onClearAllErrors,
                onRegenerate = {
                    vm.regenerateAtMessage(it)
                },
                onEdit = {
                    inputState.editingMessage = it.id
                    inputState.setContents(it.parts)
                },
                onForkMessage = {
                    scope.launch {
                        val fork = vm.forkMessage(message = it)
                        navigateToChatPage(navController, chatId = fork.id)
                    }
                },
                onDelete = {
                    if (loadingJob != null) {
                        vm.showDeleteBlockedWhileGeneratingError()
                    } else {
                        vm.deleteMessage(it)
                    }
                },
                onRecall = {
                    vm.recallMessage(it)
                },
                onUpdateMessage = { newNode ->
                    vm.updateConversation(
                        conversation.copy(
                            messageNodes = conversation.messageNodes.map { node ->
                                if (node.id == newNode.id) {
                                    newNode
                                } else {
                                    node
                                }
                            }
                        ))
                    vm.saveConversationAsync()
                },
                onClickSuggestion = { suggestion ->
                    inputState.editingMessage = null
                    inputState.setMessageText(suggestion)
                },
                onTranslate = { message, locale ->
                    vm.translateMessage(message, locale)
                },
                onClearTranslation = { message ->
                    vm.clearTranslationField(message.id)
                },
                onClearThinking = { message ->
                    vm.clearMessageThinking(message)
                },
                onClearToolRecords = { message ->
                    vm.clearMessageToolRecords(message)
                },
                onJumpToMessage = { index ->
                    previewMode = false
                    scope.launch {
                        chatListState.animateScrollToItem(index)
                    }
                },
                onToolApproval = { toolCallId, approved, reason ->
                    vm.handleToolApproval(toolCallId, approved, reason)
                },
                onToolAnswer = { toolCallId, answer ->
                    vm.handleToolAnswer(toolCallId, answer)
                },
                onToggleFavorite = { node ->
                    vm.toggleMessageFavorite(node)
                },
                onConversationSystemPromptChange = { newPrompt ->
                    vm.updateConversation(conversation.copy(customSystemPrompt = newPrompt))
                    vm.saveConversationAsync()
                },
                onQuote = { text ->
                    inputState.setQuote(text)
                },
                focusNodeId = nodeId,
            )
        }
    }
            }
        }
}

@Composable
private fun TopBar(
    navController: Navigator,
    settings: Settings,
    conversation: Conversation,
    drawerState: DrawerState,
    bigScreen: Boolean,
    previewMode: Boolean,
    onClickMenu: () -> Unit,
    onNewChat: () -> Unit,
    onUpdateTitle: (String) -> Unit,
    onVoiceCall: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val toaster = LocalToaster.current
    val titleState = useEditState<String> {
        onUpdateTitle(it)
    }

    Box {
    TopAppBar(
        colors = CustomColors.topBarColors,
        navigationIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // 回首页：一枚蝴蝶结，划屏退不出这一页，得有路可走。
                // 大屏走 PermanentNavigationDrawer，侧栏常驻，所以这里不再藏它。
                HomeBow(
                    onClick = {
                        navController.clearAndNavigate(Screen.Home)
                    }
                )
                if (!bigScreen) {
                    IconButton(
                        shape = RoundedCornerShape(1.dp),
                        onClick = {
                            scope.launch { drawerState.open() }
                        }
                    ) {
Image(
                            painter = painterResource(R.drawable.rite_key_old_silver),
                            contentDescription = "Messages",
                            modifier = Modifier.size(25.dp).alpha(0.86f),
                        )
                    }
                }
            }
        },
        title = {
            val editTitleWarning = stringResource(R.string.chat_page_edit_title_warning)
            Surface(
                onClick = {
                    if (conversation.messageNodes.isNotEmpty()) {
                        titleState.open(conversation.title)
                    } else {
                        toaster.show(editTitleWarning, type = ToastType.Warning)
                    }
                },
                color = Color.Transparent,
            ) {
                Column {
                    val assistant = settings.getCurrentAssistant()
                    val model = settings.getCurrentChatModel()
                    val provider = model?.findProvider(providers = settings.providers, checkOverwrite = false)
                    Text(
                        text = conversation.title.ifBlank { stringResource(R.string.chat_page_new_chat) },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = Rite.Silver,
                        fontFamily = FontFamily.Serif,
                        fontSize = 14.sp,
                        letterSpacing = 1.6.sp,
                    )
                    if (model != null && provider != null) {
                        Text(
                            text = "${assistant.name.ifBlank { stringResource(R.string.assistant_page_default_assistant) }} · ${model.displayName}",
                            overflow = TextOverflow.Ellipsis,
                            maxLines = 1,
                            color = Rite.SilverDim.copy(alpha = 0.42f),
                            fontFamily = FontFamily.Serif,
                                fontSize = 8.sp,
                            letterSpacing = 1.4.sp,
                        )
                    }
                }
            }
        },
        actions = {
            // 三枚银印，不套 IconButton：没有水波纹、没有 48dp 的点击方框
            RiteSeal(
                imageVector = HugeIcons.Voice,
                onClick = { onVoiceCall() },
                size = 17.dp,
                tint = Rite.SilverDim.copy(alpha = 0.9f),
            )
            RiteSeal(
                imageVector = if (previewMode) HugeIcons.Cancel01 else HugeIcons.LeftToRightListBullet,
                onClick = { onClickMenu() },
                size = 17.dp,
                tint = Rite.SilverDim.copy(alpha = 0.9f),
            )
            Box(
                modifier = Modifier.size(38.dp).clickable(onClick = onNewChat),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(R.drawable.rite_quill_silver),
                    contentDescription = stringResource(R.string.chat_page_new_chat),
                    modifier = Modifier.size(28.dp).alpha(0.82f),
                )
            }
            Spacer(Modifier.width(6.dp))
        },
    )
    // 顶栏下缘：一道收笔银线。素材贴在 62dp 处会压住标题第二行，
    // 所以这里只留一条一像素的线，两端渐隐。
    Box(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth(0.86f)
            .height(1.dp)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color.Transparent,
                        Rite.SilverLine.copy(alpha = 0.26f),
                        Color.Transparent,
                    )
                )
            )
    )
    }
    titleState.EditStateContent { title, onUpdate ->
        AlertDialog(
            onDismissRequest = {
                titleState.dismiss()
            },
            title = {
                Text(
                    color = Rite.Silver,
                    fontFamily = FontFamily.Serif,
                    letterSpacing = 3.sp,
                    fontSize = 18.sp,
                    text = stringResource(R.string.chat_page_edit_title),
                )
            },
            text = {
                OutlinedTextField(
                    value = title,
                    onValueChange = onUpdate,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = RiteCtl.outlined(),
                )
            },
            confirmButton = {
                GhostKey(text = stringResource(R.string.chat_page_save), onClick = {
                    titleState.confirm()
                })
            },
            dismissButton = {
                GhostKey(text = stringResource(R.string.chat_page_cancel), onClick = {
                    titleState.dismiss()
                })
            },
            shape = RitePanelShape,
            containerColor = Rite.Panel,
        )
    }
}

@Composable
private fun LockChatBar(remaining: Long, message: String, backgroundColor: Long? = null, onRequestUnlock: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().background(backgroundColor?.toComposeColor() ?: Rite.Slate).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = message.ifBlank { "该睡觉啦，明天再来找我" },
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            text = "距离解锁还有 ${formatLockRemaining(remaining)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        GhostKey(text = "申请解除", onClick = onRequestUnlock)
    }
}

private fun formatLockRemaining(ms: Long): String {
    if (ms <= 0) return "0 秒"
    val totalSec = ms / 1000
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return when {
        h > 0 -> "${h} 小时 ${m} 分"
        m > 0 -> "${m} 分 ${s} 秒"
        else -> "${s} 秒"
    }
}

/** 顶栏左端的回首页：一枚素蝴蝶结，按下回到落脚处 */
@Composable
private fun HomeBow(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.home_bow),
            contentDescription = "回首页",
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(19.dp),
        )
    }
}
