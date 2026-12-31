package dev.echoreply.core.llm

/** 语音识别客户端：把音频转写为文字。 */
interface AsrClient {
    suspend fun transcribe(
        endpoint: String,
        apiKey: String,
        model: String,
        audio: ByteArray,
        filename: String,
        mime: String,
    ): String
}
