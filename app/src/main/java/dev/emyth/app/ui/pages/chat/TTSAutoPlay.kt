/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.pages.chat

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import me.rerere.ai.core.MessageRole
import dev.emyth.app.data.datastore.Settings
import dev.emyth.app.data.model.Conversation
import dev.emyth.app.service.VoiceCallService
import me.rerere.ai.ui.UIMessagePart
import dev.emyth.app.ui.context.LocalTTSState
import dev.emyth.app.utils.extractQuotedContentAsText

@Composable
fun TTSAutoPlay(vm: ChatVM, setting: Settings, conversation: Conversation) {
    // Auto-play TTS after generation completes
    val tts = LocalTTSState.current
    val currentConversation by rememberUpdatedState(conversation)
    val updatedSetting by rememberUpdatedState(setting)
    LaunchedEffect(Unit) {
        vm.generationDoneFlow.collect { conversationId ->
            if (updatedSetting.displaySetting.autoPlayTTSAfterGeneration) {
                val lastMessage = currentConversation.currentMessages.lastOrNull()
                if (lastMessage != null && lastMessage.role == MessageRole.ASSISTANT && !VoiceCallService.isRunning()) {
                    // 通话已生成/播放过语音（语音条或工具语音）时不再自动朗读，
                    // 挂断后语音条仍可手动点播，但不自动再响一遍。
                    val hasVoiceAudio = lastMessage.parts.any {
                        it is UIMessagePart.VoiceMessage ||
                            (it is UIMessagePart.Tool && it.toolName == "text_to_speech")
                    }
                    if (hasVoiceAudio) return@collect
                    val text = lastMessage.toText()
                    val textToSpeak = if (updatedSetting.displaySetting.ttsOnlyReadQuoted) {
                        text.extractQuotedContentAsText() ?: text
                    } else {
                        text
                    }
                    if (textToSpeak.isNotBlank()) {
                        tts.speak(textToSpeak)
                    }
                }
            }
        }
    }
}
