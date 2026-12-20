/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.data.repository

import android.content.Context
import android.util.Log
import dev.emyth.app.data.datastore.SettingsStore
import dev.emyth.app.ui.theme.ThemePack
import dev.emyth.app.utils.JsonInstant
import kotlinx.coroutines.flow.filterNot
import kotlinx.coroutines.flow.first

/**
 * 内置主题包：从 assets/themes 下的 json 读取并播种进 settings.themePacks。
 *
 * 播种幂等：同 id 已存在就跳过，不会覆盖用户改过的同 id 包，也不会重复堆叠。
 * 解析失败只打日志，不阻塞启动。
 */
class ThemePackRepository(
    private val context: Context,
    private val store: SettingsStore,
) {
    companion object {
        private const val TAG = "ThemePackRepository"
        const val DEFAULT_PACK_ASSET = "themes/default.json"

        /** 全部内置包：新增内置主题只需往这里追加资源路径 */
        val BUILTIN_PACK_ASSETS = listOf(
            DEFAULT_PACK_ASSET,
            "themes/coquette.json",
            "themes/plain.json",
        )

        /**
         * 内置包解析结果缓存：asset 读一次就够，不用每次进页面都重读。
         */
        @Volatile
        private var cachedBuiltin: List<ThemePack>? = null

        /**
         * 按 id 解析一个主题包：先查已存储的，再回落到内置包。
         *
         * 内置包播种是「冷启动写一次」，可能被启动期其它写入冲掉；
         * 所以运行时解析也回落内置包，选中内置包时皮肤一定生效。
         */
        fun resolve(context: Context, id: String?, stored: List<ThemePack>): ThemePack? {
            if (id.isNullOrBlank()) return null
            stored.firstOrNull { it.id == id }?.let { return it }
            return builtinPacks(context).firstOrNull { it.id == id }
        }

        /**
         * 取全部内置包（带缓存）。
         *
         * 做成静态入口，界面层直接调它合并列表，不需要自己拿 Context。
         */
        fun builtinPacks(context: Context): List<ThemePack> {
            cachedBuiltin?.let { return it }
            val packs = BUILTIN_PACK_ASSETS.mapNotNull { path ->
                runCatching {
                    val json = context.assets.open(path).bufferedReader().use { it.readText() }
                    JsonInstant.decodeFromString(ThemePack.serializer(), json).copy(isBuiltin = true)
                }.onFailure {
                    Log.w(TAG, "readBuiltinPack failed: $path", it)
                }.getOrNull()
            }
            cachedBuiltin = packs
            return packs
        }
    }

    fun readBuiltinPack(assetPath: String = DEFAULT_PACK_ASSET): ThemePack? = runCatching {
        val json = context.assets.open(assetPath).bufferedReader().use { it.readText() }
        JsonInstant.decodeFromString(ThemePack.serializer(), json).copy(isBuiltin = true)
    }.onFailure {
        Log.w(TAG, "readBuiltinPack failed: $assetPath", it)
    }.getOrNull()

    /** 全部内置包（实例版，带缓存）。 */
    fun builtinPacks(): List<ThemePack> = builtinPacks(context)

    suspend fun seedBuiltinPacks() {
        val packs = BUILTIN_PACK_ASSETS.mapNotNull { readBuiltinPack(it) }
        if (packs.isEmpty()) return
        // 冷启动时 settingsFlow 还是 Settings.dummy()（init=true），此时 update() 会打
        // "Cannot update dummy settings" 直接 return，主题包就被静默丢掉了。
        // 所以先等 datastore 产出第一份真实值再写。
        val ready = store.settingsFlow.filterNot { it.init }.first()
        val added = packs.filter { pack -> ready.themePacks.none { it.id == pack.id } }
        if (added.isEmpty()) return
        // 用 update(fn) 基于最新内存值改，避免与启动期其它设置写入互相覆盖
        store.update { current -> current.copy(themePacks = current.themePacks + added) }
        added.forEach { Log.i(TAG, "seedBuiltinPacks: added ${it.name} (${it.id})") }
    }

    /**
     * 内置包 + 已存包合并。
     *
     * 播种是「冷启动时写一次」，但启动期有多个协程并发写设置
     * （launchCount、记忆回填等），任何一次整份回写都可能把新包抹掉。
     * 所以读的时候再合一次：内置包永远在，且按 id 覆盖同名的用户副本。
     *
     * 这样即使播种被别的写入冲掉，界面上也不会少包。
     */
    fun mergeBuiltin(stored: List<ThemePack>): List<ThemePack> {
        val builtin = builtinPacks()
        if (builtin.isEmpty()) return stored
        val builtinIds = builtin.map { it.id }.toSet()
        // 内置包排前面，用户自建包保持原有顺序跟在后面
        return builtin + stored.filter { it.id !in builtinIds }
    }
}
