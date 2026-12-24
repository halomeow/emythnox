/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.pages.memory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import dev.emyth.app.data.datastore.SettingsStore
import dev.emyth.app.data.db.entity.MemoryBankEntity
import dev.emyth.app.data.service.MemoryBankService
import dev.emyth.app.data.db.dao.TagStat
import dev.emyth.app.data.service.MemoryTagger
import dev.emyth.app.data.db.entity.MemoryEntryEntity
import dev.emyth.app.data.db.entity.MemoryTagEntity

/**
 * 记忆柜的 ViewModel。
 *
 * 之前这里读的是旧 `memory_bank` 表，而 AI 实际读写的是新版 `memory_entries`，
 * 于是出现「AI 记得、用户看不见」。现在两个入口共用同一张表：
 * 记忆柜看到的，就是每次对话里被磁铁召回的那批条目。
 */
class MemoryBankVM(
    private val memoryBankService: MemoryBankService,
    private val settingsStore: SettingsStore,
) : ViewModel() {

    /** assistantId -> 角色名（来自设置里的助手列表） */
    private val _assistantLabels = MutableStateFlow<Map<String, String>>(emptyMap())
    val assistantLabels: StateFlow<Map<String, String>> = _assistantLabels.asStateFlow()

    private val _entries = MutableStateFlow<List<MemoryEntryEntity>>(emptyList())
    val entries: StateFlow<List<MemoryEntryEntity>> = _entries.asStateFlow()

    /** entryId -> 四轴标签，用于在卡片上显示「它为什么会想起这条」 */
    private val _tags = MutableStateFlow<Map<Int, List<MemoryTagEntity>>>(emptyMap())
    val tags: StateFlow<Map<Int, List<MemoryTagEntity>>> = _tags.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedAssistantId = MutableStateFlow<String?>(null)
    val selectedAssistantId: StateFlow<String?> = _selectedAssistantId.asStateFlow()

    private val _assistantIds = MutableStateFlow<List<String>>(emptyList())
    val assistantIds: StateFlow<List<String>> = _assistantIds.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _total = MutableStateFlow(0)
    val total: StateFlow<Int> = _total.asStateFlow()

    /** 三个视图：记忆 / 日记 / 标签 */
    enum class View { MEMORY, DIARY, TAGS }

    private val _view = MutableStateFlow(View.MEMORY)
    val view: StateFlow<View> = _view.asStateFlow()

    /** 标签体系：每个轴上的标签与条数 */
    private val _tagStats = MutableStateFlow<List<TagStat>>(emptyList())
    val tagStats: StateFlow<List<TagStat>> = _tagStats.asStateFlow()

    /** 当前按哪个标签筛（null = 不筛） */
    private val _tagFilter = MutableStateFlow<TagFilter?>(null)
    val tagFilter: StateFlow<TagFilter?> = _tagFilter.asStateFlow()

    data class TagFilter(val axis: String, val tag: String)

    private val _diaries = MutableStateFlow<List<MemoryEntryEntity>>(emptyList())
    val diaries: StateFlow<List<MemoryEntryEntity>> = _diaries.asStateFlow()

    private val _todayCount = MutableStateFlow(0)
    val todayCount: StateFlow<Int> = _todayCount.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _loading.value = true
            try {
                val knownNames = buildMap {
                    settingsStore.settingsFlow.value.assistants.forEach { a ->
                        put(a.id.toString(), a.name.ifBlank { "未命名助手" })
                    }
                }
                _assistantLabels.value = knownNames
                val dbIds = memoryBankService.getAssistantIds()
                val withGlobal = dbIds + listOf(MemoryBankService.GLOBAL_FILTER)
                _assistantIds.value = withGlobal
                val assistantId = _selectedAssistantId.value
                _total.value = memoryBankService.countEntries(assistantId)
                _todayCount.value = memoryBankService.countEntriesToday(assistantId)

                val keyword = _searchQuery.value.trim()
                val filter = _tagFilter.value
                val list = when {
                    filter != null -> memoryBankService.entriesByTag(filter.axis, filter.tag, 300)
                    keyword.isEmpty() -> memoryBankService.listEntriesForUi(assistantId, 300)
                    else -> memoryBankService.searchEntries(keyword, assistantId, 300)
                }
                _entries.value = list
                _tags.value = memoryBankService.tagsOfEntries(list.map { it.id })
                _diaries.value = memoryBankService.listDiaries(30)
                _tagStats.value = memoryBankService.tagStats()
            } finally {
                _loading.value = false
            }
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
        load()
    }

    fun setView(view: View) {
        _view.value = view
    }

    /** 点一个标签：筛出挂着它的记忆 */
    fun filterByTag(axis: String, tag: String) {
        _tagFilter.value = TagFilter(axis, tag)
        _view.value = View.MEMORY
        load()
    }

    fun clearTagFilter() {
        _tagFilter.value = null
        load()
    }

    /** 手改标签：标 manual，重打标不会冲掉 */
    fun addTag(entryId: Int, axis: String, tag: String) {
        viewModelScope.launch {
            memoryBankService.addManualTag(entryId, axis, tag)
            load()
        }
    }

    /** 摘掉一条记忆上的某个标签 */
    fun removeTag(tagId: Int) {
        viewModelScope.launch {
            memoryBankService.removeTag(tagId)
            load()
        }
    }

    /** 标签体系改名：所有记忆一起改 */
    fun renameTagValue(axis: String, from: String, to: String) {
        viewModelScope.launch {
            memoryBankService.renameTagValue(axis, from, to)
            _tagStats.value = memoryBankService.tagStats()
            load()
        }
    }

    /** 标签体系删除：所有记忆上批量解绑 */
    fun deleteTagValue(axis: String, tag: String) {
        viewModelScope.launch {
            memoryBankService.deleteTagValue(axis, tag)
            if (_tagFilter.value?.let { it.axis == axis && it.tag == tag } == true) {
                _tagFilter.value = null
            }
            _tagStats.value = memoryBankService.tagStats()
            load()
        }
    }

    fun setSelectedAssistantId(assistantId: String?) {
        _selectedAssistantId.value = assistantId
        load()
    }

    /** 从记忆里抹掉一条：软删，召回不再命中 */
    fun forget(id: Int) {
        viewModelScope.launch {
            memoryBankService.forgetEntry(id)
            load()
        }
    }

    /** 改写一条记忆的正文，改完重新打标 */
    fun rewrite(id: Int, detail: String) {
        viewModelScope.launch {
            memoryBankService.editEntry(id, detail)
            load()
        }
    }

    /** 手写一条新记忆 */
    fun remember(detail: String) {
        viewModelScope.launch {
            memoryBankService.rememberEntry(
                detail = detail,
                assistantId = _selectedAssistantId.value,
                sourceType = "manual",
            )
            load()
        }
    }

    /** 给还没打标的历史条目补摘要与四轴 */
    fun tagPending() {
        viewModelScope.launch {
            _loading.value = true
            try {
                memoryBankService.tagPendingEntries(60)
                load()
            } finally {
                _loading.value = false
            }
        }
    }
}