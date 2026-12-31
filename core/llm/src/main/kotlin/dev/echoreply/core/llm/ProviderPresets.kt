package dev.echoreply.core.llm

data class ProviderPreset(
    val id: String,
    val label: String,
    val kind: String,
    val endpoint: String,
    val defaultModel: String,
)

/** 常见 OpenAI 兼容 / Anthropic / Gemini 接口预设（全部为公开官方地址，不含任何第三方中转）。 */
object ProviderPresets {
    const val ANTHROPIC_ENDPOINT = "https://api.anthropic.com/v1/messages"
    const val GEMINI_ENDPOINT = "https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent"

    val all = listOf(
        ProviderPreset("deepseek", "DeepSeek", "openai-compatible", "https://api.deepseek.com/v1/chat/completions", "deepseek-chat"),
        ProviderPreset("qwen", "通义千问", "openai-compatible", "https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions", "qwen-plus"),
        ProviderPreset("kimi", "Kimi", "openai-compatible", "https://api.moonshot.cn/v1/chat/completions", "moonshot-v1-8k"),
        ProviderPreset("openai", "OpenAI", "openai-compatible", "https://api.openai.com/v1/chat/completions", "gpt-4o-mini"),
        ProviderPreset("claude", "Claude", "anthropic", ANTHROPIC_ENDPOINT, "claude-sonnet-4-20250514"),
        ProviderPreset("gemini", "Gemini", "gemini", GEMINI_ENDPOINT, "gemini-2.0-flash"),
        ProviderPreset("zhipu", "智谱 GLM", "openai-compatible", "https://open.bigmodel.cn/api/paas/v4/chat/completions", "glm-4-flash"),
        ProviderPreset("siliconflow", "硅基流动", "openai-compatible", "https://api.siliconflow.cn/v1/chat/completions", "Qwen/Qwen2.5-7B-Instruct"),
        ProviderPreset("ark", "火山方舟", "openai-compatible", "https://ark.cn-beijing.volces.com/api/v3/chat/completions", "ep-xxxx"),
        ProviderPreset("qianfan", "百度千帆", "openai-compatible", "https://qianfan.baidubce.com/v2/chat/completions", "ernie-4.0-8k"),
        ProviderPreset("hunyuan", "腾讯混元", "openai-compatible", "https://api.hunyuan.cloud.tencent.com/v1/chat/completions", "hunyuan-turbos-latest"),
        ProviderPreset("minimax", "MiniMax", "openai-compatible", "https://api.minimaxi.com/v1/text/chatcompletion_v2", "MiniMax-Text-01"),
        ProviderPreset("openrouter", "OpenRouter", "openai-compatible", "https://openrouter.ai/api/v1/chat/completions", "openai/gpt-4o-mini"),
        ProviderPreset("custom", "自定义 / 本地代理", "openai-compatible", "http://127.0.0.1:3000/v1/chat/completions", ""),
    )

    fun byId(id: String): ProviderPreset = all.firstOrNull { it.id == id } ?: all.last()
}
