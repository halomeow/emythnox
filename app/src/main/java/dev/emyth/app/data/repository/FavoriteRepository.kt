/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import dev.emyth.app.data.db.dao.FavoriteDAO
import dev.emyth.app.utils.JsonInstant
import dev.emyth.app.data.db.entity.FavoriteEntity
import dev.emyth.app.data.favorite.NodeFavoriteAdapter
import dev.emyth.app.data.model.FavoriteType
import dev.emyth.app.data.model.NodeFavoriteTarget
import kotlin.uuid.Uuid

class FavoriteRepository(
    private val dao: FavoriteDAO,
) {
    fun listAll(): Flow<List<FavoriteEntity>> = dao.listAll()

    /** 一次性取全量：桌面端收藏页用，不想为它开一条 SSE */
    suspend fun listAllOnce(): List<FavoriteEntity> = dao.listAll().first()

    fun listByType(type: FavoriteType): Flow<List<FavoriteEntity>> = dao.listByType(type.value)

    suspend fun getByRefKey(refKey: String): FavoriteEntity? = dao.getByRefKey(refKey)

    suspend fun existsByRefKey(refKey: String): Boolean = dao.existsByRefKey(refKey)

    suspend fun deleteByRefKey(refKey: String): Int = dao.deleteByRefKey(refKey)

    suspend fun deleteById(id: String): Int = dao.deleteById(id)

    suspend fun upsert(entity: FavoriteEntity) = dao.upsert(entity)

    suspend fun addNodeFavorite(target: NodeFavoriteTarget): FavoriteEntity {
        val refKey = NodeFavoriteAdapter.buildRefKey(target)
        val existing = dao.getByRefKey(refKey)
        val favorite = NodeFavoriteAdapter.buildFavoriteEntity(
            target = target,
            existing = existing,
        )
        dao.upsert(favorite)
        return favorite
    }

    suspend fun removeNodeFavorite(conversationId: Uuid, nodeId: Uuid): Int {
        return dao.deleteByRefKey(NodeFavoriteAdapter.buildRefKey(conversationId.toString(), nodeId.toString()))
    }

    suspend fun isNodeFavorited(conversationId: Uuid, nodeId: Uuid): Boolean {
        return dao.existsByRefKey(NodeFavoriteAdapter.buildRefKey(conversationId.toString(), nodeId.toString()))
    }

    /**
     * 改收藏的自定义名字。
     *
     * 名字为空表示回到默认（显示内容前五个字）。
     */
    suspend fun renameFavorite(refKey: String, customName: String?) {
        val entity = dao.getByRefKey(refKey) ?: return
        val meta = NodeFavoriteAdapter.decodeMeta(entity) ?: return
        val updated = entity.copy(
            metaJson = JsonInstant.encodeToString(
                meta.copy(customName = customName?.trim()?.takeIf { it.isNotEmpty() })
            ),
            updatedAt = System.currentTimeMillis(),
        )
        dao.upsert(updated)
    }

    /**
     * 一次把标签设成这一组（电脑上勾选后整组提交，省得来回 toggle）。
     */
    suspend fun setFavoriteTags(refKey: String, tags: List<String>) {
        val entity = dao.getByRefKey(refKey) ?: return
        val meta = NodeFavoriteAdapter.decodeMeta(entity) ?: return
        val cleaned = tags.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (cleaned == meta.tags) return
        val updated = entity.copy(
            metaJson = JsonInstant.encodeToString(meta.copy(tags = cleaned)),
            updatedAt = System.currentTimeMillis(),
        )
        dao.upsert(updated)
    }

    /**
     * 给收藏加 / 去一个分类标签。
     */
    suspend fun toggleFavoriteTag(refKey: String, tag: String) {
        val entity = dao.getByRefKey(refKey) ?: return
        val meta = NodeFavoriteAdapter.decodeMeta(entity) ?: return
        val clean = tag.trim()
        if (clean.isEmpty()) return
        val tags = if (meta.tags.contains(clean)) {
            meta.tags - clean
        } else {
            meta.tags + clean
        }
        val updated = entity.copy(
            metaJson = JsonInstant.encodeToString(meta.copy(tags = tags)),
            updatedAt = System.currentTimeMillis(),
        )
        dao.upsert(updated)
    }

    /**
     * 摘掉一个标签。
     */
    suspend fun removeTag(refKey: String, tag: String) {
        val entity = dao.getByRefKey(refKey) ?: return
        val meta = NodeFavoriteAdapter.decodeMeta(entity) ?: return
        if (!meta.tags.contains(tag)) return
        dao.upsert(
            entity.copy(
                metaJson = JsonInstant.encodeToString(meta.copy(tags = meta.tags - tag)),
                updatedAt = System.currentTimeMillis(),
            )
        )
    }

    /**
     * 把一个标签换成另一个（标签改名时用）。
     */
    suspend fun removeTagAndAdd(refKey: String, old: String, new: String) {
        val entity = dao.getByRefKey(refKey) ?: return
        val meta = NodeFavoriteAdapter.decodeMeta(entity) ?: return
        if (!meta.tags.contains(old)) return
        val tags = (meta.tags - old) + new
        dao.upsert(
            entity.copy(
                metaJson = JsonInstant.encodeToString(meta.copy(tags = tags)),
                updatedAt = System.currentTimeMillis(),
            )
        )
    }
}
