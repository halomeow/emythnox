/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.components.ai

import dev.emyth.app.ui.components.rite.paperBackground
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import me.rerere.ai.provider.ProviderSetting
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.Camera01
import me.rerere.hugeicons.stroke.Files02
import me.rerere.hugeicons.stroke.Image02
import me.rerere.hugeicons.stroke.MusicNote03
import me.rerere.hugeicons.stroke.Package
import me.rerere.hugeicons.stroke.Package01
import me.rerere.hugeicons.stroke.Video01
import dev.emyth.app.R
import dev.emyth.app.Screen
import dev.emyth.app.data.ai.mcp.McpManager
import dev.emyth.app.data.datastore.Settings
import dev.emyth.app.data.datastore.findProvider
import dev.emyth.app.data.model.Assistant
import dev.emyth.app.data.model.Conversation
import dev.emyth.app.ui.components.ui.ExtensionSelector
import dev.emyth.app.ui.components.ui.permission.PermissionCamera
import dev.emyth.app.ui.components.ui.permission.PermissionManager
import dev.emyth.app.ui.components.ui.permission.rememberPermissionState
import dev.emyth.app.ui.context.LocalCurrentChatModel
import dev.emyth.app.ui.context.LocalMcpServers
import dev.emyth.app.ui.context.LocalNavController
import dev.emyth.app.ui.context.LocalProviders
import dev.emyth.app.ui.context.LocalSettings
import dev.emyth.app.ui.hooks.ChatInputState
import androidx.compose.foundation.border
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import dev.emyth.app.ui.components.rite.RiteSheetHandle
import dev.emyth.app.ui.components.rite.RiteGlyph
import dev.emyth.app.ui.theme.Rite
import dev.emyth.app.ui.theme.RiteScrim
import dev.emyth.app.ui.theme.RiteSheetShape
import dev.emyth.app.ui.components.rite.riteEdgeLine

@Composable
internal fun FilesPicker(
    conversation: Conversation,
    assistant: Assistant,
    state: ChatInputState,
    mcpManager: McpManager,
    onCompressContext: (additionalPrompt: String, targetTokens: Int, keepRecentMessages: Int, saveToMemory: Boolean) -> Job,
    onUpdateAssistant: (Assistant) -> Unit,
    showInjectionSheet: Boolean,
    onShowInjectionSheetChange: (Boolean) -> Unit,
    showCompressDialog: Boolean,
    onShowCompressDialogChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onTakePic: () -> Unit,
    onPickImage: () -> Unit,
    onPickVideo: () -> Unit,
    onPickAudio: () -> Unit,
    onPickFile: () -> Unit,
) {
    // settings 仍保留给 InjectionQuickConfigSheet -> ExtensionSelector 使用（它需要完整 Settings）
    val settings = LocalSettings.current
    val currentChatModel = LocalCurrentChatModel.current
    val providers = LocalProviders.current
    val mcpServers = LocalMcpServers.current
    val provider = currentChatModel?.findProvider(providers = providers)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            TakePicButton(onLaunchCamera = onTakePic)

            ImagePickButton(onClick = onPickImage)

            if (provider != null && provider is ProviderSetting.Google) {
                VideoPickButton(onClick = onPickVideo)

                AudioPickButton(onClick = onPickAudio)
            }

            FilePickButton(onClick = onPickFile)
        }

        HorizontalDivider(
            modifier = Modifier.fillMaxWidth(),
            thickness = 0.8.dp,
            color = Rite.SilverLine.copy(alpha = 0.14f),
        )

        if (mcpServers.isNotEmpty()) {
            McpPickerListItem(
                assistant = assistant,
                servers = mcpServers,
                mcpManager = mcpManager,
                onUpdateAssistant = onUpdateAssistant,
            )
        }

        // Extensions (Quick Messages + Prompt Injections + Skills)
        val activeCount =
            assistant.quickMessageIds.size + assistant.modeInjectionIds.size + assistant.lorebookIds.size + assistant.enabledSkills.size
        FilesRow(
            icon = {
                Image(
                    painter = painterResource(R.drawable.rite_box_swirl),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    contentScale = ContentScale.Fit,
                )
            },
            title = stringResource(R.string.assistant_page_tab_extensions),
            trailing = if (activeCount > 0) activeCount.toString() else null,
            onClick = { onShowInjectionSheetChange(true) },
        )

        // Compress History Button
        FilesRow(
            icon = {
                Image(
                    painter = painterResource(R.drawable.rite_brooch),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    contentScale = ContentScale.Fit,
                )
            },
            title = stringResource(R.string.chat_page_compress_context),
            trailing = if (conversation.messageNodes.isNotEmpty()) {
                stringResource(R.string.chat_page_message_count, conversation.messageNodes.size)
            } else null,
            faint = true,
            onClick = { onShowCompressDialogChange(true) },
        )
    }

    // Injection Bottom Sheet
    if (showInjectionSheet) {
        InjectionQuickConfigSheet(
            assistant = assistant,
            settings = settings,
            onUpdateAssistant = onUpdateAssistant,
            onDismiss = { onShowInjectionSheetChange(false) })
    }

    // Compress Context Dialog
    if (showCompressDialog) {
        CompressContextDialog(onDismiss = {
            onShowCompressDialogChange(false)
            onDismiss()
        }, onConfirm = { additionalPrompt, targetTokens, keepRecentMessages, saveToMemory ->
            onCompressContext(additionalPrompt, targetTokens, keepRecentMessages, saveToMemory)
        })
    }
}

