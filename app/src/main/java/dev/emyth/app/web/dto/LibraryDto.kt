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

/** 伴生：助手列表里的一行 */
@Serializable
data class WebAssistantSummaryDto(
    val id: String,
    val name: String,
    val modelName: String? = null,
    val isCurrent: Boolean,
    val enableMemory: Boolean,
    val useGlobalMemory: Boolean,
    val modeInjections: Int,
    val lorebooks: Int,
    val systemPromptLength: Int,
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
