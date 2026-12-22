/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE
 */

package dev.emyth.app.data.ai.tools

import dev.emyth.app.data.repository.WorkshopRepository
import dev.emyth.app.data.workshop.WorkshopBlueprint
import dev.emyth.app.data.workshop.WorkshopRunner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import me.rerere.ai.core.InputSchema
import me.rerere.ai.core.Tool
import me.rerere.ai.ui.UIMessagePart

/**
 * 工作间工具（聊天页里的施工入口）。
 *
 * 聊天页只负责派单，代码一律落进工作间的施工区（/storage/emulated/0/rikanox/workshop/<id>/），
 * 不往聊天页里塞大段代码。
 */
fun createWorkshopTool(
    repo: WorkshopRepository,
    runner: WorkshopRunner,
    scope: CoroutineScope,
): Tool = Tool(
    name = "workshop_tool",
    needsApproval = false,
    description = """
        Emyth 工作间（工坊）的入口。当用户要做一个小应用 / 插件 / 玩具箱项目、
        或者说「去工作间」「加个项目」「排施工单」时调用。
        action 取值：
        - list：列出已有施工单（session_id / 标题 / 文件数）
        - create：新建施工单，title 为项目名，返回 session_id
        - write：把代码写进施工单的文件区。session（id 或标题，可空表示最新一张单）+
          files 数组，每项 {path, content}；文件只在施工区落盘，不出现在聊天页
        - dispatch：派单，让工作间的助手自己施工。session + task，后台运行，
          代码和说明落进工作间的施工区
        - read：查看施工单的文件清单和最近对话，session 同上
        示例：
        {"action":"create","title":"番茄钟"}
        {"action":"write","session":"番茄钟","files":[{"path":"index.html","content":"<!doctype html>..."}]}
        {"action":"dispatch","session":"番茄钟","task":"做出一个可用的番茄钟，深色模式"}
        {"action":"read","session":"番茄钟"}
    """.trimIndent(),
    parameters = {
        InputSchema.Obj(
            properties = buildJsonObject {
                putJsonObject("action") {
                    put("type", JsonPrimitive("string"))
                    put("enum", buildJsonArray {
                        add(JsonPrimitive("list"))
                        add(JsonPrimitive("create"))
                        add(JsonPrimitive("write"))
                        add(JsonPrimitive("dispatch"))
                        add(JsonPrimitive("read"))
                    })
                    put("description", JsonPrimitive("list / create / write / dispatch / read"))
                }
                putJsonObject("title") {
                    put("type", JsonPrimitive("string"))
                    put("description", JsonPrimitive("create 时的项目名，20 字以内"))
                }
                putJsonObject("session") {
                    put("type", JsonPrimitive("string"))
                    put("description", JsonPrimitive("施工单 id 或标题；留空表示最近一张施工单"))
                }
                putJsonObject("task") {
                    put("type", JsonPrimitive("string"))
                    put("description", JsonPrimitive("dispatch 时交给工作间的要求"))
                }
                putJsonObject("files") {
                    put("type", JsonPrimitive("array"))
                    put(
                        "items",
                        buildJsonObject {
                            put("type", JsonPrimitive("object"))
                            putJsonObject("properties") {
                                putJsonObject("path") {
                                    put("type", JsonPrimitive("string"))
                                    put("description", JsonPrimitive("相对路径，如 index.html"))
                                }
                                putJsonObject("content") {
                                    put("type", JsonPrimitive("string"))
                                    put("description", JsonPrimitive("文件内容"))
                                }
                            }
                            put("required", buildJsonArray {
                                add(JsonPrimitive("path"))
                                add(JsonPrimitive("content"))
                            })
                        }
                    )
                }
            },
            required = listOf("action")
        )
    },
    execute = { args ->
        val params = args.jsonObject
        val action = params["action"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val sessionArg = params["session"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()

        suspend fun resolveSession(): String? {
            val sessions = repo.listSessions()
            if (sessionArg.isBlank()) return sessions.firstOrNull()?.id
            sessions.firstOrNull { it.id == sessionArg }?.let { return it.id }
            sessions.firstOrNull { it.title.contains(sessionArg, ignoreCase = true) }?.let { return it.id }
            return null
        }

        suspend fun fileListing(sessionId: String): List<String> =
            repo.listFiles(sessionId).map { it.relativeTo(repo.sessionDir(sessionId)).path }

        suspend fun brief(sessionId: String): String? = repo.listSessions()
            .firstOrNull { it.id == sessionId }
            ?.let { "${it.title}（${repo.fileCount(sessionId)} 个文件）" }

        suspend fun runBuild(sessionId: String, task: String) {
            repo.addMessage(sessionId, "user", task)
            val reply = runCatching { runner.build(sessionId = sessionId, input = task) }
                .getOrElse { e -> "施工失败：${e.message ?: e.javaClass.simpleName}" }
            repo.addMessage(sessionId, "assistant", reply)
            runCatching { repo.saveArtifacts(sessionId, reply) }
        }

        val result: String = when (action) {
            "list" -> {
                val sessions = repo.listSessions()
                buildJsonObject {
                    put("success", true)
                    put("sessions", buildJsonArray {
                        sessions.forEach { s ->
                            add(buildJsonObject {
                                put("session_id", s.id)
                                put("title", s.title)
                                put("files", repo.fileCount(s.id))
                                put("updated_at", s.updatedAt)
                            })
                        }
                    })
                }.toString()
            }

            "create" -> {
                val title = params["title"]?.jsonPrimitive?.contentOrNull?.trim()?.take(24)
                val session = repo.createSession(title.takeUnless { it.isNullOrBlank() } ?: "新施工单")
                buildJsonObject {
                    put("success", true)
                    put("session_id", session.id)
                    put("title", session.title)
                }.toString()
            }

            "write" -> {
                val sessionId = resolveSession()
                if (sessionId == null) {
                    "{\"success\":false,\"error\":\"没有找到施工单，先用 action=create 建一张\"}"
                } else {
                    val markdown = buildString {
                        val files = params["files"]
                        val arr: JsonArray = (files as? JsonArray) ?: JsonArray(emptyList())
                        arr.forEach { el ->
                            val obj = el.jsonObject
                            val path = obj["path"]?.jsonPrimitive?.contentOrNull.orEmpty()
                            val content = obj["content"]?.jsonPrimitive?.contentOrNull.orEmpty()
                            if (path.isNotBlank()) {
                                val clean = WorkshopBlueprint.sanitizePath(path)
                                val lang = clean.substringAfterLast('.', "txt")
                                append("```${lang}:${clean}\n$content\n```\n\n")
                            }
                        }
                    }
                    if (markdown.isBlank()) {
                        "{\"success\":false,\"error\":\"files 为空\"}"
                    } else {
                        val count = repo.saveArtifacts(sessionId, markdown)
                        repo.addMessage(sessionId, "user", "（聊天页派来 $count 个文件）")
                        val listing = fileListing(sessionId)
                        buildJsonObject {
                            put("success", true)
                            put("session_id", sessionId)
                            put("title", brief(sessionId) ?: "")
                            put("written", count)
                            put("files", buildJsonArray { listing.forEach { add(JsonPrimitive(it)) } })
                        }.toString()
                    }
                }
            }

            "dispatch" -> {
                val task = params["task"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                if (task.isBlank()) {
                    "{\"success\":false,\"error\":\"task 为空\"}"
                } else {
                    val sessionId = resolveSession()
                        ?: repo.createSession(
                            params["title"]?.jsonPrimitive?.contentOrNull?.trim()?.take(24)
                                ?.takeIf { it.isNotBlank() }
                                ?: task.replace("\n", " ").trim().take(18).ifBlank { "新施工单" }
                        ).id
                    scope.launch { runCatching { runBuild(sessionId, task) } }
                    buildJsonObject {
                        put("success", true)
                        put("session_id", sessionId)
                        put("title", brief(sessionId) ?: "")
                        put("status", "dispatched")
                        put("note", "已派单，工作间在后台施工；代码会落进施工区的文件区，不在聊天页展示")
                    }.toString()
                }
            }

            "read" -> {
                val sessionId = resolveSession()
                if (sessionId == null) {
                    "{\"success\":false,\"error\":\"没有找到施工单\"}"
                } else {
                    val msgs = repo.getMessages(sessionId).takeLast(4)
                    val files = fileListing(sessionId)
                    buildJsonObject {
                        put("success", true)
                        put("session_id", sessionId)
                        put("title", brief(sessionId) ?: "")
                        put("files", buildJsonArray { files.forEach { add(JsonPrimitive(it)) } })
                        put("messages", buildJsonArray {
                            msgs.forEach { m ->
                                add(buildJsonObject {
                                    put("role", m.role)
                                    put("content", m.content.take(1500))
                                })
                            }
                        })
                    }.toString()
                }
            }

            else -> "{\"success\":false,\"error\":\"unknown action: $action\"}"
        }

        listOf(UIMessagePart.Text(result))
    }
)
