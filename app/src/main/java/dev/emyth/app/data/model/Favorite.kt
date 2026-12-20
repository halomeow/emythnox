/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import me.rerere.ai.core.MessageRole
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessagePart
import kotlin.uuid.Uuid

@Serializable
enum class FavoriteType(val value: String) {
    @SerialName("node")
    NODE("node"),

    // Keep old value for compatibility with existing data.
    @SerialName("message")
    MESSAGE("message");

    companion object {
        fun fromValue(value: String): FavoriteType? = entries.firstOrNull { it.value == value }
    }
}

@Serializable
data class FavoriteMeta(
    val title: String? = null,
    val subtitle: String? = null,
    val previewText: String? = null,
    /**
     * 用户自己起的名字。
     *
     * 留空时，界面上显示内容的前五个字（见 FavoriteVM 的 displayTitle）。
     */
    val customName: String? = null,
    /**
     * 所属分类标签名。用户自己建的标签集合存在 Settings.favoriteTags 里。
     *
     * 用字符串而不是 id：标签可改名，改名后收藏跟着走，不需要改库。
     */
    val tags: List<String> = emptyList(),
)

@Serializable
data class NodeFavoriteRef(
    val conversationId: Uuid,
    val nodeId: Uuid,
)

data class NodeFavoriteTarget(
    val conversationId: Uuid,
    val conversationTitle: String,
    val nodeId: Uuid,
    val node: MessageNode,
)

fun UIMessage.buildFavoritePreview(maxLength: Int = 160): String {
    val plainText = parts
        .filterIsInstance<UIMessagePart.Text>()
        .joinToString("\n") { it.text.trim() }
        .trim()
    if (plainText.isNotBlank()) {
        return plainText.take(maxLength)
    }
    return when (role) {
        MessageRole.USER -> "[User Message]"
        MessageRole.ASSISTANT -> "[Assistant Message]"
        MessageRole.SYSTEM -> "[System Message]"
        MessageRole.TOOL -> "[Tool Message]"
    }
}

fun MessageNode.buildFavoritePreview(maxLength: Int = 160): String {
    return currentMessage.buildFavoritePreview(maxLength)
}
