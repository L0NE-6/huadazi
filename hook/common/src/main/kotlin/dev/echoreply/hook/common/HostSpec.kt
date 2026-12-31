package dev.echoreply.hook.common

/**
 * 视图型宿主规格：把宿主差异（包名、聊天页类名、talker 字段、发送按钮文案、群聊 / 公众号判定规则）
 * 收敛为纯数据配置，供 [ChatPageHooks] / [ChatPageState] / [ChatViewFinder] / [ViewHostAdapter] 等通用逻辑读取。
 *
 * 本类不依赖 Android / Xposed API，可在 JVM 单元测试中直接构造。
 */
data class HostSpec(
    /** 宿主应用包名。 */
    val packageName: String,
    /** 宿主显示名（用于日志与适配器展示）。 */
    val displayName: String,
    /** 聊天页 Activity 类名（精确匹配）。 */
    val chatActivities: Set<String> = emptySet(),
    /** 聊天页类名片段兜底：类名包含任一子串即算聊天页。 */
    val chatActivityContains: List<String> = emptyList(),
    /** 聊天页 Fragment 类名（精确匹配）。 */
    val chatFragments: Set<String> = emptySet(),
    /** 会话 id（talker）可能出现的 Intent extra 键，按优先级排列。 */
    val talkerKeys: List<String>,
    /** 发送按钮的文案 / contentDescription 候选。 */
    val sendLabels: List<String> = listOf("发送", "Send", "send"),
    /** 群聊 talker 后缀。 */
    val groupSuffix: String = "@chatroom",
    /** 公众号 talker 前缀。 */
    val officialPrefix: String = "gh_",
    /** 是否支持自动打招呼（默认关闭；开启后由 [ChatPageHooks] 在聊天页 onResume 时发送招呼语）。 */
    val supportsAutoGreet: Boolean = false,
)
