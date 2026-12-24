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
    /**
     * 守护：前台服务每 30 秒摸一次 /health，顺手替它按心跳续在场。
     * 掉线会提醒一次，并尝试执行 [keepAliveCommand] 把服务拉起来。
     */
    val keepAlive: Boolean = false,
    /** 拉起命令，留空则只提醒不动手（心潮跑在 proot / Termux，命令由用户自己给） */
    val keepAliveCommand: String = "",
)
