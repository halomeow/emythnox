/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.components.message

import dev.emyth.app.ui.components.rite.RiteGlyph
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.datetime.toJavaLocalDateTime
import me.rerere.ai.core.MessageRole
import me.rerere.ai.provider.Model
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessagePart
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.Eraser
import me.rerere.hugeicons.stroke.Copy01
import me.rerere.hugeicons.stroke.Delete01
import me.rerere.hugeicons.stroke.Edit01
import me.rerere.hugeicons.stroke.FavouriteCircle
import me.rerere.hugeicons.stroke.GitFork
import me.rerere.hugeicons.stroke.MoreVertical
import me.rerere.hugeicons.stroke.Refresh03
import me.rerere.hugeicons.stroke.Zap
import me.rerere.hugeicons.stroke.Share04
import me.rerere.hugeicons.stroke.StopCircle
import me.rerere.hugeicons.stroke.TextSelection
import me.rerere.hugeicons.stroke.Translate
import me.rerere.hugeicons.stroke.VolumeHigh
import me.rerere.hugeicons.stroke.WebDesign01
import dev.emyth.app.R
import dev.emyth.app.data.model.MessageNode
import dev.emyth.app.ui.components.ui.RikkaConfirmDialog
import dev.emyth.app.ui.context.LocalDisplaySettings
import dev.emyth.app.ui.context.LocalTTSState
import dev.emyth.app.utils.copyMessageToClipboard
import dev.emyth.app.utils.extractQuotedContentAsText
import dev.emyth.app.utils.toLocalString
import java.util.Locale
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import dev.emyth.app.ui.theme.Rite
import dev.emyth.app.ui.theme.RiteScrim

