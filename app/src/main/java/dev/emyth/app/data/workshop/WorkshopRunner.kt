/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.data.workshop

import dev.emyth.app.data.datastore.SettingsStore
import dev.emyth.app.data.datastore.findModelById
import dev.emyth.app.data.datastore.findProvider
import dev.emyth.app.data.datastore.getCurrentAssistant
import dev.emyth.app.data.datastore.getCurrentChatModel
import dev.emyth.app.data.repository.WorkshopRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import me.rerere.ai.core.MessageRole
import me.rerere.ai.provider.ProviderManager
import me.rerere.ai.provider.TextGenerationParams
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessagePart
import me.rerere.ai.ui.handleMessageChunk
import java.io.File
import kotlin.uuid.Uuid

/**
 * 工作间施工引擎。
 *
 * 从 WorkshopVM 抽出来，聊天页 AI 调工作间工具时也走同一条流水线：
 * 取当前助手和模型 -> 拼施工提示词 -> 流式生成 -> 回复落库。
 * 施工代码只在工作间的施工区里落盘，不进聊天页。
 */
class WorkshopRunner(
    private val repository: WorkshopRepository,
    private val settingsStore: SettingsStore,
    private val providerManager: ProviderManager,
) {

    suspend fun build(
        sessionId: String,
        input: String,
        attachments: List<File> = emptyList(),
        assistantId: Uuid? = null,
        modelId: Uuid? = null,
        onStream: (String) -> Unit = {},
    ): String = withContext(Dispatchers.IO) {
        val settings = settingsStore.settingsFlowRaw.first()
        val assistant = settings.assistants.find { it.id == assistantId }
            ?: settings.getCurrentAssistant()
        val model = modelId?.let { settings.findModelById(it) }
            ?: assistant.chatModelId?.let { settings.findModelById(it) }
            ?: settings.getCurrentChatModel()
            ?: settings.findModelById(settings.chatModelId)
            ?: error("还没有可用的对话模型，先去设置里选一个")
        val provider = model.findProvider(settings.providers)
            ?: error("找不到模型对应的服务商，检查模型列表是否已被删除")

        val history = repository.getMessages(sessionId)
        val transcript = history
            .filter { it.role == "user" || it.role == "assistant" }
            .joinToString("\n\n") { message ->
                val speaker = if (message.role == "user") "我" else "你"
                "$speaker：${message.content.take(1500)}"
            }
            .takeLast(6000)

        val prompt = buildString {
            if (transcript.isNotBlank()) {
                appendLine("【本次施工已有对话】")
                appendLine(transcript)
                appendLine()
            }
            appendLine("【本次要求】")
            append(input)
            if (attachments.isNotEmpty()) {
                appendLine()
                appendLine()
                appendLine("【本次附件】")
                attachments.forEach { file ->
                    appendLine("- ${file.name}（${file.absolutePath}）")
                }
            }
        }

        val parts = buildList<UIMessagePart> {
            add(UIMessagePart.Text(prompt))
            attachments
                .filter { it.extension.lowercase() in IMAGE_EXTS }
                .forEach { add(UIMessagePart.Image(url = "file://${it.absolutePath}")) }
        }

        val systemPrompt = buildString {
            if (assistant.systemPrompt.isNotBlank()) {
                appendLine(assistant.systemPrompt.trim())
                appendLine()
            }
            append(WorkshopBlueprint.TEXT)
        }

        val providerImpl = providerManager.getProviderByType(provider)
        val baseMessages = listOf(
            UIMessage.system(systemPrompt),
            UIMessage(
                role = MessageRole.USER,
                parts = parts,
            ),
        )
        val params = TextGenerationParams(
            model = model,
            temperature = assistant.temperature,
            topP = assistant.topP,
            maxTokens = assistant.maxTokens ?: 8192,
            reasoningLevel = assistant.reasoningLevel,
            customHeaders = buildList {
                addAll(assistant.customHeaders)
                addAll(model.customHeaders)
            },
            customBody = buildList {
                addAll(assistant.customBodies)
                addAll(model.customBodies)
            },
        )

        var messages = baseMessages
        var streamed = ""
        if (assistant.streamOutput) {
            providerImpl.streamText(
                providerSetting = provider,
                messages = baseMessages,
                params = params,
            ).collect { chunk ->
                messages = messages.handleMessageChunk(chunk = chunk, model = model)
                val text = messages.last().toText()
                if (text != streamed) {
                    streamed = text
                    onStream(text)
                }
            }
        } else {
            val chunk = providerImpl.generateText(
                providerSetting = provider,
                messages = baseMessages,
                params = params,
            )
            messages = messages.handleMessageChunk(chunk = chunk, model = model)
        }
        messages.lastOrNull { it.role == MessageRole.ASSISTANT }?.toText()?.trim().orEmpty()
            .ifBlank { error("模型返回了空内容") }
    }

    companion object {
        private val IMAGE_EXTS = setOf("png", "jpg", "jpeg", "webp", "gif", "bmp")
    }
}
