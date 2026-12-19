/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.data.datastore

import kotlinx.serialization.Serializable

@Serializable
data class VoiceCallSetting(
    // 通话背景色（null = 用默认暖色底）
    val backgroundColor: Long? = null,
    // 通话背景图（本地/远程 URL，空 = 无背景图）
    val backgroundImage: String = "",
    // 字幕正文颜色（null = 默认白色）
    val subtitleColor: Long? = null,
    // 背景图是否按助手区分（false = 全局通用）
    val useAssistantBackground: Boolean = false,
    // 指定助手的背景图：assistantId -> 本地路径
    val assistantBackgrounds: Map<String, String> = emptyMap(),
    // MOSS Live 实时对话（WebSocket /v1/realtime 全双工会话，替代本地 ASR + TTS 流程）
    val mossLiveEnabled: Boolean = false,
    val mossLiveApiKey: String = "",
    val mossLiveVoiceId: String = "",
    val mossLiveBaseUrl: String = "https://api.mosi.cn",
    val mossLiveModel: String = "moss-live-1.1",
    val mossLiveInstructions: String = "",
)
