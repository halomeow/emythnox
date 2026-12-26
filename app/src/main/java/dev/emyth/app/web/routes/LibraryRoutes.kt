/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.web.routes

import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import dev.emyth.app.data.datastore.Settings
import dev.emyth.app.data.datastore.SettingsStore
import dev.emyth.app.data.datastore.findModelById
import dev.emyth.app.data.ai.tools.LocalToolCatalog
import dev.emyth.app.data.ai.tools.LocalToolOption
import dev.emyth.app.data.ai.tools.catalogKey
import dev.emyth.app.data.ai.tools.localToolByKey
import dev.emyth.app.data.favorite.NodeFavoriteAdapter
import dev.emyth.app.data.model.NodeFavoriteTarget
import dev.emyth.app.data.model.PromptInjection
import dev.emyth.app.data.repository.ConversationRepository
import dev.emyth.app.data.repository.FavoriteRepository
import dev.emyth.app.data.repository.MemoryRepository
import dev.emyth.app.web.BadRequestException
import dev.emyth.app.web.dto.WebAssistantProfileRequest
import dev.emyth.app.web.dto.WebAssistantSummaryDto
import dev.emyth.app.web.dto.WebLocalToolDto
import dev.emyth.app.web.dto.WebModelDto
import dev.emyth.app.web.dto.WebNodeFavoriteRequest
import dev.emyth.app.web.dto.WebNodeFavoriteResponse
import dev.emyth.app.web.dto.WebFavoriteDto
import dev.emyth.app.web.dto.WebIdRequest
import dev.emyth.app.web.dto.WebLorebookDto
import dev.emyth.app.web.dto.WebMemoryDto
import dev.emyth.app.web.dto.WebRiteDto
import dev.emyth.app.web.dto.WebRitesDto
import dev.emyth.app.web.dto.WebConfigFieldDto
import dev.emyth.app.web.dto.WebFavoritePatchRequest
import dev.emyth.app.web.dto.WebMemoryWriteRequest
import dev.emyth.app.web.dto.WebProviderDto
import dev.emyth.app.web.dto.WebProviderPatchRequest
import dev.emyth.app.web.dto.WebQuickMessageDto
import dev.emyth.app.web.dto.WebRitePatchRequest
import dev.emyth.app.web.dto.WebSpeechPatchRequest
import dev.emyth.app.web.dto.WebSpeechProviderDto
import dev.emyth.app.web.dto.WebStatDayDto
import dev.emyth.app.web.dto.WebStatsDto
import me.rerere.ai.core.ReasoningLevel
import me.rerere.ai.provider.ModelType
import me.rerere.ai.provider.ProviderSetting
import me.rerere.tts.provider.TTSProviderSetting
import java.time.Instant
import java.time.ZoneId

/**
 * 桌面端要看的「柜子」：记忆、收藏、烛火账、伴生、咒文。
 *
 * 全是只读视图（删除另说）。数据仍然只存在手机这一份里，
 * 电脑不落库，也不做「导出再合并」。
 */
