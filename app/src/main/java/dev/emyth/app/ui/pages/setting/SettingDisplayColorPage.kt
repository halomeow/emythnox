/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.pages.setting

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.emyth.app.data.datastore.DisplaySetting
import dev.emyth.app.ui.components.nav.BackButton
import dev.emyth.app.ui.components.ui.CardGroup
import dev.emyth.app.ui.components.ui.ColorPickerDialog
import dev.emyth.app.ui.components.ui.toComposeColor
import dev.emyth.app.ui.theme.CustomColors
import dev.emyth.app.utils.plus
import org.koin.androidx.compose.koinViewModel
import androidx.compose.material3.TopAppBar
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import dev.emyth.app.ui.theme.Rite
import dev.emyth.app.ui.components.rite.GhostKey

@Composable
fun SettingDisplayColorPage(vm: SettingVM = koinViewModel()) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    var displaySetting by remember(settings) { mutableStateOf(settings.displaySetting) }

    fun updateDisplaySetting(setting: DisplaySetting) {
        displaySetting = setting
        vm.updateSettings(settings.copy(displaySetting = setting))
    }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    var showChatTextColorPicker by remember { mutableStateOf(false) }
    var showGlobalTextColorPicker by remember { mutableStateOf(false) }
    var showUserBubbleColorPicker by remember { mutableStateOf(false) }
    var showAssistantBubbleColorPicker by remember { mutableStateOf(false) }
    var showQuoteColorPicker by remember { mutableStateOf(false) }
    var showThinkingBubbleColorPicker by remember { mutableStateOf(false) }
    var showChatBackgroundColorPicker by remember { mutableStateOf(false) }
    var showPrimaryColorPicker by remember { mutableStateOf(false) }
    var showInputFieldColorPicker by remember { mutableStateOf(false) }
    var showNicknameColorPicker by remember { mutableStateOf(false) }
    var showGreetingColorPicker by remember { mutableStateOf(false) }
    var showErrorTextColorPicker by remember { mutableStateOf(false) }
    var showMessageTimeColorPicker by remember { mutableStateOf(false) }
    var showThinkingLabelColorPicker by remember { mutableStateOf(false) }
    var showTokenUsageColorPicker by remember { mutableStateOf(false) }
    var showChatAssistantNameColorPicker by remember { mutableStateOf(false) }
    var showChatUserNameColorPicker by remember { mutableStateOf(false) }

    if (showChatTextColorPicker) {
        ColorPickerDialog(
            initialColor = displaySetting.chatTextColor,
            defaultColor = MaterialTheme.colorScheme.onSurface,
            onConfirm = { updateDisplaySetting(displaySetting.copy(chatTextColor = it)) },
            onDismiss = { showChatTextColorPicker = false }
        )
    }
    if (showNicknameColorPicker) {
        ColorPickerDialog(
            initialColor = displaySetting.nicknameColor,
            defaultColor = Rite.Silver,
            onConfirm = { updateDisplaySetting(displaySetting.copy(nicknameColor = it)) },
            onDismiss = { showNicknameColorPicker = false }
        )
    }
    if (showThinkingLabelColorPicker) {
        ColorPickerDialog(
            initialColor = displaySetting.thinkingLabelColor,
            defaultColor = MaterialTheme.colorScheme.secondary,
            onConfirm = { updateDisplaySetting(displaySetting.copy(thinkingLabelColor = it)) },
            onDismiss = { showThinkingLabelColorPicker = false }
        )
    }
    if (showTokenUsageColorPicker) {
        ColorPickerDialog(
            initialColor = displaySetting.tokenUsageColor,
            defaultColor = MaterialTheme.colorScheme.secondary,
            onConfirm = { updateDisplaySetting(displaySetting.copy(tokenUsageColor = it)) },
            onDismiss = { showTokenUsageColorPicker = false }
        )
    }
    if (showMessageTimeColorPicker) {
        ColorPickerDialog(
            initialColor = displaySetting.messageTimeColor,
            defaultColor = Rite.SilverDim,
            onConfirm = { updateDisplaySetting(displaySetting.copy(messageTimeColor = it)) },
            onDismiss = { showMessageTimeColorPicker = false }
        )
    }
    if (showChatAssistantNameColorPicker) {
        ColorPickerDialog(
            initialColor = displaySetting.chatAssistantNameColor,
            defaultColor = Rite.Silver,
            onConfirm = { updateDisplaySetting(displaySetting.copy(chatAssistantNameColor = it)) },
            onDismiss = { showChatAssistantNameColorPicker = false }
        )
    }
    if (showChatUserNameColorPicker) {
        ColorPickerDialog(
            initialColor = displaySetting.chatUserNameColor,
            defaultColor = Rite.Silver,
            onConfirm = { updateDisplaySetting(displaySetting.copy(chatUserNameColor = it)) },
            onDismiss = { showChatUserNameColorPicker = false }
        )
    }
    if (showErrorTextColorPicker) {
        ColorPickerDialog(
            initialColor = displaySetting.errorTextColor,
            defaultColor = Rite.Error,
            onConfirm = { updateDisplaySetting(displaySetting.copy(errorTextColor = it)) },
            onDismiss = { showErrorTextColorPicker = false }
        )
    }
    if (showGreetingColorPicker) {
        ColorPickerDialog(
            initialColor = displaySetting.greetingColor,
            defaultColor = Rite.SilverDim,
            onConfirm = { updateDisplaySetting(displaySetting.copy(greetingColor = it)) },
            onDismiss = { showGreetingColorPicker = false }
        )
    }
    if (showGlobalTextColorPicker) {
        ColorPickerDialog(
            initialColor = displaySetting.globalTextColor,
            defaultColor = MaterialTheme.colorScheme.background,
            onConfirm = { updateDisplaySetting(displaySetting.copy(globalTextColor = it)) },
            onDismiss = { showGlobalTextColorPicker = false }
        )
    }
    if (showUserBubbleColorPicker) {
        ColorPickerDialog(
            initialColor = displaySetting.userBubbleColor,
            defaultColor = Rite.Panel,
            onConfirm = { updateDisplaySetting(displaySetting.copy(userBubbleColor = it)) },
            onDismiss = { showUserBubbleColorPicker = false }
        )
    }
    if (showAssistantBubbleColorPicker) {
        ColorPickerDialog(
            initialColor = displaySetting.assistantBubbleColor,
            defaultColor = Rite.Panel,
            onConfirm = { updateDisplaySetting(displaySetting.copy(assistantBubbleColor = it)) },
            onDismiss = { showAssistantBubbleColorPicker = false }
        )
    }
    if (showQuoteColorPicker) {
        ColorPickerDialog(
            initialColor = displaySetting.quoteColor,
            defaultColor = MaterialTheme.colorScheme.onSurfaceVariant,
            onConfirm = { updateDisplaySetting(displaySetting.copy(quoteColor = it)) },
            onDismiss = { showQuoteColorPicker = false }
        )
    }
    if (showThinkingBubbleColorPicker) {
        ColorPickerDialog(
            initialColor = displaySetting.thinkingBubbleColor,
            defaultColor = Rite.Panel,
            onConfirm = { updateDisplaySetting(displaySetting.copy(thinkingBubbleColor = it)) },
            onDismiss = { showThinkingBubbleColorPicker = false }
        )
    }
    if (showChatBackgroundColorPicker) {
        ColorPickerDialog(
            initialColor = displaySetting.chatBackgroundColor,
            defaultColor = MaterialTheme.colorScheme.background,
            onConfirm = { updateDisplaySetting(displaySetting.copy(chatBackgroundColor = it)) },
            onDismiss = { showChatBackgroundColorPicker = false }
        )
    }
    if (showPrimaryColorPicker) {
        ColorPickerDialog(
            initialColor = displaySetting.primaryColor,
            defaultColor = MaterialTheme.colorScheme.primary,
            onConfirm = { updateDisplaySetting(displaySetting.copy(primaryColor = it)) },
            onDismiss = { showPrimaryColorPicker = false }
        )
    }
    if (showInputFieldColorPicker) {
        ColorPickerDialog(
            initialColor = displaySetting.inputFieldColor,
            defaultColor = Rite.Void,
            onConfirm = { updateDisplaySetting(displaySetting.copy(inputFieldColor = it)) },
            onDismiss = { showInputFieldColorPicker = false }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(
                    color = Rite.Silver,
                    fontFamily = FontFamily.Serif,
                    letterSpacing = 2.5.sp,
                    fontSize = 14.sp,
                    text = "颜色自定义"
                ) },
                navigationIcon = { BackButton() },
                colors = CustomColors.topBarColors
            )
        },
        modifier = Modifier,
        containerColor = CustomColors.topBarColors.containerColor
    ) { contentPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding + PaddingValues(8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                CardGroup(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    title = { Text(
                    color = Rite.Silver,
                    fontFamily = FontFamily.Serif,
                    letterSpacing = 2.5.sp,
                    fontSize = 14.sp,
                    text = "颜色自定义"
                ) },
                ) {
                    item(
                        headlineContent = { Text("聊天正文颜色") },
                        trailingContent = {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .background(
                                            displaySetting.chatTextColor?.let { it.toComposeColor() } ?: Color.Gray,
                                            RoundedCornerShape(1.dp)
                                        )
                                )
                                GhostKey(text = "自定义", onClick = { showChatTextColorPicker = true })
                                if (displaySetting.chatTextColor != null) {
                                    GhostKey(text = "重置", onClick = { updateDisplaySetting(displaySetting.copy(chatTextColor = null)) })
                                }
                            }
                        },
                    )
                    item(
                        headlineContent = { Text("侧栏昵称颜色") },
                        trailingContent = {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .background(
                                            displaySetting.nicknameColor?.let { it.toComposeColor() } ?: Rite.Silver,
                                            RoundedCornerShape(1.dp)
                                        )
                                )
                                GhostKey(text = "自定义", onClick = { showNicknameColorPicker = true })
                                if (displaySetting.nicknameColor != null) {
                                    GhostKey(text = "重置", onClick = { updateDisplaySetting(displaySetting.copy(nicknameColor = null)) })
                                }
                            }
                        },
                    )
                    item(
                        headlineContent = { Text("侧栏欢迎语颜色") },
                        trailingContent = {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .background(
                                            displaySetting.greetingColor?.let { it.toComposeColor() } ?: Rite.SilverDim,
                                            RoundedCornerShape(1.dp)
                                        )
                                )
                                GhostKey(text = "自定义", onClick = { showGreetingColorPicker = true })
                                if (displaySetting.greetingColor != null) {
                                    GhostKey(text = "重置", onClick = { updateDisplaySetting(displaySetting.copy(greetingColor = null)) })
                                }
                            }
                        },
                    )
                    item(
                        headlineContent = { Text("思考时长文字颜色") },
                        supportingContent = { Text("「思考了 N 秒」这一行") },
                        trailingContent = {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .background(
                                            displaySetting.thinkingLabelColor?.let { it.toComposeColor() }
                                                ?: MaterialTheme.colorScheme.secondary,
                                            RoundedCornerShape(1.dp)
                                        )
                                )
                                GhostKey(text = "自定义", onClick = { showThinkingLabelColorPicker = true })
                                if (displaySetting.thinkingLabelColor != null) {
                                    GhostKey(text = "重置", onClick = { updateDisplaySetting(displaySetting.copy(thinkingLabelColor = null)) })
                                }
                            }
                        },
                    )
                    item(
                        headlineContent = { Text("用量统计文字颜色") },
                        supportingContent = { Text("消息下方 token / 速度那一排") },
                        trailingContent = {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .background(
                                            displaySetting.tokenUsageColor?.let { it.toComposeColor() }
                                                ?: MaterialTheme.colorScheme.secondary,
                                            RoundedCornerShape(1.dp)
                                        )
                                )
                                GhostKey(text = "自定义", onClick = { showTokenUsageColorPicker = true })
                                if (displaySetting.tokenUsageColor != null) {
                                    GhostKey(text = "重置", onClick = { updateDisplaySetting(displaySetting.copy(tokenUsageColor = null)) })
                                }
                            }
                        },
                    )
                    item(
                        headlineContent = { Text("聊天页助手名字颜色") },
                        supportingContent = { Text("左上角助手名称与模型名") },
                        trailingContent = {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .background(
                                            displaySetting.chatAssistantNameColor?.let { it.toComposeColor() } ?: Rite.Silver,
                                            RoundedCornerShape(1.dp)
                                        )
                                )
                                GhostKey(text = "自定义", onClick = { showChatAssistantNameColorPicker = true })
                                if (displaySetting.chatAssistantNameColor != null) {
                                    GhostKey(text = "重置", onClick = { updateDisplaySetting(displaySetting.copy(chatAssistantNameColor = null)) })
                                }
                            }
                        },
                    )
                    item(
                        headlineContent = { Text("聊天页用户昵称颜色") },
                        supportingContent = { Text("右上角用户名字") },
                        trailingContent = {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .background(
                                            displaySetting.chatUserNameColor?.let { it.toComposeColor() } ?: Rite.Silver,
                                            RoundedCornerShape(1.dp)
                                        )
                                )
                                GhostKey(text = "自定义", onClick = { showChatUserNameColorPicker = true })
                                if (displaySetting.chatUserNameColor != null) {
                                    GhostKey(text = "重置", onClick = { updateDisplaySetting(displaySetting.copy(chatUserNameColor = null)) })
                                }
                            }
                        },
                    )
                    item(
                        headlineContent = { Text("消息时间颜色") },
                        supportingContent = { Text("聊天里名字下方那行时间") },
                        trailingContent = {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .background(
                                            displaySetting.messageTimeColor?.let { it.toComposeColor() } ?: Rite.SilverDim,
                                            RoundedCornerShape(1.dp)
                                        )
                                )
                                GhostKey(text = "自定义", onClick = { showMessageTimeColorPicker = true })
                                if (displaySetting.messageTimeColor != null) {
                                    GhostKey(text = "重置", onClick = { updateDisplaySetting(displaySetting.copy(messageTimeColor = null)) })
                                }
                            }
                        },
                    )
                    item(
                        headlineContent = { Text("危险/报错文字颜色") },
                        supportingContent = { Text("删除、错误提示等") },
                        trailingContent = {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .background(
                                            displaySetting.errorTextColor?.let { it.toComposeColor() } ?: Rite.Error,
                                            RoundedCornerShape(1.dp)
                                        )
                                )
                                GhostKey(text = "自定义", onClick = { showErrorTextColorPicker = true })
                                if (displaySetting.errorTextColor != null) {
                                    GhostKey(text = "重置", onClick = { updateDisplaySetting(displaySetting.copy(errorTextColor = null)) })
                                }
                            }
                        },
                    )
                    item(
                        headlineContent = { Text("全局字体颜色") },
                        trailingContent = {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .background(
                                            displaySetting.globalTextColor?.let { it.toComposeColor() } ?: Color.Gray,
                                            RoundedCornerShape(1.dp)
                                        )
                                )
                                GhostKey(text = "自定义", onClick = { showGlobalTextColorPicker = true })
                                if (displaySetting.globalTextColor != null) {
                                    GhostKey(text = "重置", onClick = { updateDisplaySetting(displaySetting.copy(globalTextColor = null)) })
                                }
                            }
                        },
                    )
                    item(
                        headlineContent = { Text("用户气泡颜色") },
                        supportingContent = { Text("自定义用户消息气泡背景色") },
                        trailingContent = {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .background(
                                            displaySetting.userBubbleColor?.let { it.toComposeColor() } ?: Rite.Panel,
                                            RoundedCornerShape(1.dp)
                                        )
                                )
                                GhostKey(text = "自定义", onClick = { showUserBubbleColorPicker = true })
                                if (displaySetting.userBubbleColor != null) {
                                    GhostKey(text = "重置", onClick = { updateDisplaySetting(displaySetting.copy(userBubbleColor = null)) })
                                }
                            }
                        },
                    )
                    item(
                        headlineContent = { Text("AI气泡颜色") },
                        supportingContent = { Text("自定义AI消息气泡背景色") },
                        trailingContent = {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .background(
                                            displaySetting.assistantBubbleColor?.let { it.toComposeColor() } ?: Rite.Panel,
                                            RoundedCornerShape(1.dp)
                                        )
                                )
                                GhostKey(text = "自定义", onClick = { showAssistantBubbleColorPicker = true })
                                if (displaySetting.assistantBubbleColor != null) {
                                    GhostKey(text = "重置", onClick = { updateDisplaySetting(displaySetting.copy(assistantBubbleColor = null)) })
                                }
                            }
                        },
                    )
                    item(
                        headlineContent = { Text("引用颜色") },
                        supportingContent = { Text("自定义引用块与引用条的颜色") },
                        trailingContent = {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .background(
                                            displaySetting.quoteColor?.let { it.toComposeColor() } ?: MaterialTheme.colorScheme.onSurfaceVariant,
                                            RoundedCornerShape(1.dp)
                                        )
                                )
                                GhostKey(text = "自定义", onClick = { showQuoteColorPicker = true })
                                if (displaySetting.quoteColor != null) {
                                    GhostKey(text = "重置", onClick = { updateDisplaySetting(displaySetting.copy(quoteColor = null)) })
                                }
                            }
                        },
                    )
                    item(
                        headlineContent = { Text("思维链气泡颜色") },
                        trailingContent = {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .background(
                                            displaySetting.thinkingBubbleColor?.let { it.toComposeColor() } ?: Color.Gray,
                                            RoundedCornerShape(1.dp)
                                        )
                                )
                                GhostKey(text = "自定义", onClick = { showThinkingBubbleColorPicker = true })
                                if (displaySetting.thinkingBubbleColor != null) {
                                    GhostKey(text = "重置", onClick = { updateDisplaySetting(displaySetting.copy(thinkingBubbleColor = null)) })
                                }
                            }
                        },
                    )
                    item(
                        headlineContent = { Text("聊天背景色") },
                        supportingContent = { Text("有背景图时图片优先") },
                        trailingContent = {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .background(
                                            displaySetting.chatBackgroundColor?.let { it.toComposeColor() } ?: Color.Gray,
                                            RoundedCornerShape(1.dp)
                                        )
                                )
                                GhostKey(text = "自定义", onClick = { showChatBackgroundColorPicker = true })
                                if (displaySetting.chatBackgroundColor != null) {
                                    GhostKey(text = "重置", onClick = { updateDisplaySetting(displaySetting.copy(chatBackgroundColor = null)) })
                                }
                            }
                        },
                    )
                    item(
                        headlineContent = { Text("主色调（按钮/链接）") },
                        trailingContent = {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .background(
                                            displaySetting.primaryColor?.let { it.toComposeColor() } ?: MaterialTheme.colorScheme.primary,
                                            RoundedCornerShape(1.dp)
                                        )
                                )
                                GhostKey(text = "自定义", onClick = { showPrimaryColorPicker = true })
                                if (displaySetting.primaryColor != null) {
                                    GhostKey(text = "重置", onClick = { updateDisplaySetting(displaySetting.copy(primaryColor = null)) })
                                }
                            }
                        },
                    )
                    item(
                        headlineContent = { Text("输入框背景颜色") },
                        supportingContent = { Text("有背景图时图片优先") },
                        trailingContent = {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .background(
                                            displaySetting.inputFieldColor?.let { it.toComposeColor() } ?: Rite.Void,
                                            RoundedCornerShape(1.dp)
                                        )
                                )
                                GhostKey(text = "自定义", onClick = { showInputFieldColorPicker = true })
                                if (displaySetting.inputFieldColor != null) {
                                    GhostKey(text = "重置", onClick = { updateDisplaySetting(displaySetting.copy(inputFieldColor = null)) })
                                }
                            }
                        },
                    )
                }
            }
        }
    }
}