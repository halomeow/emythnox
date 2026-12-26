/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.web.routes

import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.Route
import io.ktor.server.routing.route
import io.ktor.server.sse.heartbeat
import io.ktor.server.sse.sse
import me.rerere.ai.provider.BuiltInTools
import me.rerere.ai.provider.ModelType
import dev.emyth.app.data.datastore.SettingsStore
import dev.emyth.app.data.datastore.findModelById
import dev.emyth.app.utils.JsonInstant
import dev.emyth.app.web.BadRequestException
import dev.emyth.app.web.NotFoundException
import dev.emyth.app.web.dto.UpdateAssistantModelRequest
import dev.emyth.app.web.dto.UpdateAssistantRequest
import dev.emyth.app.web.dto.UpdateAssistantReasoningLevelRequest
import dev.emyth.app.web.dto.UpdateAssistantMcpServersRequest
import dev.emyth.app.web.dto.WebAssistantDto
import dev.emyth.app.web.dto.UpdateAssistantInjectionsRequest
import dev.emyth.app.web.dto.UpdateBuiltInToolRequest
import dev.emyth.app.web.dto.UpdateFavoriteModelsRequest
import dev.emyth.app.web.dto.UpdateSearchEnabledRequest
import dev.emyth.app.web.dto.UpdateSearchServiceRequest
import java.io.File
import java.util.Locale
import kotlin.time.Duration.Companion.seconds

