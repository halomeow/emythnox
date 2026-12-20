/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.pages.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.emyth.app.R
import dev.emyth.app.data.model.MessageNode
import dev.emyth.app.ui.components.rite.RiteGlyph
import dev.emyth.app.ui.components.rite.RiteSeal
import dev.emyth.app.ui.components.rite.clickableNoRipple
import dev.emyth.app.ui.theme.Rite
import dev.emyth.app.ui.theme.RiteCtl
import me.rerere.ai.core.MessageRole
import kotlin.uuid.Uuid
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.Cancel01
import me.rerere.hugeicons.stroke.Search01
import me.rerere.hugeicons.stroke.Time02

/** 聊天页顶部的一行入口：无边框，只有一枚旧钟与一行字。 */
@Composable
fun ArchivedHistoryEntry(
    count: Int,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickableNoRipple(onClick)
            .padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RiteGlyph(
            imageVector = HugeIcons.Time02,
            size = 15.dp,
            tint = Rite.SilverDim.copy(alpha = 0.75f),
        )
        Column(
            modifier = Modifier.padding(start = 8.dp),
        ) {
            Text(
                text = stringResource(R.string.chat_archive_entry, count),
                color = Rite.SilverDim,
                fontFamily = FontFamily.Serif,
                fontSize = 12.sp,
                letterSpacing = 1.2.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.chat_archive_entry_hint),
                color = Rite.SilverDim.copy(alpha = 0.42f),
                fontFamily = FontFamily.Serif,
                fontSize = 9.sp,
                letterSpacing = 1.2.sp,
                maxLines = 1,
            )
        }
    }
}

/**
 * 压缩前的历史面板。全屏、无边框，只读不写：
 * 这些节点已经不在 messageNodes 里，不会送进模型，也不会被编辑/删除按钮影响。
 */
@Composable
fun ChatArchiveDialog(
    nodes: List<MessageNode>,
    onDismiss: () -> Unit,
    focusNodeId: Uuid? = null,
) {
    var query by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    // 跟聊天页一样跳过 [SKIP] / 主动消息上下文 / 语音唤醒这些内部占位
    val visibleNodes = remember(nodes) {
        nodes.filter { node ->
            val msg = node.currentMessage
            val text = msg.toText().trim()
            !(msg.role == MessageRole.ASSISTANT && text == "[SKIP]") &&
                !(msg.role == MessageRole.USER && text.contains("[主动消息上下文]")) &&
                !(msg.role == MessageRole.SYSTEM && text.contains("[语音唤醒]"))
        }
    }
    val filtered = remember(visibleNodes, query) {
        val q = query.trim()
        if (q.isEmpty()) visibleNodes
        else visibleNodes.filter { it.currentMessage.toText().contains(q, ignoreCase = true) }
    }

    // 从全局搜索点进来：直接滚到命中的那一条
    LaunchedEffect(focusNodeId) {
        if (focusNodeId != null) {
            val index = visibleNodes.indexOfFirst { it.id == focusNodeId }
            if (index >= 0) listState.scrollToItem(index)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Rite.Ink,
            contentColor = Rite.Silver,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 16.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.chat_archive_title),
                            color = Rite.Silver,
                            fontFamily = FontFamily.Serif,
                            fontSize = 17.sp,
                            letterSpacing = 3.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(R.string.chat_archive_subtitle, visibleNodes.size),
                            color = Rite.SilverDim.copy(alpha = 0.42f),
                            fontFamily = FontFamily.Serif,
                            fontSize = 9.sp,
                            letterSpacing = 1.2.sp,
                            maxLines = 1,
                        )
                    }
                    RiteSeal(
                        imageVector = HugeIcons.Cancel01,
                        onClick = onDismiss,
                        size = 17.dp,
                        tint = Rite.SilverDim,
                    )
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    placeholder = {
                        Text(
                            text = stringResource(R.string.chat_archive_search_hint),
                            color = Rite.SilverDim.copy(alpha = 0.32f),
                            fontFamily = FontFamily.Serif,
                            fontSize = 12.sp,
                        )
                    },
                    leadingIcon = {
                        RiteGlyph(
                            imageVector = HugeIcons.Search01,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(1.dp),
                    colors = RiteCtl.outlined(),
                )

                if (filtered.isEmpty()) {
                    Text(
                        text = stringResource(R.string.chat_archive_empty),
                        color = Rite.SilverDim.copy(alpha = 0.45f),
                        fontFamily = FontFamily.Serif,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 32.dp).fillMaxWidth(),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentPadding = PaddingValues(top = 6.dp, bottom = 48.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    itemsIndexed(
                        items = filtered,
                        key = { _, node -> node.id.toString() },
                    ) { _, node ->
                        ArchivedMessageRow(node = node)
                    }
                }
            }
        }
    }
}

@Composable
private fun ArchivedMessageRow(node: MessageNode) {
    val message = node.currentMessage
    val roleLabel = when (message.role) {
        MessageRole.USER -> stringResource(R.string.chat_archive_role_user)
        MessageRole.ASSISTANT -> stringResource(R.string.chat_archive_role_assistant)
        MessageRole.SYSTEM -> stringResource(R.string.chat_archive_role_system)
        MessageRole.TOOL -> stringResource(R.string.chat_archive_role_tool)
    }
    val isUser = message.role == MessageRole.USER
    val text = remember(message) { message.toText().trim() }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
    ) {
        Text(
            text = roleLabel,
            color = Rite.SilverDim.copy(alpha = 0.4f),
            fontFamily = FontFamily.Serif,
            fontSize = 9.sp,
            letterSpacing = 1.4.sp,
            modifier = Modifier.padding(bottom = 3.dp),
        )
        Text(
            text = text.ifBlank { "[...]" },
            color = Rite.Silver.copy(alpha = 0.9f),
            fontFamily = FontFamily.Serif,
            fontSize = 13.sp,
            lineHeight = 20.sp,
            modifier = Modifier.fillMaxWidth(0.92f),
        )
    }
}