fun Route.libraryRoutes(
    settingsStore: SettingsStore,
    conversationRepo: ConversationRepository,
    memoryRepo: MemoryRepository,
    favoriteRepo: FavoriteRepository,
) {
    get("/memory") {
        val settings = settingsStore.settingsFlow.value
        val assistant = currentAssistant(settings)
        val memories = memoryRepo.getMemoriesOfAssistant(assistant.id.toString())
        call.respond(
            HttpStatusCode.OK,
            memories.map { m ->
                WebMemoryDto(
                    id = m.id,
                    content = m.content,
                    sourceType = "message",
                    createdAt = 0L,
                )
            }
        )
    }

    post("/memory/{id}/delete") {
        val raw = call.parameters["id"] ?: throw BadRequestException("id is required")
        val id = raw.trim().toIntOrNull() ?: throw BadRequestException("id must be a number")
        memoryRepo.deleteMemory(id)
        call.respond(HttpStatusCode.OK, mapOf("status" to "ok"))
    }

    get("/favorites") {
        val items = favoriteRepo.listAllOnce()
        call.respond(
            HttpStatusCode.OK,
            items.mapNotNull { entity ->
                val ref = NodeFavoriteAdapter.decodeRef(entity) ?: return@mapNotNull null
                val meta = NodeFavoriteAdapter.decodeMeta(entity)
                WebFavoriteDto(
                    id = entity.id,
                    conversationId = ref.conversationId.toString(),
                    nodeId = ref.nodeId.toString(),
                    title = meta?.title.orEmpty(),
                    previewText = meta?.previewText.orEmpty(),
                    customName = meta?.customName,
                    tags = meta?.tags ?: emptyList(),
                    createdAt = entity.createdAt,
                )
            }
        )
    }

    // 收藏的 id 是 "node:<会话 uuid>:<节点 uuid>"，带冒号，塞进路径要编码两道，
    // 干脆走 body：{ id }
    post("/favorites/delete") {
        val request = call.receive<WebIdRequest>()
        if (request.id.isBlank()) throw BadRequestException("id is required")
        favoriteRepo.deleteById(request.id)
        call.respond(HttpStatusCode.OK, mapOf("status" to "ok"))
    }

    get("/stats") {
        val settings = settingsStore.settingsFlow.value
        val assistant = currentAssistant(settings)
        var conversationCount = 0
        var messageCount = 0
        var pinnedCount = 0
        val byDay = mutableMapOf<String, IntArray>()
        var first: Long? = null
        var last: Long? = null
        var offset = 0
        var guard = 0
        while (guard < 40) {
            guard += 1
            val page = conversationRepo.getConversationsOfAssistantPage(assistant.id, offset, 200)
            if (page.items.isEmpty()) break
            for (c in page.items) {
                val nodeMessages = c.messageNodes.sumOf { it.messages.size }
                conversationCount += 1
                messageCount += nodeMessages
                if (c.isPinned) pinnedCount += 1
                val createdMs: Long = c.createAt.toEpochMilli()
                val prevFirst = first
                if (prevFirst == null || createdMs < prevFirst) first = createdMs
                val prevLast = last
                if (prevLast == null || createdMs > prevLast) last = createdMs
                val day = Instant.ofEpochMilli(createdMs).atZone(ZoneId.systemDefault()).toLocalDate().toString()
                val slot = byDay.getOrPut(day) { IntArray(2) }
                slot[0] += 1
                slot[1] += nodeMessages
            }
            val next = page.nextOffset ?: break
            offset = next
        }
        val memories = memoryRepo.getMemoriesOfAssistant(assistant.id.toString()).size
        val favorites = favoriteRepo.listAllOnce().size
        val days = byDay.keys.sorted().takeLast(30)
        call.respond(
            HttpStatusCode.OK,
            WebStatsDto(
                conversations = conversationCount,
                messages = messageCount,
                pinned = pinnedCount,
                memories = memories,
                favorites = favorites,
                days = byDay.size,
                firstAt = first,
                lastAt = last,
                recentDays = days.map { d ->
                    val slot = byDay[d] ?: IntArray(2)
                    WebStatDayDto(date = d, conversations = slot[0], messages = slot[1])
                },
            )
        )
    }

    // 伴生：电脑这一页要能把人设写完，所以把可改的字段原样带上
    get("/assistants") {
        val settings = settingsStore.settingsFlow.value
        call.respond(
            HttpStatusCode.OK,
            settings.assistants.map { a ->
                val model = a.chatModelId?.let { id -> settings.findModelById(id) }
                WebAssistantSummaryDto(
                    id = a.id.toString(),
                    name = a.name,
                    modelName = model?.displayName,
                    modelId = a.chatModelId?.toString(),
                    isCurrent = a.id == settings.assistantId,
                    enableMemory = a.enableMemory,
                    useGlobalMemory = a.useGlobalMemory,
                    modeInjections = a.modeInjectionIds.size,
                    lorebooks = a.lorebookIds.size,
                    systemPromptLength = a.systemPrompt.length,
                    systemPrompt = a.systemPrompt,
                    reasoningLevel = a.reasoningLevel.name.lowercase(),
                    localTools = a.localTools.map { it.catalogKey() },
                    mcpServerIds = a.mcpServers.map { it.toString() },
                    modeInjectionIds = a.modeInjectionIds.map { it.toString() },
                    lorebookIds = a.lorebookIds.map { it.toString() },
                    quickMessageIds = a.quickMessageIds.map { it.toString() },
                )
            }
        )
    }

    // 能换的聊天模型（对话框里的那个下拉）
    get("/models") {
        val settings = settingsStore.settingsFlow.value
        call.respond(
            HttpStatusCode.OK,
            settings.providers.flatMap { provider ->
                provider.models
                    .filter { it.type == ModelType.CHAT }
                    .map { model ->
                        WebModelDto(
                            id = model.id.toString(),
                            name = model.displayName,
                            provider = provider.name,
                        )
                    }
            }
        )
    }

    // 本地工具清单 + 当前这位开了哪些
    get("/local-tools") {
        val settings = settingsStore.settingsFlow.value
        val assistant = currentAssistant(settings)
        val on = assistant.localTools.map { it.catalogKey() }.toSet()
        call.respond(
            HttpStatusCode.OK,
            LocalToolCatalog.all.map { entry ->
                WebLocalToolDto(key = entry.key, label = entry.label, on = entry.key in on)
            }
        )
    }

    // 写回人设。只写传上来的字段，其余保持手机上的原样。
    post("/assistant/profile") {
        val request = call.receive<WebAssistantProfileRequest>()
        val assistantId = request.assistantId.toUuid("assistantId")
        val settings = settingsStore.settingsFlow.value
        if (settings.assistants.none { it.id == assistantId }) {
            throw BadRequestException("assistant not found")
        }

        val level = request.reasoningLevel?.let { raw ->
            ReasoningLevel.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
                ?: throw BadRequestException("unknown reasoningLevel: $raw")
        }

        val tools = request.localTools?.let { keys ->
            val normalized = LocalToolCatalog.normalize(keys)
            normalized.mapNotNull { key -> localToolByKey(key) }
        }

        settingsStore.updateAssistantProfile(
            assistantId = assistantId,
            name = request.name?.trim()?.takeIf { it.isNotEmpty() },
            systemPrompt = request.systemPrompt,
            enableMemory = request.enableMemory,
            useGlobalMemory = request.useGlobalMemory,
            reasoningLevel = level,
            localTools = tools,
        )
        call.respond(HttpStatusCode.OK, mapOf("status" to "ok"))
    }

    // 咒文：模式注入与世界书的内容，桌面端只读。哪个助手用哪几条走
    // POST /api/settings/assistant/injections。
    get("/rites") {
        val settings = settingsStore.settingsFlow.value
        call.respond(
            HttpStatusCode.OK,
            WebRitesDto(
                modeInjections = settings.modeInjections.map { it.toRite() },
                lorebooks = settings.lorebooks.map { book ->
                    WebLorebookDto(
                        id = book.id.toString(),
                        name = book.name,
                        description = book.description,
                        enabled = book.enabled,
                        entries = book.entries.map { it.toRite() },
                    )
                },
            )
        )
    }
    // 收藏 / 取消收藏一条消息。node 的 refKey 是「会话 + 节点」，这里现拼，
    // 电脑不用知道 refKey 长什么样。
    post("/favorites/node") {
        val request = call.receive<WebNodeFavoriteRequest>()
        val conversationId = request.conversationId.toUuid("conversationId")
        val nodeId = request.nodeId.toUuid("nodeId")
        val conversation = conversationRepo.getConversationById(conversationId)
            ?: throw BadRequestException("conversation not found")
        val node = conversation.messageNodes.firstOrNull { it.id == nodeId }
            ?: throw BadRequestException("node not found")

        if (favoriteRepo.isNodeFavorited(conversationId, nodeId)) {
            favoriteRepo.removeNodeFavorite(conversationId, nodeId)
            call.respond(HttpStatusCode.OK, WebNodeFavoriteResponse(favorited = false))
        } else {
            val favorite = favoriteRepo.addNodeFavorite(
                NodeFavoriteTarget(
                    conversationId = conversationId,
                    conversationTitle = conversation.title,
                    nodeId = nodeId,
                    node = node,
                )
            )
            call.respond(
                HttpStatusCode.OK,
                WebNodeFavoriteResponse(favorited = true, id = favorite.id),
            )
        }
    }

    // ——— 柜子能写：记忆 / 收藏名与标签 / 咒文 / 快捷消息 / 服务商 / 发声 ———

    post("/memory/add") {
        val req = call.receive<WebMemoryWriteRequest>()
        val text = req.content.trim()
        if (text.isEmpty()) throw BadRequestException("content is required")
        val assistant = currentAssistant(settingsStore.settingsFlow.value)
        memoryRepo.addMemory(assistant.id.toString(), text)
        call.respond(HttpStatusCode.OK, mapOf("status" to "ok"))
    }

    post("/memory/{id}/update") {
        val id = call.parameters["id"]?.trim()?.toIntOrNull()
            ?: throw BadRequestException("id must be a number")
        val req = call.receive<WebMemoryWriteRequest>()
        memoryRepo.updateContent(id, req.content.trim())
        call.respond(HttpStatusCode.OK, mapOf("status" to "ok"))
    }

    post("/favorites/update") {
        val req = call.receive<WebFavoritePatchRequest>()
        if (req.id.isBlank()) throw BadRequestException("id is required")
        req.customName?.let { favoriteRepo.renameFavorite(req.id, it) }
        req.tags?.let { favoriteRepo.setFavoriteTags(req.id, it) }
        call.respond(HttpStatusCode.OK, mapOf("status" to "ok"))
    }

    get("/quick-messages") {
        val settings = settingsStore.settingsFlow.value
        call.respond(
            HttpStatusCode.OK,
            settings.quickMessages.map { WebQuickMessageDto(it.id.toString(), it.title, it.content) },
        )
    }

    // 咒文：模式注入、世界书、世界书里的单条
    post("/rites/patch") {
        val req = call.receive<WebRitePatchRequest>()
        settingsStore.update { st ->
            when (req.kind) {
                "mode" -> st.copy(
                    modeInjections = st.modeInjections.map { mi ->
                        if (mi.id.toString() != req.id) mi
                        else mi.copy(
                            name = req.name ?: mi.name,
                            enabled = req.enabled ?: mi.enabled,
                            content = req.content ?: mi.content,
                        )
                    },
                )
                "lorebook" -> st.copy(
                    lorebooks = st.lorebooks.map { lb ->
                        if (lb.id.toString() != req.id) lb
                        else lb.copy(
                            name = req.name ?: lb.name,
                            description = req.description ?: lb.description,
                            enabled = req.enabled ?: lb.enabled,
                        )
                    },
                )
                "entry" -> st.copy(
                    lorebooks = st.lorebooks.map { lb ->
                        if (lb.id.toString() != req.id) lb
                        else lb.copy(
                            entries = lb.entries.map { e ->
                                if (e.id.toString() != req.entryId) e
                                else e.copy(
                                    name = req.name ?: e.name,
                                    enabled = req.enabled ?: e.enabled,
                                    content = req.content ?: e.content,
                                )
                            },
                        )
                    },
                )
                else -> throw BadRequestException("kind must be mode / lorebook / entry")
            }
        }
        call.respond(HttpStatusCode.OK, mapOf("status" to "ok"))
    }

    // 服务商：名称、开关、密钥、地址
    get("/providers") {
        val settings = settingsStore.settingsFlow.value
        call.respond(
            HttpStatusCode.OK,
            settings.providers.map { p ->
                WebProviderDto(
                    id = p.id.toString(),
                    type = p::class.simpleName?.lowercase() ?: "provider",
                    name = p.name,
                    enabled = p.enabled,
                    models = p.models.filter { it.type == ModelType.CHAT }.size,
                    fields = p.editableFields(),
                )
            },
        )
    }

    post("/providers/update") {
        val req = call.receive<WebProviderPatchRequest>()
        val id = req.id.toUuid("provider id")
        var hit = false
        settingsStore.update { st ->
            st.copy(providers = st.providers.map { p ->
                if (p.id != id) p
                else {
                    hit = true
                    var next = p
                    if (req.enabled != null) next = next.copyProvider(enabled = req.enabled)
                    if (req.name != null) next = next.copyProvider(name = req.name)
                    req.fields.forEach { (k, v) -> next = next.withField(k, v) }
                    next
                }
            })
        }
        if (!hit) throw BadRequestException("provider not found")
        call.respond(HttpStatusCode.OK, mapOf("status" to "ok"))
    }

    // 发声（TTS）：选了谁、谁的语速 / 音色 / 密钥
    get("/speech") {
        val settings = settingsStore.settingsFlow.value
        call.respond(
            HttpStatusCode.OK,
            settings.ttsProviders.map { p ->
                WebSpeechProviderDto(
                    id = p.id.toString(),
                    type = p::class.simpleName?.lowercase() ?: "tts",
                    name = p.name,
                    selected = p.id == settings.selectedTTSProviderId,
                    fields = p.editableFields(),
                )
            },
        )
    }

    post("/speech/update") {
        val req = call.receive<WebSpeechPatchRequest>()
        val id = req.id.toUuid("tts id")
        var hit = false
        settingsStore.update { st ->
            var next = st
            next = next.copy(ttsProviders = next.ttsProviders.map { p ->
                if (p.id != id) p
                else {
                    hit = true
                    var np: TTSProviderSetting = p
                    if (req.name != null) np = np.copyProvider(name = req.name)
                    req.fields.forEach { (k, v) -> np = np.withField(k, v) }
                    np
                }
            })
            if (req.select) next = next.copy(selectedTTSProviderId = id)
            // 选中失败说明没这个发声器，别把 selected 写坏
            if (req.select && !hit) st else next
        }
        if (!hit) throw BadRequestException("tts provider not found")
        call.respond(HttpStatusCode.OK, mapOf("status" to "ok"))
    }
}

