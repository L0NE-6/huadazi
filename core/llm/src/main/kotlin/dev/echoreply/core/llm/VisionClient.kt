package dev.echoreply.core.llm

/** 视觉识别客户端：把图片（base64）交给视觉模型，返回文字描述。 */
interface VisionClient {
    suspend fun describe(
        endpoint: String,
        apiKey: String,
        model: String,
        imageBase64: String,
        mime: String,
        prompt: String,
    ): String
}