@Composable
fun ColumnScope.ChatMessageActionButtons(
    message: UIMessage,
    node: MessageNode,
    onUpdate: (MessageNode) -> Unit,
    onRegenerate: () -> Unit,
    onOpenActionSheet: () -> Unit,
    onTranslate: ((UIMessage, Locale) -> Unit)? = null,
    onClearTranslation: (UIMessage) -> Unit = {},
) {
    val context = LocalContext.current
    var isPendingDelete by remember { mutableStateOf(false) }
    var showTranslateDialog by remember { mutableStateOf(false) }
    var showRegenerateConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(isPendingDelete) {
        if (isPendingDelete) {
            delay(3000) // 3秒后自动取消
            isPendingDelete = false
        }
    }

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        RiteGlyph(
            imageVector = HugeIcons.Copy01,
            contentDescription = stringResource(R.string.copy),
            modifier = Modifier
                .clip(RoundedCornerShape(1.dp))
                .clickable { context.copyMessageToClipboard(message) }
                .padding(8.dp)
                .size(16.dp)
        )

        RiteGlyph(
            imageVector = HugeIcons.Refresh03,
            contentDescription = stringResource(R.string.regenerate),
            modifier = Modifier
                .clip(RoundedCornerShape(1.dp))
                .clickable {
                    if (message.role == MessageRole.USER) {
                        showRegenerateConfirm = true
                    } else {
                        onRegenerate()
                    }
                }
                .padding(8.dp)
                .size(16.dp)
        )

        if (message.role == MessageRole.ASSISTANT) {
            val tts = LocalTTSState.current
            val displaySettings = LocalDisplaySettings.current
            val isSpeaking by tts.isSpeaking.collectAsState()
            val isAvailable by tts.isAvailable.collectAsState()
            RiteGlyph(
                imageVector = if (isSpeaking) HugeIcons.StopCircle else HugeIcons.VolumeHigh,
                contentDescription = stringResource(R.string.tts),
                modifier = Modifier
                    .clip(RoundedCornerShape(1.dp))
                    .clickable(
                        enabled = isAvailable,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = LocalIndication.current,
                        onClick = {
                            if (!isSpeaking) {
                                val text = message.toText()
                                val textToSpeak = if (displaySettings.ttsOnlyReadQuoted) {
                                    text.extractQuotedContentAsText() ?: text
                                } else {
                                    text
                                }
                                tts.speak(textToSpeak)
                            } else {
                                tts.stop()
                            }
                        }
                    )
                    .padding(8.dp)
                    .size(16.dp),
                tint = if (isAvailable) LocalContentColor.current else LocalContentColor.current.copy(alpha = 0.38f)
            )

            // Translation button
            if (onTranslate != null) {
                RiteGlyph(
                    imageVector = HugeIcons.Translate,
                    contentDescription = stringResource(R.string.translate),
                    modifier = Modifier
                        .clip(RoundedCornerShape(1.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = LocalIndication.current,
                            onClick = {
                                showTranslateDialog = true
                            }
                        )
                        .padding(8.dp)
                        .size(16.dp)
                )
            }
        }

        RiteGlyph(
            imageVector = HugeIcons.MoreVertical,
            contentDescription = stringResource(R.string.more_options),
            modifier = Modifier
                .clip(RoundedCornerShape(1.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = LocalIndication.current,
                    onClick = {
                        onOpenActionSheet()
                    }
                )
                .padding(8.dp)
                .size(16.dp)
        )

        ChatMessageBranchSelector(
            node = node,
            onUpdate = onUpdate,
        )
    }

    // Translation dialog
    if (showTranslateDialog && onTranslate != null) {
        LanguageSelectionDialog(
            onLanguageSelected = { language ->
                showTranslateDialog = false
                onTranslate(message, language)
            },
            onClearTranslation = {
                showTranslateDialog = false
                onClearTranslation(message)
            },
            onDismissRequest = {
                showTranslateDialog = false
            },
        )
    }

    // Regenerate confirmation dialog
    RikkaConfirmDialog(
        show = showRegenerateConfirm,
        title = stringResource(R.string.regenerate),
        confirmText = stringResource(R.string.confirm),
        dismissText = stringResource(R.string.cancel),
        onConfirm = {
            showRegenerateConfirm = false
            onRegenerate()
        },
        onDismiss = { showRegenerateConfirm = false },
        text = { Text(stringResource(R.string.regenerate_confirm_message)) }
    )
}

@Composable
private fun SheetHeading() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(1.dp).height(26.dp).background(Rite.SilverLine.copy(alpha = 0.7f)))
        Spacer(Modifier.width(11.dp))
        Column {
            Text(
                text = "消　息",
                fontFamily = FontFamily.Serif,
                fontSize = 15.sp,
                letterSpacing = 4.sp,
                color = Rite.Silver,
            )
            Text(
                text = "MESSAGE · 择其一",
                fontFamily = FontFamily.Serif,
                fontSize = 9.5.sp,
                letterSpacing = 2.sp,
                color = Rite.SilverDim.copy(alpha = 0.62f),
            )
        }
    }
}

@Composable
private fun ActionRow(
    icon: ImageVector,
    label: String,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    val accent = if (danger) Rite.Error else Rite.SilverBlue
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(1.dp))
            .clickable { onClick() }
            .padding(horizontal = 4.dp, vertical = 12.dp),
    ) {
        Box(
            Modifier
                .width(1.dp)
                .height(20.dp)
                .background(accent.copy(alpha = if (danger) 0.8f else 0.32f))
        )
        Spacer(Modifier.width(12.dp))
        RiteGlyph(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(14.dp))
        Text(
            text = label,
            fontFamily = FontFamily.Serif,
            fontSize = 13.5.sp,
            letterSpacing = 0.6.sp,
            color = if (danger) Rite.Error else Rite.Silver,
        )
    }
}

