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
import dev.emyth.app.data.favorite.NodeFavoriteAdapter
import dev.emyth.app.data.model.PromptInjection
import dev.emyth.app.data.repository.ConversationRepository
import dev.emyth.app.data.repository.FavoriteRepository
import dev.emyth.app.data.repository.MemoryRepository
import dev.emyth.app.web.BadRequestException
import dev.emyth.app.web.dto.WebAssistantSummaryDto
import dev.emyth.app.web.dto.WebFavoriteDto
import dev.emyth.app.web.dto.WebIdRequest
import dev.emyth.app.web.dto.WebLorebookDto
import dev.emyth.app.web.dto.WebMemoryDto
import dev.emyth.app.web.dto.WebRiteDto
import dev.emyth.app.web.dto.WebRitesDto
import dev.emyth.app.web.dto.WebStatDayDto
import dev.emyth.app.web.dto.WebStatsDto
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
                val ms = c.createAt.toEpochMilliseconds()
                val f = first
                if (f == null || ms < f) first = ms
                val l = last
                if (l == null || ms > l) last = ms
                val day = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate().toString()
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
                    isCurrent = a.id == settings.assistantId,
                    enableMemory = a.enableMemory,
                    useGlobalMemory = a.useGlobalMemory,
                    modeInjections = a.modeInjectionIds.size,
                    lorebooks = a.lorebookIds.size,
                    systemPromptLength = a.systemPrompt.length,
                )
            }
        )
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
