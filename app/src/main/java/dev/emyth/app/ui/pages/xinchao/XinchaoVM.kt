/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE
 */

package dev.emyth.app.ui.pages.xinchao

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.emyth.app.data.datastore.SettingsStore
import dev.emyth.app.data.datastore.XinchaoSetting
import dev.emyth.app.data.xinchao.XinchaoCabinSnapshot
import dev.emyth.app.data.xinchao.XinchaoClient
import dev.emyth.app.data.xinchao.XinchaoNow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * 心潮页面的状态。
 *
 * 页面只读心潮递过来的东西，不在 App 侧再算一遍驱力：
 * 状态以心潮自己那份为准，两边各算一套迟早对不上。
 */
data class XinchaoUiState(
    val now: XinchaoNow = XinchaoNow(),
    val setting: XinchaoSetting = XinchaoSetting(),
    val loading: Boolean = false,
    val notice: String? = null,
    val cabin: XinchaoCabinSnapshot? = null,
    val cabinLoading: Boolean = false,
    val cabinNotice: String? = null,
)

class XinchaoVM(
    private val settingsStore: SettingsStore,
    private val client: XinchaoClient,
) : ViewModel() {

    private val _state = MutableStateFlow(XinchaoUiState())
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            settingsStore.settingsFlow.collect { settings ->
                _state.update { it.copy(setting = settings.xinchaoSetting) }
            }
        }
        refresh()
        refreshCabin()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            val now = runCatching { client.now() }.getOrDefault(XinchaoNow(available = false, error = "连接失败"))
            _state.update { it.copy(now = now, loading = false) }
        }
    }

    fun refreshCabin() {
        viewModelScope.launch {
            _state.update { it.copy(cabinLoading = true, cabinNotice = null) }
            val result = runCatching { client.cabinSnapshot() }
            val snap = result.getOrNull()?.getOrNull() ?: XinchaoCabinSnapshot()
            _state.update {
                it.copy(
                    cabin = snap,
                    cabinLoading = false,
                    cabinNotice = if (result.isFailure) "小屋读不到（看板令牌没填或服务没开）" else null,
                )
            }
        }
    }

    fun unlockNote(noteId: String, locked: Boolean = false) {
        val id = noteId.trim()
        if (id.isBlank()) return
        viewModelScope.launch {
            val result = client.cabinUnlock(id, locked)
            val msg = result.map { if (locked) "已重新锁上" else "锁已打开" }
                .getOrElse { e -> "失败：${e.message ?: ""}" }
            _state.update { it.copy(cabinNotice = msg) }
            refreshCabin()
        }
    }

    fun settle() {
        viewModelScope.launch {
            val result = client.settle()
            _state.update {
                it.copy(notice = result.getOrElse { e -> "结算失败：${e.message ?: "心潮没起来"}" })
            }
            refresh()
        }
    }

    fun updateSetting(transform: (XinchaoSetting) -> XinchaoSetting) {
        viewModelScope.launch {
            settingsStore.update { settings ->
                settings.copy(xinchaoSetting = transform(settings.xinchaoSetting))
            }
            refresh()
        }
    }


    /** 告诉她一句话：当作一次真对话，会抬驱力、改情绪 */
    fun say(text: String) {
        val t = text.trim()
        if (t.isBlank()) return
        viewModelScope.launch {
            val result = client.say(t)
            _state.update {
                it.copy(notice = result.getOrElse { e -> "没发出去：${e.message ?: "心潮没起来"}" })
            }
            refresh()
        }
    }

    fun clearNotice() = _state.update { it.copy(notice = null) }
}
