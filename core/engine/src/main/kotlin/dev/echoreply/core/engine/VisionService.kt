package dev.echoreply.core.engine

import dev.echoreply.core.config.EchoConfig
import dev.echoreply.core.llm.LlmException
import dev.echoreply.core.llm.VisionClient
import dev.echoreply.core.llm.VisionClientFactory

/** 视觉识别服务：按配置把图片交给用户自己的视觉模型，返回文字描述。 */
class VisionService(
    private val clientFactory: (String) -> VisionClient = { VisionClientFactory.create(it) },
) {
    suspend fun describe(
        config: EchoConfig,
        imageBase64: String,
        mime: String = "image/jpeg",
        prompt: String = "用一句话描述这张图片的内容，供聊天回复参考。",
    ): String {
        val vision = config.vision
        if (!vision.enabled || vision.endpoint.isBlank() || vision.key.isBlank()) {
            throw LlmException("视觉识别未配置")
        }
        return clientFactory(vision.endpoint).describe(
            endpoint = vision.endpoint,
            apiKey = vision.key,
            model = vision.name,
            imageBase64 = imageBase64,
            mime = mime,
            prompt = prompt,
        )
    }
}
