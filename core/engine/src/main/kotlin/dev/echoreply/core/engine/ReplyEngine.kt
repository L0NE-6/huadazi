package dev.echoreply.core.engine

import dev.echoreply.core.config.EchoConfig
import dev.echoreply.core.llm.LlmClient
import dev.echoreply.core.llm.LlmClientFactory
import dev.echoreply.core.llm.LlmMessage
import dev.echoreply.core.llm.LlmRequest
import dev.echoreply.core.prompt.PromptBuilder
import dev.echoreply.core.prompt.ReplyCandidate
import dev.echoreply.core.prompt.ReplyInput
import dev.echoreply.core.prompt.ResponseParser
import dev.echoreply.core.prompt.Strategy

data class ReplyResult(val candidates: List<ReplyCandidate>, val raw: String)

/**
 * 回复引擎：配置 + 对方消息 → 候选回复。
 * App 的「试一句」与宿主适配器（如微信）共用同一条链路。
 */
class ReplyEngine(
    private val clientFactory: (EchoConfig) -> LlmClient = { LlmClientFactory.create(it.model) },
) {
    suspend fun generate(
        config: EchoConfig,
        incoming: String,
        scene: String = "private",
        memory: List<String> = emptyList(),
        styleSamples: List<String> = emptyList(),
        history: List<Pair<String, String>> = emptyList(),
        onDelta: ((String) -> Unit)? = null,
    ): ReplyResult {
        val strategies = config.reply.strategies
            .map { Strategy.from(it) }
            .ifEmpty { listOf(Strategy.SAFE, Strategy.FOLLOW, Strategy.PUSH) }
        val input = ReplyInput(
            incoming = incoming,
            scene = scene,
            persona = config.reply.persona,
            style = config.reply.style,
            strategies = strategies,
            memory = memory,
            styleSamples = styleSamples,
            history = history,
            candidateCount = config.reply.candidates,
        )
        val pair = PromptBuilder.build(input)
        val stream = config.model.stream && onDelta != null
        val req = LlmRequest(
            model = config.model.name,
            messages = listOf(
                LlmMessage("system", pair.system),
                LlmMessage("user", pair.user),
            ),
            temperature = config.model.temperature,
            maxTokens = config.model.maxTokens,
            stream = stream,
        )
        val client = clientFactory(config)
        val resp = if (stream) {
            client.chatStream(req) { delta -> onDelta?.invoke(delta) }
        } else {
            client.chat(req)
        }
        val parsed = ResponseParser.parse(resp.text, strategies, config.reply.candidates)
        return ReplyResult(parsed, resp.text)
    }
}
