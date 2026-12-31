package dev.echoreply.core.prompt

/** 语气风格：全部为项目自有文案。 */
object StylePresets {
    data class Style(val id: String, val label: String, val instruction: String)

    val all = listOf(
        Style("concise", "简洁", "短句为主，不超过 25 字，像平时微信随手打字。"),
        Style("warm", "温和", "语气友好、有温度，先照顾对方感受。"),
        Style("humor", "轻松幽默", "可以带一点玩笑和调侃，但不冒犯。"),
        Style("formal", "得体正式", "用词克制、礼貌，适合工作或不太熟的人。"),
        Style("flirty", "暧昧撩人", "轻轻试探、留一点想象空间，不油腻。"),
        Style("direct", "干脆直接", "不绕弯子，一句话把意思说清楚。"),
    )

    fun byId(id: String): Style = all.firstOrNull { it.id == id } ?: all.first()
}