@Composable
private fun InjectionQuickConfigSheet(
    assistant: Assistant, settings: Settings, onUpdateAssistant: (Assistant) -> Unit, onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val navController = LocalNavController.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RiteSheetShape,
        containerColor = Rite.Panel,
        scrimColor = RiteScrim,
        dragHandle = { RiteSheetHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.75f)
                .paperBackground()
                .padding(horizontal = 16.dp),
        ) {
            ExtensionSelector(
                assistant = assistant,
                settings = settings,
                onUpdate = onUpdateAssistant,
                modifier = Modifier.weight(1f),
                onNavigateToQuickMessages = {
                    scope.launch {
                        sheetState.hide()
                        onDismiss()
                        navController.navigate(Screen.QuickMessages)
                    }
                },
                onNavigateToPrompts = {
                    scope.launch {
                        sheetState.hide()
                        onDismiss()
                        navController.navigate(Screen.Prompts)
                    }
                },
                onNavigateToSkills = {
                    scope.launch {
                        sheetState.hide()
                        onDismiss()
                        navController.navigate(Screen.Skills)
                    }
                })

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ImagePickButton(onClick: () -> Unit = {}) {
    BigIconTextButton(icon = {
Image(
            painter = painterResource(R.drawable.rite_brooch_silver),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(21.dp),
        )
    }, text = {
        Text(stringResource(R.string.photo))
    }) {
        onClick()
    }
}

@Composable
fun TakePicButton(onLaunchCamera: () -> Unit = {}) {
    val cameraPermission = rememberPermissionState(PermissionCamera)

    PermissionManager(
        permissionState = cameraPermission
    ) {
        BigIconTextButton(icon = {
    Image(
            painter = painterResource(R.drawable.rite_frame_gem_oval),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(21.dp),
        )
        }, text = {
            Text(stringResource(R.string.take_picture))
        }) {
            if (cameraPermission.allRequiredPermissionsGranted) {
                onLaunchCamera()
            } else {
                cameraPermission.requestPermissions()
            }
        }
    }
}

@Composable
fun VideoPickButton(onClick: () -> Unit = {}) {
    BigIconTextButton(icon = {
Image(
            painter = painterResource(R.drawable.rite_frame_lace_sq),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(21.dp),
        )
    }, text = {
        Text(stringResource(R.string.video))
    }) {
        onClick()
    }
}

@Composable
fun AudioPickButton(onClick: () -> Unit = {}) {
    BigIconTextButton(icon = {
Image(
            painter = painterResource(R.drawable.rite_ring_oval),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(21.dp),
        )
    }, text = {
        Text(stringResource(R.string.audio))
    }) {
        onClick()
    }
}

@Composable
fun FilePickButton(onClick: () -> Unit = {}) {
    BigIconTextButton(icon = {
Image(
            painter = painterResource(R.drawable.rite_key_old_silver),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(21.dp),
        )
    }, text = {
        Text(stringResource(R.string.upload_file))
    }) {
        onClick()
    }
}

/** 附件面板里统一的形状：接近直角，只留一点 softening */
private val FilesShape = RoundedCornerShape(1.dp)

/**
 * 附件面板里的一行：左缘一道竖银线 + 银件 + 衬线标签 + 右端小字。
 * 不是 ListItem——那玩意儿自带 Material 的 88dp 高与描边容器，读起来是一张卡。
 */
@Composable
private fun FilesRow(
    icon: @Composable () -> Unit,
    title: String,
    trailing: String?,
    onClick: () -> Unit,
    faint: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(13.dp),
    ) {
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(17.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Rite.SilverLine.copy(alpha = 0.42f), Color.Transparent)
                    )
                )
        )
        Box(
            modifier = Modifier.size(18.dp),
            contentAlignment = Alignment.Center
        ) {
            CompositionLocalProvider(LocalContentColor provides Rite.SilverDim.copy(alpha = if (faint) 0.66f else 0.92f)) {
                icon()
            }
        }
        Text(
            text = title,
            fontFamily = FontFamily.Serif,
            fontSize = 13.sp,
            letterSpacing = 1.4.sp,
            color = Rite.Silver.copy(alpha = if (faint) 0.72f else 0.94f),
            modifier = Modifier.weight(1f),
        )
        if (trailing != null) {
            Text(
                text = trailing,
                fontFamily = FontFamily.Serif,
                fontSize = 10.sp,
                letterSpacing = 0.8.sp,
                color = Rite.SilverDim.copy(alpha = 0.55f),
            )
        }
    }
}

@Composable
private fun BigIconTextButton(
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit,
    text: @Composable () -> Unit,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    // 附件面板里不再有「灰银大方块」。
    // 每一格是：一枚压在丝带上的银记号 + 一行 10sp 衬线小字，
    // 竖着排在同一列、共用一条基线，像一册夹着样本的卡片盒。
    Column(
        modifier = modifier
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
            )
            .semantics { role = Role.Button }
            .wrapContentWidth()
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(34.dp), contentAlignment = Alignment.Center) {
            Image(
                painter = painterResource(R.drawable.rite_bow_small),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(32.dp)
                    .alpha(0.16f)
                    .rotate(-10f),
            )
            CompositionLocalProvider(LocalContentColor provides Rite.Silver.copy(alpha = 0.86f)) {
                icon()
            }
        }
        ProvideTextStyle(
            MaterialTheme.typography.labelSmall.copy(
                color = Rite.SilverDim.copy(alpha = 0.72f),
                fontFamily = FontFamily.Serif,
                letterSpacing = 1.6.sp,
            )
        ) {
            text()
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun BigIconTextButtonPreview() {
    Row(
        modifier = Modifier.padding(16.dp)
    ) {
        BigIconTextButton(icon = {
            RiteGlyph(HugeIcons.Image02, null)
        }, text = {
            Text(stringResource(R.string.photo))
        }) {}
    }
}