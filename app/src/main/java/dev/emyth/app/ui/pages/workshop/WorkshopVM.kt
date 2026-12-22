/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.pages.workshop

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.emyth.app.data.datastore.SettingsStore
import dev.emyth.app.data.datastore.findModelById
import dev.emyth.app.data.datastore.findProvider
import dev.emyth.app.data.datastore.getCurrentAssistant
import dev.emyth.app.data.datastore.getCurrentChatModel
import dev.emyth.app.data.model.Assistant
import dev.emyth.app.data.db.entity.WorkshopMessageEntity
import dev.emyth.app.data.db.entity.WorkshopSessionEntity
import dev.emyth.app.data.repository.WorkshopRepository
import dev.emyth.app.data.workshop.WorkshopBlueprint
import dev.emyth.app.data.workshop.WorkshopPromptPack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.rerere.ai.core.MessageRole
import me.rerere.ai.core.ReasoningLevel
import me.rerere.ai.provider.Model
import me.rerere.ai.provider.ProviderManager
import me.rerere.ai.provider.ProviderSetting
import me.rerere.ai.provider.TextGenerationParams
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessagePart
import me.rerere.ai.ui.handleMessageChunk
import java.io.File
import java.util.UUID
import kotlin.uuid.Uuid

private const val TAG = "WorkshopVM"

private val IMAGE_EXTS = setOf("png", "jpg", "jpeg", "webp", "gif", "bmp")

data class WorkshopUiState(
    val sessions: List<WorkshopSessionEntity> = emptyList(),
    val currentSessionId: String? = null,
    val messages: List<WorkshopMessageEntity> = emptyList(),
    val files: List<File> = emptyList(),
    val attachments: List<File> = emptyList(),
    val promptPacks: List<WorkshopPromptPack> = emptyList(),
    val sending: Boolean = false,
    val streaming: String = "",
    val notice: String? = null,
    val error: String? = null,
    // 工坊自己的一套「用哪个助手、哪个模型」；和聊天页互不干扰
    val assistants: List<Assistant> = emptyList(),
    val providers: List<ProviderSetting> = emptyList(),
    val assistantId: Uuid? = null,
    val modelId: Uuid? = null,
)

/**
 * 工作间：每张施工单是一个独立对话，产出直接落文件区。
 */
