/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.data.ai.transformers

import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessagePart

/**
 * Transforms VoiceMessage parts into Text parts for AI providers.
 * Voice messages are displayed as voice bubbles in the UI but sent as text to the AI.
 */
object VoiceMessageTransformer : InputMessageTransformer {
    override suspend fun transform(
        ctx: TransformerContext,
        messages: List<UIMessage>,
    ): List<UIMessage> {
        return messages.map { message ->
            message.copy(
                parts = message.parts.mapNotNull { part ->
                    when (part) {
                        is UIMessagePart.VoiceMessage -> {
                            if (part.transcript.isNotBlank()) {
                                UIMessagePart.Text(text = part.transcript)
                            } else if (message.role == me.rerere.ai.core.MessageRole.ASSISTANT) {
                                // 助手消息里的语音条只是 UI 附带的朗读音频，没有转写时
                                // 不往模型输入里塞 “[语音消息]”（原文已在同条消息的文本里）。
                                null
                            } else {
                                UIMessagePart.Text(text = "[语音消息]")
                            }
                        }
                        else -> part
                    }
                }
            )
        }
    }
}