@Composable
fun ChatMessageActionsSheet(
    message: UIMessage,
    model: Model?,
    onDelete: () -> Unit,
    onEdit: () -> Unit,
    onShare: () -> Unit,
    onFork: () -> Unit,
    onSelectAndCopy: () -> Unit,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    onWebViewPreview: () -> Unit,
    onClearThinking: (() -> Unit)? = null,
    onClearToolRecords: (() -> Unit)? = null,
    onRecall: () -> Unit = {},
    onDismissRequest: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Rite.Float,
        contentColor = Rite.Silver,
        shape = RoundedCornerShape(1.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 11.dp, bottom = 7.dp)
                    .width(42.dp)
                    .height(1.dp)
                    .background(Rite.SilverLine.copy(alpha = 0.42f))
            )
        },
        scrimColor = RiteScrim,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            SheetHeading()

            ActionRow(
                icon = HugeIcons.TextSelection,
                label = stringResource(R.string.select_and_copy),
            ) {
                    onDismissRequest()
                    onSelectAndCopy()
            }

            val hasTextContent = message.parts.filterIsInstance<UIMessagePart.Text>()
                .any { it.text.isNotBlank() }

            if (hasTextContent) {
                ActionRow(
                    icon = HugeIcons.WebDesign01,
                    label = stringResource(R.string.render_with_webview),
                ) {
                        onDismissRequest()
                        onWebViewPreview()
                }
            }

            ActionRow(
                icon = HugeIcons.Edit01,
                label = stringResource(R.string.edit),
            ) {
                    onDismissRequest()
                    onEdit()
            }

            ActionRow(
                icon = HugeIcons.Share04,
                label = stringResource(R.string.share),
            ) {
                onDismissRequest()
                onShare()
            }

            ActionRow(
                icon = HugeIcons.GitFork,
                label = stringResource(R.string.create_fork),
                ) {
                onDismissRequest()
                onFork()
            }

            if (onToggleFavorite != null) {
                ActionRow(
                    icon = HugeIcons.FavouriteCircle,
                    label = stringResource(
                        if (isFavorite) R.string.chat_message_remove_favorite
                        else R.string.chat_message_add_favorite
                    ),
                ) {
                    onDismissRequest()
                    onToggleFavorite()
                }
            }

            if (onClearThinking != null && message.parts.any { it is UIMessagePart.Reasoning }) {
                ActionRow(
                    icon = HugeIcons.Zap,
                    label = "删除思考链",
                ) {
                    onDismissRequest()
                    onClearThinking()
                }
            }

            if (onClearToolRecords != null && message.parts.any { it is UIMessagePart.Tool || it is UIMessagePart.ToolCall || it is UIMessagePart.ToolResult }) {
                ActionRow(
                    icon = HugeIcons.Refresh03,
                    label = "删除工具记录",
                ) {
                    onDismissRequest()
                    onClearToolRecords()
                }
            }

            if (message.role == MessageRole.USER && !message.orbisRecalled) {
                ActionRow(
                    icon = HugeIcons.Eraser,
                    label = "撤回",
                ) {
                        onDismissRequest()
                    onRecall()
                }
            }

            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .height(0.8.dp)
                    .background(Rite.Outline.copy(alpha = 0.9f))
            )

            ActionRow(
                icon = HugeIcons.Delete01,
                label = stringResource(R.string.delete),
                danger = true,
            ) {
                        onDismissRequest()
                onDelete()
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                ) {
                Box(
                    Modifier
                        .width(1.dp)
                        .height(18.dp)
                        .background(Rite.SilverDim.copy(alpha = 0.3f))
                        )
                Spacer(Modifier.width(10.dp))
                Column {
                        Text(
                        text = message.createdAt.toJavaLocalDateTime().toLocalString(),
                        fontFamily = FontFamily.Serif,
                        fontSize = 10.sp,
                        letterSpacing = 1.4.sp,
                        color = Rite.SilverDim.copy(alpha = 0.7f),
                        )
                    if (model != null) {
                        Text(
                            text = model.displayName,
                            fontFamily = FontFamily.Serif,
                            fontSize = 10.sp,
                            letterSpacing = 0.8.sp,
                            color = Rite.SilverDim.copy(alpha = 0.45f),
                        )
                }
            }
        }
    }
}
}
