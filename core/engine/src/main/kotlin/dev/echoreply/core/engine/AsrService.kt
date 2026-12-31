package dev.echoreply.core.engine

import dev.echoreply.core.config.EchoConfig
import dev.echoreply.core.llm.AsrClient
import dev.echoreply.core.llm.AsrClientFactory
import dev.echoreply.core.llm.LlmException

/** 语音识别服务：按配置把语音消息交给用户自己的语音模型，返回文字。 */
class AsrService(
    private val client: AsrClient = AsrClientFactory.create(),
) {
    suspend fun transcribe(
        config: EchoConfig,
        audio: ByteArray,
        filename: String = "audio.m4a",
        mime: String = "audio/mp4",
    ): String {
        val asr = config.asr
        if (!asr.enabled || asr.endpoint.isBlank() || asr.key.isBlank()) {
            throw LlmException("语音识别未配置")
        }
        return client.transcribe(
            endpoint = asr.endpoint,
            apiKey = asr.key,
            model = asr.name,
            audio = audio,
            filename = filename,
            mime = mime,
        )
    }
}