class WorkshopVM(
    private val context: Application,
    private val repository: WorkshopRepository,
    private val settingsStore: SettingsStore,
    private val providerManager: ProviderManager,
) : ViewModel() {

    private val _state = MutableStateFlow(WorkshopUiState())
    val state = _state.asStateFlow()

    private var messageJob: Job? = null
    private var sendJob: Job? = null

    init {
        viewModelScope.launch {
            repository.sessions.collect { sessions ->
                _state.update { it.copy(sessions = sessions) }
                val current = _state.value.currentSessionId
                if (current == null || sessions.none { it.id == current }) {
                    sessions.firstOrNull()?.let { selectSession(it.id) }
                        ?: _state.update { it.copy(currentSessionId = null, messages = emptyList(), files = emptyList()) }
                }
            }
        }
        viewModelScope.launch {
            settingsStore.settingsFlow.collect { settings ->
                val current = _state.value
                val assistant = settings.assistants.find { it.id == current.assistantId }
                    ?: settings.getCurrentAssistant()
                val modelId = current.modelId?.takeIf { id -> settings.findModelById(id) != null }
                    ?: assistant.chatModelId?.takeIf { id -> settings.findModelById(id) != null }
                    ?: settings.chatModelId
                _state.update {
                    it.copy(
                        promptPacks = settings.workshopPromptPacks,
                        assistants = settings.assistants,
                        providers = settings.providers,
                        assistantId = assistant.id,
                        modelId = modelId,
                    )
                }
            }
        }
    }

    fun selectAssistant(assistant: Assistant) {
        _state.update { it.copy(assistantId = assistant.id) }
    }

    fun selectModel(model: Model) {
        _state.update { it.copy(modelId = model.id) }
    }

    fun selectSession(sessionId: String) {
        _state.update {
            it.copy(
                currentSessionId = sessionId,
                messages = emptyList(),
                files = emptyList(),
                attachments = emptyList(),
            )
        }
        messageJob?.cancel()
        messageJob = viewModelScope.launch {
            repository.messages(sessionId).collect { messages ->
                _state.update { it.copy(messages = messages) }
            }
        }
        refreshFiles()
    }

    fun newSession() {
        viewModelScope.launch {
            val session = repository.createSession()
            selectSession(session.id)
        }
    }

    fun renameSession(sessionId: String, title: String) {
        if (title.isBlank()) return
        viewModelScope.launch { repository.renameSession(sessionId, title.trim()) }
    }

    fun deleteSession(sessionId: String) {
        viewModelScope.launch {
            repository.deleteSession(sessionId)
            if (_state.value.currentSessionId == sessionId) {
                _state.update { it.copy(currentSessionId = null, messages = emptyList(), files = emptyList()) }
            }
        }
    }

    fun clearCurrentMessages() {
        val sessionId = _state.value.currentSessionId ?: return
        viewModelScope.launch {
            repository.clearMessages(sessionId)
            _state.update { it.copy(notice = "已清空这一单的对话") }
        }
    }

    fun deleteMessage(messageId: String) {
        viewModelScope.launch { repository.deleteMessage(messageId) }
    }

    fun send(text: String) {
        val sessionId = _state.value.currentSessionId ?: return
        val content = text.trim()
        val pending = _state.value.attachments
        if ((content.isBlank() && pending.isEmpty()) || _state.value.sending) return
        sendJob?.cancel()
        sendJob = viewModelScope.launch {
            _state.update { it.copy(sending = true, streaming = "", error = null, attachments = emptyList()) }
            try {
                val stored = if (pending.isEmpty()) {
                    content
                } else {
                    buildString {
                        if (content.isNotBlank()) {
                            appendLine(content)
                            appendLine()
                        }
                        append("【附件】" + pending.joinToString("、") { it.name })
                    }
                }
                repository.addMessage(sessionId, "user", stored)
                val reply = generateReply(sessionId, stored, pending)
                repository.addMessage(sessionId, "assistant", reply)
                refreshFiles()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "send failed", e)
                _state.update { it.copy(error = e.message ?: "生成失败，检查模型和服务商配置") }
            } finally {
                _state.update { it.copy(sending = false, streaming = "") }
            }
        }
    }

    fun stop() {
        // 中断本轮生成：取消发送任务，回复不落库
        sendJob?.cancel()
    }

    /** 相册图片 / 任意附件都先复制进本单的 attachments/，再随下一条消息一起发 */
    fun addAttachments(uris: List<Uri>) {
        val sessionId = _state.value.currentSessionId ?: return
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val copied = repository.copyAttachments(sessionId, context.contentResolver, uris)
            if (copied.isEmpty()) {
                _state.update { it.copy(error = "附件没读出来，换个文件再试") }
                return@launch
            }
            _state.update { it.copy(attachments = it.attachments + copied) }
            refreshFiles()
        }
    }

    fun removeAttachment(file: File) {
        _state.update { it.copy(attachments = it.attachments - file) }
    }

    fun addPromptPack(title: String, content: String) {
        val t = title.trim()
        val c = content.trim()
        if (t.isBlank() || c.isBlank()) return
        viewModelScope.launch {
            settingsStore.update { settings ->
                settings.copy(
                    workshopPromptPacks = settings.workshopPromptPacks + WorkshopPromptPack(
                        id = "user_${UUID.randomUUID()}",
                        title = t.take(30),
                        content = c,
                    )
                )
            }
            _state.update { it.copy(notice = "已保存话术包：$t") }
        }
    }

    fun deletePromptPack(id: String) {
        viewModelScope.launch {
            settingsStore.update { settings ->
                settings.copy(workshopPromptPacks = settings.workshopPromptPacks.filterNot { it.id == id })
            }
        }
    }

    private val runner by lazy {
        dev.emyth.app.data.workshop.WorkshopRunner(repository, settingsStore, providerManager)
    }

    private suspend fun generateReply(
        sessionId: String,
        input: String,
        attachments: List<File> = emptyList(),
    ): String = runner.build(
        sessionId = sessionId,
        input = input,
        attachments = attachments,
        assistantId = _state.value.assistantId,
        modelId = _state.value.modelId,
        onStream = { text -> _state.update { it.copy(streaming = text) } },
    )

    /** 把这条回复里带路径的代码块写进文件区 */
    fun saveMessageToFiles(message: WorkshopMessageEntity) {
        val sessionId = _state.value.currentSessionId ?: return
        viewModelScope.launch {
            val count = repository.saveArtifacts(sessionId, message.content)
            refreshFiles()
            _state.update { it.copy(notice = if (count > 0) "已写入 $count 个文件" else "没找到可写入的文件块") }
        }
    }

    fun refreshFiles() {
        val sessionId = _state.value.currentSessionId ?: return
        viewModelScope.launch {
            val files = repository.listFiles(sessionId)
            _state.update { it.copy(files = files) }
        }
    }

    fun importFile(file: File, onDone: (String) -> Unit = {}) {
        viewModelScope.launch {
            val target = repository.importToToybox(file)
            val message = if (target != null) "已导入玩具箱：${target.name}" else "导入失败，检查玩具箱目录权限"
            _state.update { it.copy(notice = message) }
            onDone(message)
        }
    }

    fun deleteFile(file: File) {
        viewModelScope.launch {
            val ok = repository.deleteFile(file)
            refreshFiles()
            _state.update { it.copy(notice = if (ok) "已删除 ${file.name}" else "删除失败") }
        }
    }

    fun cleanup() {
        viewModelScope.launch {
            val sessions = repository.cleanupEmptySessions()
            val dirs = repository.cleanupEmptyDirs()
            val size = repository.workshopSize() / 1024
            _state.update {
                it.copy(notice = "清理了 $sessions 张空施工单、$dirs 个空目录，当前占用 ${size}KB")
            }
        }
    }

    fun clearNotice() {
        _state.update { it.copy(notice = null) }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }
}
