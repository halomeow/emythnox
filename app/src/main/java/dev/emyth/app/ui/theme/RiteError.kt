/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.ui.theme

import dev.emyth.app.ui.components.ui.toComposeColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import dev.emyth.app.ui.context.LocalDisplaySettings

/**
 * 把设置里的自定义危险色灌进 [Rite.errorOverride]。
 *
 * 全站有 48 处直接读 `Rite.Error`（删除、报错、错误卡片），
 * 逐个改成参数传递不现实，所以在主题顶层统一覆盖一次。
 */
@Composable
fun RiteErrorHost(content: @Composable () -> Unit) {
    val settings = LocalDisplaySettings.current
    val custom = settings.errorTextColor?.let { it.toComposeColor() }
    SideEffect { Rite.errorOverride = custom }
    content()
}
