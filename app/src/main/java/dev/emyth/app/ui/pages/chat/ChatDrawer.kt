/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.pages.chat

import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import dev.emyth.app.ui.components.rite.paperBackground
import androidx.activity.ComponentActivity
import android.graphics.BitmapFactory
import coil3.compose.AsyncImage
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.ChartColumn
import me.rerere.hugeicons.stroke.Delete01
import me.rerere.hugeicons.stroke.Folder01
import me.rerere.hugeicons.stroke.FolderAdd
import me.rerere.hugeicons.stroke.Image02
import me.rerere.hugeicons.stroke.InLove
import me.rerere.hugeicons.stroke.LanguageCircle
import me.rerere.hugeicons.stroke.LookTop
import me.rerere.hugeicons.stroke.PencilEdit01
import me.rerere.hugeicons.stroke.Rocket01
import me.rerere.hugeicons.stroke.Search01
import me.rerere.hugeicons.stroke.Settings03
import me.rerere.hugeicons.stroke.Puzzle
import me.rerere.hugeicons.stroke.Sparkles
import me.rerere.hugeicons.stroke.TransactionHistory
import me.rerere.hugeicons.stroke.Zap
import dev.emyth.app.R
import dev.emyth.app.Screen
import dev.emyth.app.data.datastore.Settings
import dev.emyth.app.data.model.Assistant
import dev.emyth.app.data.model.Conversation
import dev.emyth.app.data.model.Folder
import dev.emyth.app.data.repository.ConversationRepository
import dev.emyth.app.ui.components.ai.AssistantPicker
import dev.emyth.app.ui.components.decoration.DecorationPearls
import dev.emyth.app.ui.components.decoration.DecorationScallop
import dev.emyth.app.ui.components.decoration.rememberActiveDecoration
import dev.emyth.app.ui.components.ui.BackupReminderCard
import dev.emyth.app.ui.components.ui.Greeting
import dev.emyth.app.ui.components.ui.Tooltip
import dev.emyth.app.ui.components.ui.UIAvatar
import dev.emyth.app.ui.components.ui.UpdateCard
import dev.emyth.app.ui.context.LocalToaster
import dev.emyth.app.ui.context.Navigator
import com.dokar.sonner.ToastType
import dev.emyth.app.ui.hooks.EditStateContent
import dev.emyth.app.ui.hooks.readBooleanPreference
import dev.emyth.app.ui.hooks.rememberIsPlayStoreVersion
import dev.emyth.app.ui.hooks.useEditState
import dev.emyth.app.ui.modifier.onClick
import dev.emyth.app.ui.theme.LocalThemeTokens
import dev.emyth.app.utils.navigateToChatPage
import dev.emyth.app.utils.toDp
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import kotlin.uuid.Uuid
import java.io.File
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import dev.emyth.app.ui.components.rite.RiteSheetHandle
import dev.emyth.app.ui.components.rite.RiteGlyph
import dev.emyth.app.ui.components.rite.RiteMotif
import dev.emyth.app.ui.theme.Rite
import dev.emyth.app.ui.theme.RiteCtl
import dev.emyth.app.ui.theme.RitePanelShape
import dev.emyth.app.ui.theme.RiteScrim
import dev.emyth.app.ui.theme.RiteSheetShape
import me.rerere.hugeicons.stroke.Tools
import dev.emyth.app.ui.components.rite.GhostKey
import dev.emyth.app.ui.components.rite.SolidKey