fun Route.settingsRoutes(
    settingsStore: SettingsStore,
    filesDir: File? = null
) {
    route("/settings") {
        // 桌面端要拿当前助手的壁纸：壁纸存的是 filesDir 下的绝对路径，
        // 这里换成相对路径，客户端拼 /api/files/path/<相对路径> 就能取到图。
        get("/assistant") {
            val settings = settingsStore.settingsFlow.value
            val assistant = settings.assistants.firstOrNull { it.id == settings.assistantId }
                ?: settings.assistants.firstOrNull()
                ?: throw NotFoundException("No assistant")
            val bg = assistant.background
            val relative = when {
                bg.isNullOrBlank() -> null
                bg.startsWith("http://") || bg.startsWith("https://") -> bg
                filesDir == null -> null
                else -> {
                    val f = File(bg)
                    val root = filesDir.canonicalPath
                    val path = runCatching { f.canonicalPath }.getOrNull()
                    if (path != null && path.startsWith(root) && f.isFile) {
                        path.removePrefix(root).trimStart('/')
                    } else null
                }
            }
            call.respond(
                HttpStatusCode.OK,
                WebAssistantDto(
                    id = assistant.id.toString(),
                    name = assistant.name,
                    background = relative,
                    backgroundOpacity = assistant.backgroundOpacity,
                )
            )
        }

        post("/assistant") {
            val request = call.receive<UpdateAssistantRequest>()
            val assistantId = request.assistantId.toUuid("assistantId")

            settingsStore.updateAssistant(assistantId)
            call.respond(HttpStatusCode.OK, mapOf("status" to "ok"))
        }

        post("/assistant/model") {
            val request = call.receive<UpdateAssistantModelRequest>()
            val assistantId = request.assistantId.toUuid("assistantId")
            val modelId = request.modelId.toUuid("modelId")

            val settings = settingsStore.settingsFlow.value
            if (settings.assistants.none { it.id == assistantId }) {
                throw NotFoundException("Assistant not found")
            }

            val model = settings.findModelById(modelId)
                ?: throw NotFoundException("Model not found")
            if (model.type != ModelType.CHAT) {
                throw BadRequestException("modelId must be a chat model")
            }

            settingsStore.updateAssistantModel(assistantId, modelId)
            call.respond(HttpStatusCode.OK, mapOf("status" to "ok"))
        }

        post("/assistant/thinking-budget") {
            val request = call.receive<UpdateAssistantReasoningLevelRequest>()
            val assistantId = request.assistantId.toUuid("assistantId")

            val settings = settingsStore.settingsFlow.value
            if (settings.assistants.none { it.id == assistantId }) {
                throw NotFoundException("Assistant not found")
            }

            settingsStore.updateAssistantReasoningLevel(assistantId, request.reasoningLevel)
            call.respond(HttpStatusCode.OK, mapOf("status" to "ok"))
        }

        post("/assistant/mcp") {
            val request = call.receive<UpdateAssistantMcpServersRequest>()
            val assistantId = request.assistantId.toUuid("assistantId")

            val settings = settingsStore.settingsFlow.value
            if (settings.assistants.none { it.id == assistantId }) {
                throw NotFoundException("Assistant not found")
            }

            val validServerIds = settings.mcpServers.map { it.id }.toSet()
            val requestedServerIds = request.mcpServerIds.map { it.toUuid("mcpServerIds") }.toSet()
            if (!validServerIds.containsAll(requestedServerIds)) {
                throw BadRequestException("mcpServerIds contains unknown server id")
            }

            settingsStore.updateAssistantMcpServers(assistantId, requestedServerIds)
            call.respond(HttpStatusCode.OK, mapOf("status" to "ok"))
        }

        post("/assistant/injections") {
            val request = call.receive<UpdateAssistantInjectionsRequest>()
            val assistantId = request.assistantId.toUuid("assistantId")

            val settings = settingsStore.settingsFlow.value
            if (settings.assistants.none { it.id == assistantId }) {
                throw NotFoundException("Assistant not found")
            }

            val validModeInjectionIds = settings.modeInjections.map { it.id }.toSet()
            val requestedModeInjectionIds =
                request.modeInjectionIds.map { it.toUuid("modeInjectionIds") }.toSet()
            if (!validModeInjectionIds.containsAll(requestedModeInjectionIds)) {
                throw BadRequestException("modeInjectionIds contains unknown injection id")
            }

            val validLorebookIds = settings.lorebooks.map { it.id }.toSet()
            val requestedLorebookIds = request.lorebookIds.map { it.toUuid("lorebookIds") }.toSet()
            if (!validLorebookIds.containsAll(requestedLorebookIds)) {
                throw BadRequestException("lorebookIds contains unknown lorebook id")
            }

            val validQuickMessageIds = settings.quickMessages.map { it.id }.toSet()
            val requestedQuickMessageIds =
                request.quickMessageIds.map { it.toUuid("quickMessageIds") }.toSet()
            if (!validQuickMessageIds.containsAll(requestedQuickMessageIds)) {
                throw BadRequestException("quickMessageIds contains unknown quick message id")
            }

            settingsStore.updateAssistantInjections(
                assistantId = assistantId,
                modeInjectionIds = requestedModeInjectionIds,
                lorebookIds = requestedLorebookIds,
                quickMessageIds = requestedQuickMessageIds,
            )
            call.respond(HttpStatusCode.OK, mapOf("status" to "ok"))
        }

        post("/search/enabled") {
            val request = call.receive<UpdateSearchEnabledRequest>()

            settingsStore.update { settings ->
                settings.copy(enableWebSearch = request.enabled)
            }
            call.respond(HttpStatusCode.OK, mapOf("status" to "ok"))
        }

        post("/search/service") {
            val request = call.receive<UpdateSearchServiceRequest>()

            settingsStore.update { settings ->
                if (settings.searchServices.isEmpty()) {
                    throw BadRequestException("No search services configured")
                }
                if (request.index !in settings.searchServices.indices) {
                    throw BadRequestException("search service index out of range")
                }
                settings.copy(searchServiceSelected = request.index)
            }
            call.respond(HttpStatusCode.OK, mapOf("status" to "ok"))
        }

        post("/model/built-in-tool") {
            val request = call.receive<UpdateBuiltInToolRequest>()
            val modelId = request.modelId.toUuid("modelId")
            val targetTool = parseBuiltInTool(request.tool)

            settingsStore.update { settings ->
                val model = settings.findModelById(modelId)
                    ?: throw NotFoundException("Model not found")
                if (model.type != ModelType.CHAT) {
                    throw BadRequestException("modelId must be a chat model")
                }

                val updatedModel = model.copy(
                    tools = if (request.enabled) {
                        model.tools + targetTool
                    } else {
                        model.tools - targetTool
                    }
                )

                settings.copy(
                    providers = settings.providers.map { provider ->
                        provider.editModel(updatedModel)
                    }
                )
            }

            call.respond(HttpStatusCode.OK, mapOf("status" to "ok"))
        }

        post("/favorite-models") {
            val request = call.receive<UpdateFavoriteModelsRequest>()
            val favoriteModelIds = request.modelIds.map { it.toUuid("modelId") }

            settingsStore.update { settings ->
                settings.copy(favoriteModels = favoriteModelIds)
            }
            call.respond(HttpStatusCode.OK, mapOf("status" to "ok"))
        }

        sse("/stream") {
            heartbeat {
                period = 15.seconds
            }
            settingsStore.settingsFlow
                .collect { settings ->
                    val json = JsonInstant.encodeToString(settings)
                    send(data = json, event = "update")
                }
        }
    }
}

private fun parseBuiltInTool(tool: String): BuiltInTools {
    return when (tool.trim().lowercase(Locale.ROOT)) {
        "search" -> BuiltInTools.Search
        "url_context", "url-context", "urlcontext" -> BuiltInTools.UrlContext
        "image_generation", "image-generation", "imagegeneration" -> BuiltInTools.ImageGeneration
        else -> throw BadRequestException("Unsupported built-in tool")
    }
}
