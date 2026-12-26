/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.web.dto

import kotlinx.serialization.Serializable

/** 记忆柜的一条记忆。桌面端只读展示，删除可以走 POST /memory/{id}/delete */
@Serializable
data class WebMemoryDto(
    val id: Int,
    val content: String,
    val sourceType: String,
    val createdAt: Long,
)

/** 收藏：指向会话里的某个节点，内容只留预览 */
@Serializable
data class WebFavoriteDto(
    val id: String,
    val conversationId: String,
    val nodeId: String,
    val title: String,
    val previewText: String,
    val customName: String? = null,
    val tags: List<String> = emptyList(),
    val createdAt: Long,
)

@Serializable
data class WebStatDayDto(
    val date: String,
    val conversations: Int,
    val messages: Int,
)

@Serializable
data class WebStatsDto(
    val conversations: Int,
    val messages: Int,
    val pinned: Int,
    val memories: Int,
    val favorites: Int,
    val days: Int,
    val firstAt: Long?,
    val lastAt: Long?,
    val recentDays: List<WebStatDayDto>,
)

/** 伴生：助手列表里的一行。桌面端要在这一页把人设写完，所以字段比只读版多。 */
@Serializable
data class WebAssistantSummaryDto(
    val id: String,
    val name: String,
    val modelName: String? = null,
    val modelId: String? = null,
    val isCurrent: Boolean,
    val enableMemory: Boolean,
    val useGlobalMemory: Boolean,
    val modeInjections: Int,
    val lorebooks: Int,
    val systemPromptLength: Int,
    val systemPrompt: String = "",
    val reasoningLevel: String = "auto",
    val localTools: List<String> = emptyList(),
    val mcpServerIds: List<String> = emptyList(),
    val modeInjectionIds: List<String> = emptyList(),
    val lorebookIds: List<String> = emptyList(),
    val quickMessageIds: List<String> = emptyList(),
)

/** 能换的聊天模型 */
@Serializable
data class WebModelDto(
    val id: String,
    val name: String,
    val provider: String? = null,
)

/** 本地工具开关的一行 */
@Serializable
data class WebLocalToolDto(
    val key: String,
    val label: String,
    val on: Boolean = false,
)

/** 桌面端写回人设：只改传上来的字段，没传的保持手机上的原值 */
@Serializable
data class WebAssistantProfileRequest(
    val assistantId: String,
    val name: String? = null,
    val systemPrompt: String? = null,
    val enableMemory: Boolean? = null,
    val useGlobalMemory: Boolean? = null,
    val reasoningLevel: String? = null,
    val localTools: List<String>? = null,
)

/** 收藏 / 取消收藏一条消息里的节点 */
@Serializable
data class WebNodeFavoriteRequest(
    val conversationId: String,
    val nodeId: String,
)

@Serializable
data class WebNodeFavoriteResponse(
    val favorited: Boolean,
    val id: String? = null,
)

/** 咒文：模式注入与世界书的只读视图 */
@Serializable
data class WebRiteDto(
    val id: String,
    val name: String,
    val enabled: Boolean,
    val content: String,
    val position: String,
    val keywords: List<String> = emptyList(),
)

@Serializable
data class WebLorebookDto(
    val id: String,
    val name: String,
    val description: String,
    val enabled: Boolean,
    val entries: List<WebRiteDto> = emptyList(),
)

@Serializable
data class WebRitesDto(
    val modeInjections: List<WebRiteDto> = emptyList(),
    val lorebooks: List<WebLorebookDto> = emptyList(),
)

@Serializable
data class WebIdRequest(
    val id: String,
)

@Serializable
data class WebMemoryWriteRequest(
    val content: String,
)

@Serializable
data class WebQuickMessageDto(
    val id: String,
    val title: String,
    val content: String,
)

/** 服务商 / 发声器里可改的那几栏；secret 表示在电脑上打码显示 */
@Serializable
data class WebConfigFieldDto(
    val key: String,
    val label: String,
    val value: String,
    val secret: Boolean = false,
)

@Serializable
data class WebProviderDto(
    val id: String,
    val type: String,
    val name: String,
    val enabled: Boolean,
    val models: Int = 0,
    val fields: List<WebConfigFieldDto> = emptyList(),
)

@Serializable
data class WebProviderPatchRequest(
    val id: String,
    val name: String? = null,
    val enabled: Boolean? = null,
    val fields: Map<String, String> = emptyMap(),
)

@Serializable
data class WebSpeechProviderDto(
    val id: String,
    val type: String,
    val name: String,
    val selected: Boolean,
    val fields: List<WebConfigFieldDto> = emptyList(),
)

@Serializable
data class WebSpeechPatchRequest(
    val id: String,
    val select: Boolean = false,
    val name: String? = null,
    val fields: Map<String, String> = emptyMap(),
)

/** 咒文：改模式注入 / 世界书 / 世界书里的一条 */
@Serializable
data class WebRitePatchRequest(
    val kind: String,
    val id: String,
    val entryId: String? = null,
    val name: String? = null,
    val description: String? = null,
    val enabled: Boolean? = null,
    val content: String? = null,
)

@Serializable
data class WebFavoritePatchRequest(
    val id: String,
    val customName: String? = null,
    val tags: List<String>? = null,
)