@Composable
fun ChatDrawerContent(
    navController: Navigator,
    vm: ChatVM,
    settings: Settings,
    current: Conversation,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val toaster = LocalToaster.current
    val isPlayStore = rememberIsPlayStoreVersion()
    val repo = koinInject<ConversationRepository>()

    val activity = context as ComponentActivity
    val drawerVm: ChatDrawerVM = koinViewModel(viewModelStoreOwner = activity)

    val conversations = drawerVm.conversations.collectAsLazyPagingItems()
    val folders by drawerVm.folders.collectAsStateWithLifecycle()
    val selectedFolderId by drawerVm.selectedFolderId.collectAsStateWithLifecycle()
    val conversationListState = rememberLazyListState(
        initialFirstVisibleItemIndex = drawerVm.scrollIndex,
        initialFirstVisibleItemScrollOffset = drawerVm.scrollOffset,
    )

    LaunchedEffect(conversationListState) {
        snapshotFlow {
            conversationListState.firstVisibleItemIndex to
                conversationListState.firstVisibleItemScrollOffset
        }
            .distinctUntilChanged()
            .collectLatest { (index, offset) ->
                drawerVm.saveScrollPosition(index, offset)
            }
    }

    val conversationJobs by vm.conversationJobs.collectAsStateWithLifecycle(
        initialValue = emptyMap(),
    )

    // 昵称编辑状态
    val nicknameEditState = useEditState<String> { newNickname ->
        vm.updateSettings(
            settings.copy(
                displaySetting = settings.displaySetting.copy(
                    userNickname = newNickname
                )
            )
        )
    }

    // 移动对话状态
    var showMoveToAssistantSheet by remember { mutableStateOf(false) }
    var conversationToMove by remember { mutableStateOf<Conversation?>(null) }
    val bottomSheetState = rememberModalBottomSheetState()

    // 文件夹相关状态
    var showMoveToFolderSheet by remember { mutableStateOf(false) }
    var conversationToMoveFolder by remember { mutableStateOf<Conversation?>(null) }
    val folderSheetState = rememberModalBottomSheetState()
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var conversationToRename by remember { mutableStateOf<Conversation?>(null) }
    var folderToRename by remember { mutableStateOf<Folder?>(null) }
    var folderToDelete by remember { mutableStateOf<Folder?>(null) }

    // Menu popup 状态

    // 只有声明了装饰层的主题包才画侧栏花边和珍珠点；普通主题包 decoration 为 null，零影响
    val decoration = rememberActiveDecoration()
    val drawerBackground = remember(settings.displaySetting.drawerBackgroundPath) {
        settings.displaySetting.drawerBackgroundPath
            .takeIf { it.isNotBlank() }
            ?.let(::File)
            ?.takeIf { it.exists() }
    }

    ModalDrawerSheet(
        modifier = Modifier
            .width(300.dp)
            // 越过状态栏与导航栏：抽屉必须从第一像素铺到最后像素，
            // 否则顶部会露出系统状态栏、底部露出输入栏
            .windowInsetsPadding(WindowInsets(0, 0, 0, 0)),
        // 必须不透明：半透明会把聊天页的输入框与系统状态栏透进来，
        // 像两块界面叠在一起。石纹已经画在抽屉自己身上。
        drawerContainerColor = Color(0xFF050506),
        drawerShape = RoundedCornerShape(topEnd = 1.dp, bottomEnd = 1.dp),
        windowInsets = WindowInsets(0, 0, 0, 0),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // 底层先压一块实心黑。抽屉必须完全不透：
            // 任何一点透明都会把后面的聊天页、系统状态栏、输入栏透进来，
            // 读起来像两张界面叠在一起。
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF050506))
            )
            drawerBackground?.let { background ->
                AsyncImage(
                    model = background,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.30f),
                                    Color.Black.copy(alpha = 0.18f),
                                    Color.Black.copy(alpha = 0.62f),
                                )
                            )
                        ),
                )
            }

            Column(
                modifier = Modifier.padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
            // 顶饰：一道华丽的巴洛克银边，压住侧栏抬头
            Image(
                painter = painterResource(R.drawable.rite_floral_garland_silver),
                contentDescription = null,
                contentScale = ContentScale.FillWidth,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
                    .alpha(0.34f),
            )

            if (settings.displaySetting.showUpdates && !isPlayStore) {
                UpdateCard(vm)
            }

            BackupReminderCard(
                settings = settings,
                onClick = { navController.navigate(Screen.Backup) },
            )

            // 用户头像和昵称自定义区域
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Image(
                        painter = painterResource(R.drawable.rite_frame_gem_oval),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(66.dp).alpha(0.34f),
                    )
                UIAvatar(
                    name = settings.displaySetting.userNickname.ifBlank { stringResource(R.string.user_default_name) },
                    value = settings.displaySetting.userAvatar,
                    onUpdate = { newAvatar ->
                        vm.updateSettings(
                            settings.copy(
                                displaySetting = settings.displaySetting.copy(
                                    userAvatar = newAvatar
                                )
                            )
                        )
                    },
                    modifier = Modifier.size(42.dp),
                )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = settings.displaySetting.userNickname.ifBlank { stringResource(R.string.user_default_name) },
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = FontFamily.Serif,
                            letterSpacing = 1.8.sp,
                            color = settings.displaySetting.nicknameColor?.let { Color(it) } ?: Rite.Silver,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clickable {
                                nicknameEditState.open(settings.displaySetting.userNickname)
                            }
                        )

                        RiteGlyph(
                            imageVector = HugeIcons.PencilEdit01,
                            contentDescription = "Edit",
                            modifier = Modifier
                                .onClick {
                                    nicknameEditState.open(settings.displaySetting.userNickname)
                                }
                                .size(LocalTextStyle.current.fontSize.toDp())
                        )
                    }
                    Greeting(
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = FontFamily.Serif,
                            letterSpacing = 1.6.sp,
                        ),
                        color = settings.displaySetting.greetingColor?.let { Color(it) }
                            ?: Rite.SilverDim.copy(alpha = 0.72f),
                    )
                }
            }

            // 昵称下方：一段极细的银线，不画进度点
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 2.dp)
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, Rite.SilverLine.copy(alpha = 0.30f), Color.Transparent)
                        )
                    )
            )

            DrawerActions(
                navController = navController,
                drawerItemAlpha = settings.displaySetting.drawerItemAlpha,
            )

            FolderBar(
                folders = folders,
                selectedFolderId = selectedFolderId,
                onSelect = { drawerVm.selectFolder(it) },
                onCreate = { showCreateFolderDialog = true },
                onRename = { folderToRename = it },
                onDelete = { folderToDelete = it },
            )

            ConversationList(
                current = current,
                conversations = conversations,
                conversationJobs = conversationJobs.keys,
                listState = conversationListState,
                drawerItemAlpha = settings.displaySetting.drawerItemAlpha,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                onClick = {
                    navigateToChatPage(navController, it.id)
                },
                onRegenerateTitle = {
                    vm.generateTitle(it, true)
                },
                onDelete = {
                    vm.deleteConversation(it)
                    // Refresh the conversation list to immediately remove the deleted item
                    // This fixes the issue where deleted conversations sometimes remain visible
                    // until manually clicked (issue #747)
                    conversations.refresh()
                    if (it.id == current.id) {
                        navigateToChatPage(navController)
                    }
                },
                onPin = {
                    vm.updatePinnedStatus(it)
                },
                onMoveToAssistant = {
                    conversationToMove = it
                    showMoveToAssistantSheet = true
                },
                onMoveToFolder = {
                    conversationToMoveFolder = it
                    showMoveToFolderSheet = true
                },
                onRename = {
                    conversationToRename = it
                }
            )

            // 助手选择器
            AssistantPicker(
                settings = settings,
                onUpdateSettings = {
                    vm.updateSettings(it)
                    scope.launch {
                        val id = if (context.readBooleanPreference("create_new_conversation_on_start", true)) {
                            Uuid.random()
                        } else {
                            repo.getConversationsOfAssistant(it.assistantId)
                                .first()
                                .firstOrNull()
                                ?.id ?: Uuid.random()
                        }
                        navigateToChatPage(navigator = navController, chatId = id)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                onClickSetting = {
                    val currentAssistantId = settings.assistantId
                    navController.navigate(Screen.AssistantDetail(id = currentAssistantId.toString()))
                }
            )

        }
        }
    }

    // 昵称编辑对话框
    nicknameEditState.EditStateContent { nickname, onUpdate ->
        AlertDialog(
            onDismissRequest = {
                nicknameEditState.dismiss()
            },
            title = {
                Text(stringResource(R.string.chat_page_edit_nickname))
            },
            text = {
                OutlinedTextField(
                    value = nickname,
                    onValueChange = onUpdate,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.chat_page_nickname_placeholder)) },
                    colors = RiteCtl.outlined(),
                )
            },
            confirmButton = {
                SolidKey(
                    text = stringResource(R.string.chat_page_save),
                    onClick = { nicknameEditState.confirm() },
                    enabled = nickname.isNotBlank(),
                )
            },
            dismissButton = {
                GhostKey(
                    text = stringResource(R.string.chat_page_cancel),
                    onClick = { nicknameEditState.dismiss() },
                )
            },
            shape = RitePanelShape,
            containerColor = Rite.Panel,
        )
    }

    // 移动到文件夹 Bottom Sheet
    if (showMoveToFolderSheet) {
        val doMove: (Uuid?) -> Unit = { folderId ->
            conversationToMoveFolder?.let { conversation ->
                drawerVm.moveConversationToFolder(conversation.id, folderId)
                scope.launch {
                    folderSheetState.hide()
                    showMoveToFolderSheet = false
                    conversationToMoveFolder = null
                    conversations.refresh()
                }
            }
        }
        ModalBottomSheet(
            onDismissRequest = {
                showMoveToFolderSheet = false
                conversationToMoveFolder = null
            },
            sheetState = folderSheetState,
            shape = RiteSheetShape,
            containerColor = Rite.Panel,
            scrimColor = RiteScrim,
            dragHandle = { RiteSheetHandle() },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp)
                    .paperBackground()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (decoration != null) {
                    DecorationScallop()
                }

                Text(
                    text = stringResource(R.string.chat_page_move_to_folder),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                // 移出文件夹（未归类）
                Surface(
                    onClick = { doMove(null) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = if (conversationToMoveFolder?.folderId == null) {
                        Rite.Slate
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        RiteGlyph(HugeIcons.Folder01, null)
                        Text(
                            text = stringResource(R.string.chat_page_remove_from_folder),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(folders) { folder ->
                        val isCurrent = folder.id == conversationToMoveFolder?.folderId
                        Surface(
                            onClick = { doMove(folder.id) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = if (isCurrent) {
                                Rite.Slate
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            tonalElevation = if (isCurrent) 2.dp else 0.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                RiteGlyph(HugeIcons.Folder01, null)
                                Text(
                                    text = folder.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // 新建文件夹对话框
    if (showCreateFolderDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateFolderDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.chat_page_create_folder),
                    color = Rite.Silver,
                    fontFamily = FontFamily.Serif,
                    fontSize = 14.sp,
                    letterSpacing = 2.5.sp,
                )
            },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.chat_page_folder_name)) },
                    colors = RiteCtl.outlined(),
                )
            },
            confirmButton = {
                SolidKey(
                    text = stringResource(R.string.chat_page_save),
                    onClick = {
                        drawerVm.createFolder(name)
                        showCreateFolderDialog = false
                    },
                    enabled = name.isNotBlank(),
                )
            },
            dismissButton = {
                GhostKey(
                    text = stringResource(R.string.chat_page_cancel),
                    onClick = { showCreateFolderDialog = false },
                )
            },
            shape = RitePanelShape,
            containerColor = Rite.Panel,
        )
    }

    // 重命名文件夹对话框
    folderToRename?.let { folder ->
        var name by remember(folder.id) { mutableStateOf(folder.name) }
        AlertDialog(
            onDismissRequest = { folderToRename = null },
            title = {
                Text(
                    text = stringResource(R.string.chat_page_rename_folder),
                    color = Rite.Silver,
                    fontFamily = FontFamily.Serif,
                    fontSize = 14.sp,
                    letterSpacing = 2.5.sp,
                )
            },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = RiteCtl.outlined(),
                )
            },
            confirmButton = {
                SolidKey(
                    text = stringResource(R.string.chat_page_save),
                    onClick = {
                        drawerVm.renameFolder(folder.id, name)
                        folderToRename = null
                    },
                    enabled = name.isNotBlank(),
                )
            },
            dismissButton = {
                GhostKey(
                    text = stringResource(R.string.chat_page_cancel),
                    onClick = { folderToRename = null },
                )
            },
            shape = RitePanelShape,
            containerColor = Rite.Panel,
        )
    }

    // 重命名对话对话框
    conversationToRename?.let { conversation ->
        var title by remember(conversation.id) { mutableStateOf(conversation.title) }
        AlertDialog(
            onDismissRequest = { conversationToRename = null },
            title = {
                Text(
                    text = stringResource(R.string.chat_page_rename),
                    color = Rite.Silver,
                    fontFamily = FontFamily.Serif,
                    fontSize = 14.sp,
                    letterSpacing = 2.5.sp,
                )
            },
            text = {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = RiteCtl.outlined(),
                )
            },
            confirmButton = {
                SolidKey(
                    text = stringResource(R.string.chat_page_save),
                    onClick = {
                        drawerVm.renameConversation(conversation, title)
                        conversationToRename = null
                    },
                    enabled = title.isNotBlank(),
                )
            },
            dismissButton = {
                GhostKey(
                    text = stringResource(R.string.chat_page_cancel),
                    onClick = { conversationToRename = null },
                )
            },
            shape = RitePanelShape,
            containerColor = Rite.Panel,
        )
    }

    // 删除文件夹确认
    folderToDelete?.let { folder ->
        AlertDialog(
            onDismissRequest = { folderToDelete = null },
            title = {
                Text(
                    text = stringResource(R.string.chat_page_delete_folder),
                    color = Rite.Silver,
                    fontFamily = FontFamily.Serif,
                    fontSize = 14.sp,
                    letterSpacing = 2.5.sp,
                )
            },
            text = { Text(stringResource(R.string.chat_page_delete_folder_confirm, folder.name)) },
            confirmButton = {
                SolidKey(
                    text = stringResource(R.string.chat_page_delete),
                    onClick = {
                        if (drawerVm.deleteFolder(folder.id)) {
                            folderToDelete = null
                            conversations.refresh()
                        } else {
                            toaster.show(context.getString(R.string.chat_page_delete_folder_generating), type = ToastType.Warning)
                        }
                    },
                    danger = true,
                )
            },
            dismissButton = {
                GhostKey(
                    text = stringResource(R.string.chat_page_cancel),
                    onClick = { folderToDelete = null },
                )
            },
            shape = RitePanelShape,
            containerColor = Rite.Panel,
        )
    }

    // 移动到助手 Bottom Sheet
    if (showMoveToAssistantSheet) {
        ModalBottomSheet(
            onDismissRequest = {
                showMoveToAssistantSheet = false
                conversationToMove = null
            },
            sheetState = bottomSheetState,
            shape = RiteSheetShape,
            containerColor = Rite.Panel,
            scrimColor = RiteScrim,
            dragHandle = { RiteSheetHandle() },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp)
                    .paperBackground()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (decoration != null) {
                    DecorationScallop()
                }

                Text(
                    text = stringResource(R.string.chat_page_move_to_assistant),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(settings.assistants) { assistant ->
                        AssistantItem(
                            assistant = assistant,
                            isCurrentAssistant = assistant.id == conversationToMove?.assistantId,
                            onClick = {
                                conversationToMove?.let { conversation ->
                                    vm.moveConversationToAssistant(conversation, assistant.id)
                                    scope.launch {
                                        bottomSheetState.hide()
                                        showMoveToAssistantSheet = false
                                        conversationToMove = null
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

/**
 * 告解室帷幕。
 *
 * 两张半透明素材各占一半，从中间向两侧缓缓拉开，模拟拉开帘子露出后面的文字。
 * 只在进入抽屉时动一次，之后保持微小的呼吸位移，不去抢列表的注意力。
 */
@Composable
private fun CurtainVeil() {
    val transition = rememberInfiniteTransition(label = "curtain")
    val breathe by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(6200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "curtain-breathe",
    )
    var opened by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { opened = true }
    // 拉开进度：0 时两片合拢，1 时各退到两侧
    val pull by animateFloatAsState(
        targetValue = if (opened) 1f else 0f,
        animationSpec = tween(900, easing = FastOutSlowInEasing),
        label = "curtain-pull",
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // 底：素黑 + 一点冷光，保证文字区域干净
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    // 幕布底不再是三块实色：留着一点透明度，石纹与壁纸透上来
                    Brush.verticalGradient(
                        listOf(
                            Color(0xE60B0D12),
                            Color(0xD9060709),
                            Color(0xE60A0B10),
                        )
                    )
                )
        )

        // 两片帘：各自从中间往一侧推开，与呼吸叠加
        Row(modifier = Modifier.fillMaxSize()) {
            listOf(-1f, 1f).forEachIndexed { index, dir ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .graphicsLayer {
                            translationX = dir * pull * size.width * 0.62f
                            alpha = 0.22f * (1f - pull * 0.45f)
                        },
) {
                    Image(
                        painter = painterResource(
                            if (index == 0) R.drawable.home_bg_damask else R.drawable.home_bg_collage
                        ),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
            modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = if (index == 0) 1f else -1f
                                translationY = breathe * 10f
                            },
                )
            }
        }
        }

        // 帘缝中垂下的两条细银线，拉开后仍在，暗示这是一道帘
        Canvas(modifier = Modifier.fillMaxSize()) {
            val edge = listOf(size.width * 0.30f, size.width * 0.70f)
            edge.forEachIndexed { i, x ->
                drawLine(
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            Color(0xFFCBD3E2).copy(alpha = 0.16f),
                            Color(0xFFCBD3E2).copy(alpha = 0.06f),
                            Color.Transparent,
                )
                    ),
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 1.dp.toPx(),
                )
            }
        }
    }
}

@Composable
private fun DrawerActions(
    navController: Navigator,
    drawerItemAlpha: Float = 1f,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        // 搜索入口：一条银线 + 细字，不再是白圆角卡片
        RiteEntryRow(
            label = stringResource(R.string.chat_page_search_chats),
            alpha = drawerItemAlpha,
            onClick = { navController.navigate(Screen.MessageSearch) },
        ) { tint, modifier ->
            Image(
                painter = painterResource(R.drawable.rite_nib_silver),
                contentDescription = null,
                modifier = modifier.size(20.dp).alpha(0.80f),
            )
        }
        RiteEntryRow(
            label = stringResource(R.string.chat_page_history),
            alpha = drawerItemAlpha,
            onClick = { navController.navigate(Screen.History) },
        ) { tint, modifier ->
            Image(
                painter = painterResource(R.drawable.rite_key_old_silver),
                contentDescription = null,
                modifier = modifier.size(20.dp).alpha(0.76f),
            )
        }
        RiteEntryRow(
            label = "梦乡",
            alpha = drawerItemAlpha,
            onClick = { navController.navigate(Screen.Dream) },
        ) { _, modifier ->
            Image(
                painter = painterResource(R.drawable.rite_disc_moon_silver),
                contentDescription = null,
                modifier = modifier.size(20.dp).alpha(0.80f),
            )
        }
        RiteEntryRow(
            label = "心潮",
            alpha = drawerItemAlpha,
            onClick = { navController.navigate(Screen.Xinchao) },
        ) { _, modifier ->
            Image(
                painter = painterResource(R.drawable.home_deco_leaf),
                contentDescription = null,
                modifier = modifier.size(20.dp).alpha(0.80f),
            )
        }
        RiteEntryRow(
            label = "主动消息",
            alpha = drawerItemAlpha,
            onClick = { navController.navigate(Screen.SettingProactiveMessage) },
        ) { _, modifier ->
            Image(
                painter = painterResource(R.drawable.rite_nib_silver),
                contentDescription = null,
                modifier = modifier.size(20.dp).alpha(0.80f),
            )
        }
    }
}

