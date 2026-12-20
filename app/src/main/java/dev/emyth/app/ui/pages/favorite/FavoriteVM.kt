/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.pages.favorite

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.emyth.app.data.db.entity.FavoriteEntity
import dev.emyth.app.data.datastore.SettingsStore
import dev.emyth.app.data.favorite.NodeFavoriteAdapter
import dev.emyth.app.data.model.FavoriteType
import dev.emyth.app.data.repository.FavoriteRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.uuid.Uuid

data class NodeFavoriteListItem(
    val id: String,
    val refKey: String,
    val conversationId: Uuid,
    val nodeId: Uuid,
    val conversationTitle: String,
    val preview: String,
    val createdAt: Long,
    /** 用户自己起的名字；为空表示用默认名。 */
    val customName: String? = null,
    /** 所属分类标签。 */
    val tags: List<String> = emptyList(),
) {
    /**
     * 界面上显示的名字。
     *
     * 用户命名了就用用户的；没命名就取内容前五个字
     * （预览为空时退回会话标题，再退回占位）。
     */
    val displayTitle: String
        get() {
            customName?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
            val fromContent = preview.trim().take(5)
            if (fromContent.isNotEmpty()) return fromContent
            val fromConversation = conversationTitle.trim().take(5)
            if (fromConversation.isNotEmpty()) return fromConversation
            return "未命名"
        }
}

class FavoriteVM(
    private val favoriteRepository: FavoriteRepository,
    private val settingsStore: SettingsStore,
) : ViewModel() {
    val nodeFavorites = favoriteRepository
        .listByType(FavoriteType.NODE)
        .map { favorites ->
            favorites.mapNotNull { entity ->
                val ref = NodeFavoriteAdapter.decodeRef(entity) ?: return@mapNotNull null
                val meta = NodeFavoriteAdapter.decodeMeta(entity)

                NodeFavoriteListItem(
                    id = entity.id,
                    refKey = entity.refKey,
                    conversationId = ref.conversationId,
                    nodeId = ref.nodeId,
                    conversationTitle = meta?.title.orEmpty(),
                    preview = meta?.previewText ?: "",
                    createdAt = entity.createdAt,
                    customName = meta?.customName,
                    tags = meta?.tags.orEmpty(),
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** 用户自建的分类标签。 */
    val tags = settingsStore.settingsFlow
        .map { it.favoriteTags }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /**
     * 收藏的语音。
     *
     * 语音收藏原来单独一个页面，现在并进收藏册：「声章」那一页。
     * 数据还是原来那份 voiceFavoriteSetting，不动存储格式。
     */
    val voiceFavorites = settingsStore.settingsFlow
        .map { it.voiceFavoriteSetting.favorites }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** 删掉一条语音收藏。 */
    fun removeVoiceFavorite(timestamp: Long) {
        viewModelScope.launch {
            settingsStore.update { current ->
                current.copy(
                    voiceFavoriteSetting = current.voiceFavoriteSetting.copy(
                        favorites = current.voiceFavoriteSetting.favorites.filterNot { it.timestamp == timestamp }
                    )
                )
            }
        }
    }

    /** 给一条语音收藏改名（存进 text 前缀不合适，这里只保留原样文本，名字走单独的标题字段）。 */
    fun renameVoiceFavorite(timestamp: Long, text: String) {
        val clean = text.trim()
        viewModelScope.launch {
            settingsStore.update { current ->
                current.copy(
                    voiceFavoriteSetting = current.voiceFavoriteSetting.copy(
                        favorites = current.voiceFavoriteSetting.favorites.map {
                            if (it.timestamp == timestamp) it.copy(text = clean) else it
                        }
                    )
                )
            }
        }
    }

    fun removeFavorite(refKey: String) {
        viewModelScope.launch {
            favoriteRepository.deleteByRefKey(refKey)
        }
    }

    suspend fun getEntityByRefKey(refKey: String): FavoriteEntity? {
        return favoriteRepository.getByRefKey(refKey)
    }

    fun restoreFavorite(entity: FavoriteEntity) {
        viewModelScope.launch {
            favoriteRepository.upsert(entity)
        }
    }

    /** 改名。传空串表示回到默认名。 */
    fun rename(refKey: String, customName: String?) {
        viewModelScope.launch {
            favoriteRepository.renameFavorite(refKey, customName)
        }
    }

    /** 加 / 去一个分类标签。 */
    fun toggleTag(refKey: String, tag: String) {
        viewModelScope.launch {
            favoriteRepository.toggleFavoriteTag(refKey, tag)
        }
    }

    /** 新建一个分类标签。 */
    fun createTag(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            settingsStore.update { current ->
                if (current.favoriteTags.contains(clean)) {
                    current
                } else {
                    current.copy(favoriteTags = current.favoriteTags + clean)
                }
            }
        }
    }

    /** 改标签名：收藏项里存的也是名字，所以一并改掉。 */
    fun renameTag(old: String, new: String) {
        val from = old.trim()
        val to = new.trim()
        if (from.isEmpty() || to.isEmpty() || from == to) return
        viewModelScope.launch {
            settingsStore.update { current ->
                current.copy(
                    favoriteTags = current.favoriteTags.map { if (it == from) to else it }
                )
            }
            // 收藏项里的标签名同步改写
            val all = nodeFavorites.value
            all.filter { it.tags.contains(from) }.forEach { item ->
                favoriteRepository.removeTagAndAdd(item.refKey, from, to)
            }
        }
    }

    /** 删标签：收藏项里的该标签也一并摘掉。 */
    fun deleteTag(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            settingsStore.update { current ->
                current.copy(favoriteTags = current.favoriteTags.filterNot { it == clean })
            }
            nodeFavorites.value.filter { it.tags.contains(clean) }.forEach { item ->
                favoriteRepository.removeTag(item.refKey, clean)
            }
        }
    }
}