private fun field(key: String, label: String, value: String, secret: Boolean = false) =
    WebConfigFieldDto(key = key, label = label, value = value, secret = secret)

private fun ProviderSetting.editableFields(): List<WebConfigFieldDto> = when (this) {
    is ProviderSetting.OpenAI -> listOf(
        field("apiKey", "密钥", apiKey, secret = true),
        field("baseUrl", "地址", baseUrl),
    )
    is ProviderSetting.Google -> listOf(
        field("apiKey", "密钥", apiKey, secret = true),
        field("baseUrl", "地址", baseUrl),
    )
    is ProviderSetting.Claude -> listOf(
        field("apiKey", "密钥", apiKey, secret = true),
        field("baseUrl", "地址", baseUrl),
    )
    else -> emptyList()
}

private fun ProviderSetting.withField(key: String, value: String): ProviderSetting = when (this) {
    is ProviderSetting.OpenAI -> when (key) {
        "apiKey" -> copy(apiKey = value)
        "baseUrl" -> copy(baseUrl = value)
        else -> this
    }
    is ProviderSetting.Google -> when (key) {
        "apiKey" -> copy(apiKey = value)
        "baseUrl" -> copy(baseUrl = value)
        else -> this
    }
    is ProviderSetting.Claude -> when (key) {
        "apiKey" -> copy(apiKey = value)
        "baseUrl" -> copy(baseUrl = value)
        else -> this
    }
    else -> this
}