/**
 * 侧栏里的一行入口：左边一条竖向银渐变，右边衬线标签。
 * 没有底色、没有圆角，和列表项、分隔线同一套视觉。
 */
@Composable
private fun RiteEntryRow(
    label: String,
    alpha: Float,
    onClick: () -> Unit,
    icon: @Composable (Color, Modifier) -> Unit,
) {
    val lineColor = Rite.SilverLine.copy(alpha = 0.40f * alpha)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .riteClickableRow(onClick)
            .padding(vertical = 9.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp),
    ) {
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(15.dp)
                .background(Brush.verticalGradient(listOf(Color.Transparent, lineColor, Color.Transparent)))
        )
        icon(silverAlpha(0.92f * alpha), Modifier)
        Text(
            text = label,
            fontFamily = FontFamily.Serif,
            fontSize = 13.sp,
            letterSpacing = 2.sp,
            color = silverAlpha(0.92f * alpha),
        )
    }
}

/** 点击 + 水波纹都不带，只保留轻触反馈 */
private fun Modifier.riteClickableRow(onClick: () -> Unit): Modifier =
    this.clickable(onClick = onClick)

private fun silverAlpha(a: Float): Color = Rite.Silver.copy(alpha = a.coerceIn(0f, 1f))
@Composable
private fun FolderBar(
    folders: List<Folder>,
    selectedFolderId: Uuid?,
    onSelect: (Uuid?) -> Unit,
    onCreate: () -> Unit,
    onRename: (Folder) -> Unit,
    onDelete: (Folder) -> Unit,
) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        item {
            FolderChip(
                label = stringResource(R.string.chat_page_folder_default),
                selected = selectedFolderId == null,
                onClick = { onSelect(null) },
                onLongClick = {},
            )
        }
        items(folders) { folder ->
            var menuExpanded by remember { mutableStateOf(false) }
            Box {
                FolderChip(
                    label = folder.name,
                    icon = HugeIcons.Folder01,
                    selected = selectedFolderId == folder.id,
                    onClick = { onSelect(folder.id) },
                    onLongClick = { menuExpanded = true },
                )
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.chat_page_rename)) },
                        leadingIcon = { RiteGlyph(HugeIcons.PencilEdit01, null) },
                        onClick = {
                            onRename(folder)
                            menuExpanded = false
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.chat_page_delete)) },
                        leadingIcon = { RiteGlyph(HugeIcons.Delete01, null) },
                        onClick = {
                            onDelete(folder)
                            menuExpanded = false
                        }
                    )
                }
            }
        }
        item {
            FolderChip(
                label = stringResource(R.string.chat_page_folder_add),
                icon = HugeIcons.FolderAdd,
                selected = false,
                onClick = onCreate,
                onLongClick = {},
            )
        }
    }
}

