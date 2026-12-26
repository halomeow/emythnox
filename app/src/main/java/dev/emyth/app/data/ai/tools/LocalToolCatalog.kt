/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.data.ai.tools

/**
 * 本地工具的稳定名字与中文标题。
 *
 * 桌面端「伴生」页要给人一串开关，但 [LocalToolOption] 是 sealed class，
 * 序列化出去是带 type 判别符的对象，不适合当 HTTP 里的字符串用。
 * 这里给每个选项一个稳定 key（跟 @SerialName 一致）和一句中文标题，
 * 两端都靠这张表对齐：手机存的是 sealed class，电脑只认 key。
 */
data class LocalToolEntry(
    val key: String,
    val label: String,
)

fun LocalToolOption.catalogKey(): String = when (this) {
    LocalToolOption.JavascriptEngine -> "javascript_engine"
    LocalToolOption.TimeInfo -> "time_info"
    LocalToolOption.Clipboard -> "clipboard"
    LocalToolOption.Tts -> "tts"
    LocalToolOption.RequestVoiceCall -> "request_voice_call"
    LocalToolOption.AskUser -> "ask_user"
    LocalToolOption.Sms -> "sms"
    LocalToolOption.Calendar -> "calendar"
    LocalToolOption.WebFetch -> "web_fetch"
    LocalToolOption.ListZipContents -> "list_zip_contents"
    LocalToolOption.CheckTokenUsage -> "check_token_usage"
    LocalToolOption.AllowSkipReply -> "allow_skip_reply"
    LocalToolOption.Workflows -> "workflows"
    LocalToolOption.ScreenAutomation -> "screen_automation"
    LocalToolOption.Ssh -> "ssh"
    LocalToolOption.Configure -> "configure_mcp"
    LocalToolOption.GenerateImage -> "generate_image"
    LocalToolOption.EditImage -> "edit_image"
    LocalToolOption.SetReferenceImage -> "set_reference_image"
    LocalToolOption.Island -> "island"
    LocalToolOption.MessageRecall -> "message_recall"
    LocalToolOption.MessageQuote -> "message_quote"
    LocalToolOption.LocalFiles -> "local_files"
    LocalToolOption.LocalMusic -> "local_music"
    LocalToolOption.Workshop -> "workshop"
}

/** 桌面端能展示、能开关的全部本地工具，顺序就是设置页里那一串 */
val LOCAL_TOOL_CATALOG: List<LocalToolEntry> = listOf(
    LocalToolEntry("time_info", "时间"),
    LocalToolEntry("local_music", "私语唱片"),
    LocalToolEntry("workshop", "工坊"),
    LocalToolEntry("local_files", "本地文件"),
    LocalToolEntry("ask_user", "反问"),
    LocalToolEntry("clipboard", "剪贴板"),
    LocalToolEntry("tts", "朗读"),
    LocalToolEntry("javascript_engine", "JavaScript"),
    LocalToolEntry("web_fetch", "抓网页"),
    LocalToolEntry("list_zip_contents", "看压缩包"),
    LocalToolEntry("check_token_usage", "查用量"),
    LocalToolEntry("generate_image", "画图"),
    LocalToolEntry("edit_image", "改图"),
    LocalToolEntry("set_reference_image", "参考图"),
    LocalToolEntry("calendar", "日历"),
    LocalToolEntry("sms", "短信"),
    LocalToolEntry("screen_automation", "屏幕自动化"),
    LocalToolEntry("ssh", "SSH"),
    LocalToolEntry("workflows", "工作流"),
    LocalToolEntry("configure_mcp", "配置 MCP"),
    LocalToolEntry("allow_skip_reply", "允许不回复"),
    LocalToolEntry("message_recall", "撤回消息"),
    LocalToolEntry("message_quote", "引用消息"),
    LocalToolEntry("request_voice_call", "语音通话"),
    LocalToolEntry("island", "灵动岛"),
)

fun localToolByKey(key: String): LocalToolOption? = when (key) {
    "javascript_engine" -> LocalToolOption.JavascriptEngine
    "time_info" -> LocalToolOption.TimeInfo
    "clipboard" -> LocalToolOption.Clipboard
    "tts" -> LocalToolOption.Tts
    "request_voice_call" -> LocalToolOption.RequestVoiceCall
    "ask_user" -> LocalToolOption.AskUser
    "sms" -> LocalToolOption.Sms
    "calendar" -> LocalToolOption.Calendar
    "web_fetch" -> LocalToolOption.WebFetch
    "list_zip_contents" -> LocalToolOption.ListZipContents
    "check_token_usage" -> LocalToolOption.CheckTokenUsage
    "allow_skip_reply" -> LocalToolOption.AllowSkipReply
    "workflows" -> LocalToolOption.Workflows
    "screen_automation" -> LocalToolOption.ScreenAutomation
    "ssh" -> LocalToolOption.Ssh
    "configure_mcp" -> LocalToolOption.Configure
    "generate_image" -> LocalToolOption.GenerateImage
    "edit_image" -> LocalToolOption.EditImage
    "set_reference_image" -> LocalToolOption.SetReferenceImage
    "island" -> LocalToolOption.Island
    "message_recall" -> LocalToolOption.MessageRecall
    "message_quote" -> LocalToolOption.MessageQuote
    "local_files" -> LocalToolOption.LocalFiles
    "local_music" -> LocalToolOption.LocalMusic
    "workshop" -> LocalToolOption.Workshop
    else -> null
}

object LocalToolCatalog {
    private val byKey = LOCAL_TOOL_CATALOG.associateBy { it.key }

    val all: List<LocalToolEntry> get() = LOCAL_TOOL_CATALOG

    fun label(key: String): String = byKey[key]?.label ?: key

    fun normalize(keys: Iterable<String>): Set<String> = keys.filter { byKey.containsKey(it) }.toSet()
}
