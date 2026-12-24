/*
 * Emyth
 * 衍生自 RikkaHub (https://github.com/rikkahub/rikkahub)，原作者 RE
 * 本项目基于 GNU AGPL v3 开源，详见根目录 LICENSE 文件
 */

package dev.emyth.app.data.service

/**
 * 自动记入的闸门。
 *
 * 记忆不是聊天记录：每句都存，库很快就变成噪音，召回反而更差。
 * 这里只做一件事——判断这一句值不值得当记忆留下，判断全程离线、确定性。
 *
 * 留下来的主要是「信息」：在做什么、喜欢什么、发生过什么、计划什么。
 * 寒暄、应声、纯情绪宣泄、太短的句子都放过。
 */
object MemoryIntake {

    /** 短于这个长度的，基本是「嗯」「好的」「晚安」，不值得占一条 */
    private const val MIN_LENGTH = 6

    private const val MAX_LENGTH = 500

    /** 纯寒暄/应声：整句只由这些词和标点组成时放过 */
    private val FILLERS = setOf(
        "在吗", "在不在", "在么", "早安", "早", "晚安", "睡了", "好的", "好", "行", "可以",
        "嗯", "嗯嗯", "哦", "噢", "啊", "哈", "哈哈", "哈哈哈", "谢谢", "多谢", "辛苦了",
        "拜拜", "再见", "回头聊", "稍等", "等一下", "收到", "知道了", "明白了", "ok", "okay",
        "hi", "hello", "hey", "thanks", "bye", "good night", "good morning",
    )

    /** 出现这些词，说明这句里有可留的信息 */
    private val SIGNALS = listOf(
        "我", "我们", "你", "他", "她", "它", "家", "爸", "妈", "朋友", "同事", "老板",
        "喜欢", "讨厌", "想要", "打算", "计划", "准备", "决定", "开始", "做完", "完成",
        "工作", "上班", "加班", "项目", "代码", "编译", "写", "改", "修", "上线",
        "学", "考试", "课", "书", "看", "读", "电影", "音乐", "游戏", "画",
        "吃", "喝", "睡", "累", "疼", "病", "医院", "药",
        "生日", "纪念", "答应", "约", "见面", "回家", "搬家", "旅行", "去", "来",
        "记住", "别忘", "重要", "以后", "下次", "每天", "总是", "从来不",
        "remember", "prefer", "always", "never", "plan", "decide", "work", "project",
    )

    /**
     * 这一句值不值得记。
     *
     * @return true 表示可以入库当一条 message 来源的记忆
     */
    fun worthRemembering(raw: String): Boolean {
        val text = raw.trim()
        if (text.length < MIN_LENGTH || text.length > MAX_LENGTH) return false

        // 只剩标点/表情/空白，没有内容
        val plain = text.filter { it.isLetterOrDigit() || it.code > 0x2E80 }
        if (plain.length < MIN_LENGTH) return false

        // 整句就是寒暄：去掉标点后和某个 filler 相等，或在 filler 的重复组合里
        val normalized = text
            .filter { it.isLetterOrDigit() || it.code > 0x2E80 }
            .lowercase()
        if (normalized.isBlank()) return false
        if (FILLERS.any { normalized == it || normalized == it.repeat(2) }) return false

        // 纯情绪词、没有信息量
        if (normalized.length <= 12 && EMOTION_ONLY.any { normalized == it }) return false

        // 有信息信号才算数
        return SIGNALS.any { text.contains(it, ignoreCase = true) }
    }

    private val EMOTION_ONLY = listOf(
        "好累", "累死了", "好困", "困了", "好烦", "烦死了", "难过", "不开心", "开心",
        "无聊", "没意思", "压力好大", "想哭", "哈哈", "笑死", "难受", "emo",
    )
}
