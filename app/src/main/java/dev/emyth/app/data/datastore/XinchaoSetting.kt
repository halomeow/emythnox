/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.data.datastore

import kotlinx.serialization.Serializable

/**
 * 心潮连接设置。
 *
 * 心潮是在本机跑的独立状态服务（proot 里的 Node 进程），
 * 默认监听回环地址，所以这里存的是「本机地址 + 一个令牌」，不含任何公网信息。
 */
@Serializable
data class XinchaoSetting(
    /** 是否接入：关掉之后页面只显示引导，不影响聊天 */
    val enabled: Boolean = true,
    /** 服务地址，默认本机 */
    val endpoint: String = "http://127.0.0.1:18110",
    /** 服务令牌，对应心潮的 SERVICE_TOKEN */
    val token: String = "224738db746170656cf788f7847e9782250229ca56f1840885218d308582b68c",
    /** 是否把「此刻」注入主动消息，让它带着当下的状态来找人 */
    val injectToProactive: Boolean = true,
    /** 是否把「此刻」注入正常聊天 */
    val injectToChat: Boolean = true,
    /** 看板令牌：读小屋来信、开锁要用。对应心潮的 DASHBOARD_ACCESS_TOKEN。 */
    val dashboardToken: String = "nox-kikiri-dashboard-token-20261123-7e4a1c93f0d2",
)