private fun TTSProviderSetting.editableFields(): List<WebConfigFieldDto> = when (this) {
    is TTSProviderSetting.SystemTTS -> listOf(
        field("speechRate", "语速", speechRate.toString()),
        field("pitch", "音高", pitch.toString()),
    )
    is TTSProviderSetting.OpenAI -> listOf(
        field("apiKey", "密钥", apiKey, secret = true),
        field("baseUrl", "地址", baseUrl),
        field("voice", "音色", voice),
    )
    is TTSProviderSetting.Gemini -> listOf(
        field("apiKey", "密钥", apiKey, secret = true),
        field("baseUrl", "地址", baseUrl),
        field("voiceName", "音色", voiceName),
    )
    else -> emptyList()
}

private fun TTSProviderSetting.withField(key: String, value: String): TTSProviderSetting = when (this) {
    is TTSProviderSetting.SystemTTS -> when (key) {
        "speechRate" -> copy(speechRate = value.toFloatOrNull() ?: speechRate)
        "pitch" -> copy(pitch = value.toFloatOrNull() ?: pitch)
        else -> this
    }
    is TTSProviderSetting.OpenAI -> when (key) {
        "apiKey" -> copy(apiKey = value)
        "baseUrl" -> copy(baseUrl = value)
        "voice" -> copy(voice = value)
        else -> this
    }
    is TTSProviderSetting.Gemini -> when (key) {
        "apiKey" -> copy(apiKey = value)
        "baseUrl" -> copy(baseUrl = value)
        "voiceName" -> copy(voiceName = value)
        else -> this
    }
    else -> this
}

private fun currentAssistant(settings: Settings) =
    settings.assistants.firstOrNull { it.id == settings.assistantId }
        ?: settings.assistants.firstOrNull()
        ?: throw BadRequestException("No assistant configured")

private fun PromptInjection.toRite() = WebRiteDto(
    id = id.toString(),
    name = name,
    enabled = enabled,
    content = content,
    position = position.name,
    keywords = (this as? PromptInjection.RegexInjection)?.keywords ?: emptyList(),
)
