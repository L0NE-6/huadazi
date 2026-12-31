package dev.echoreply.hook.common

/**
 * 聊天消息行提取与噪声过滤（纯 Kotlin，不依赖 Android API）。
 *
 * 运行时从聊天列表里按行抽出文本，交给 [pickLastIncoming] 选出最后一条
 * 「对方发来的、非系统、非噪声」的文本；[isNoise] / [cleanText] 也可单独使用。
 */
object ChatText {

    data class Row(
        val text: String,
        val fromMe: Boolean = false,
        val system: Boolean = false,
        /** 语音消息的本地文件路径（仅语音行有值；其它行为 null）。 */
        val voicePath: String? = null,
    )

    /** 连续空白（含换行、制表符、全角空格、不换行空格）压成一个空格。 */
    private val WHITESPACE_REGEX = Regex("""[\s\u00A0\u3000]+""")

    private const val DAY_WORD = "(?:刚刚|昨天|今天|前天)"
    private const val WEEK_WORD = "(?:星期|周)[一二三四五六日天]"
    private const val MERIDIEM = "(?:凌晨|早上|早晨|上午|中午|下午|傍晚|晚上|夜里)"
    private const val CLOCK = """\d{1,2}[:：]\d{2}(?::\d{2})?"""
    private const val DATE_YMD = """\d{4}[-/.年]\d{1,2}[-/.月]\d{1,2}日?"""
    private const val DATE_MD = """\d{1,2}月\d{1,2}[日号]"""

    /** 纯时间 / 日期+时间：12:30、上午 10:05、下午3:20、昨天 12:30、星期三 12:30、2026-01-01 12:00 … */
    private val DATE_TIME_REGEX = Regex(
        """^(?:(?:$DATE_YMD|$DATE_MD)\s*)?(?:$DAY_WORD\s*)?(?:$WEEK_WORD\s*)?(?:$MERIDIEM\s*)?$CLOCK(?:\s*(?:am|pm))?$""",
        RegexOption.IGNORE_CASE,
    )

    /** 纯日期：2026/1/1、1月1日、2026-01-01、2026年1月1日 … */
    private val PURE_DATE_REGEX = Regex("""^(?:$DATE_YMD|$DATE_MD)(?:\s*$WEEK_WORD)?$""")

    /** 纯相对日期 / 星期：刚刚、昨天、今天、前天、星期三、周三 … */
    private val DAY_ONLY_REGEX = Regex("""^(?:$DAY_WORD|$WEEK_WORD)$""")

    /** 聊天占位符表情（如 [图片]、[语音]、[表情]）。 */
    private val EMOJI_PLACEHOLDERS = listOf(
        "图片", "语音", "表情", "动画表情", "视频", "位置", "名片", "文件",
        "链接", "小程序", "转账", "红包", "聊天记录", "音乐", "视频号", "卡券",
    )

    /** 整行只由一个或多个占位符组成（允许中间有空白）。 */
    private val EMOJI_PLACEHOLDER_REGEX = Regex(
        "(?:[\\[【](?:${EMOJI_PLACEHOLDERS.joinToString("|")})[\\]】])+"
    )

    /** 系统提示关键词：整行包含即视为噪声。 */
    private val SYSTEM_KEYWORDS = listOf(
        "以下为新消息",
        "以上是历史消息",
        "加入了群聊",
        "邀请",
        "修改群名为",
        "群公告",
        "现在可以开始聊天了",
        "已添加",
        "开启了朋友验证",
        "被对方拒收",
        "对方还不是你的朋友",
        "领取了你的红包",
        "微信转账",
        "已收款",
        "已退还",
        "拍了拍",
    )

    /**
     * 撤回提示：「撤回了一条消息」必须位于行尾（最多再跟「重新编辑」/句末标点），
     * 且前缀较短；这样「我撤回了一条消息吗哈哈」这类正常聊天不会被误杀。
     */
    private val RECALL_REGEX = Regex(
        """^.{0,24}撤回了一条消息\s*[，,]?\s*(?:重新编辑)?[。.!！]?$"""
    )

    /**
     * 取最后一条「对方发来的、非系统、非噪声」文本；没有则返回 null。
     * 返回前会经过 [cleanText] 规整。
     */
    fun pickLastIncoming(rows: List<Row>): String? {
        for (row in rows.asReversed()) {
            if (row.fromMe || row.system) continue
            if (row.text.isBlank()) continue
            if (isNoise(row.text)) continue
            return cleanText(row.text)
        }
        return null
    }

    /**
     * 是否噪声：空白、纯标点/纯数字、时间日期、系统提示、拍一拍、撤回提示、加群提示、
     * 纯表情占位（[图片] 等）都算噪声；正常聊天句子不算。
     */
    fun isNoise(text: String): Boolean {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return true

        val compact = WHITESPACE_REGEX.replace(trimmed, "")
        if (compact.isEmpty()) return true
        if (EMOJI_PLACEHOLDER_REGEX.matches(compact)) return true

        val normalized = WHITESPACE_REGEX.replace(trimmed, " ").trim()
        if (DATE_TIME_REGEX.matches(normalized)) return true
        if (PURE_DATE_REGEX.matches(normalized)) return true
        if (DAY_ONLY_REGEX.matches(normalized)) return true
        if (isSystemNotice(normalized)) return true

        // 纯标点 / 纯符号 / 纯 emoji 算噪声；纯数字（「1」「666」）是正常聊天回复，不算噪声。
        if (normalized.none { it.isLetterOrDigit() }) return true

        return false
    }

    /**
     * 规整文本：去首尾空白，把连续空白 / 换行压成单个空格；空文本返回 ""。
     */
    fun cleanText(text: String): String {
        if (text.isEmpty()) return ""
        return WHITESPACE_REGEX.replace(text, " ").trim()
    }

    private val IMAGE_PLACEHOLDERS = listOf("[图片]", "[照片]", "[Image]", "[image]")

    /** 语音占位符（结构化读取与视图读取可能出现的两种写法）。 */
    private val VOICE_PLACEHOLDERS = setOf("[语音]", "[语音消息]")

    /** 是否图片占位符（[图片] / [照片] / [Image]，忽略大小写与首尾空白）。 */
    fun isImagePlaceholder(text: String): Boolean {
        val trimmed = text.trim()
        return IMAGE_PLACEHOLDERS.any { trimmed.equals(it, ignoreCase = true) }
    }

    /** 是否语音占位符（[语音] / [语音消息]，忽略首尾空白）。 */
    fun isVoicePlaceholder(text: String): Boolean = text.trim() in VOICE_PLACEHOLDERS

    private fun isSystemNotice(text: String): Boolean {
        if (SYSTEM_KEYWORDS.any { text.contains(it) }) return true
        if (RECALL_REGEX.matches(text)) return true
        return false
    }
}
