package dev.echoreply.core.llm

import okhttp3.OkHttpClient

/** 语音识别客户端工厂（OpenAI 兼容 /audio/transcriptions）。 */
object AsrClientFactory {

    fun create(http: OkHttpClient = defaultHttp()): AsrClient = OpenAiAsrClient(http)

    fun defaultHttp(): OkHttpClient = LlmClientFactory.defaultHttp()
}
