package dev.echoreply.core.llm

interface LlmClient {
    suspend fun chat(req: LlmRequest): LlmResponse

    /** 流式接口：每收到一段增量回调一次 onDelta，返回完整文本。 */
    suspend fun chatStream(req: LlmRequest, onDelta: (String) -> Unit): LlmResponse
}