@Composable
private fun FolderChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    icon: ImageVector? = null,
) {
    // 告解录的「格位」：不再是胶囊按钮，而是一段带下划线的衬线标签
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(1.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                RiteMotif(
                    drawable = R.drawable.rite_frame_case_silver,
                    size = 12.dp,
                    alpha = if (selected) 0.86f else 0.52f,
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontFamily = FontFamily.Serif,
                letterSpacing = 1.6.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(
                    alpha = if (selected) 0.90f else 0.48f
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            MaterialTheme.colorScheme.onSurface.copy(
                                alpha = if (selected) 0.55f else 0.10f
                            ),
                            Color.Transparent,
                        )
                    )
                )
        )
    }
}

@Composable
private fun AssistantItem(
    assistant: Assistant,
    isCurrentAssistant: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = if (isCurrentAssistant) {
            Rite.Slate
        } else {
            MaterialTheme.colorScheme.surface
        },
        tonalElevation = if (isCurrentAssistant) 2.dp else 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            UIAvatar(
                name = assistant.name,
                value = assistant.avatar,
                onUpdate = {},
                modifier = Modifier.size(40.dp),
            )
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = assistant.name.ifBlank { stringResource(R.string.assistant_page_default_assistant) },
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isCurrentAssistant) {
                    Text(
                        text = stringResource(R.string.assistant_page_current_assistant),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
