package dev.echoreply.core.engine

import com.sun.net.httpserver.HttpServer
import dev.echoreply.core.config.AsrConfig
import dev.echoreply.core.config.EchoConfig
import dev.echoreply.core.config.VisionConfig
import dev.echoreply.core.llm.AsrClient
import dev.echoreply.core.llm.AsrClientFactory
import dev.echoreply.core.llm.LlmException
import dev.echoreply.core.llm.VisionClient
import dev.echoreply.core.llm.VisionClientFactory
import kotlinx.coroutines.runBlocking
import java.net.InetSocketAddress
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class MultimodalTest {

    /** 本地 mock 上游：记录最近一次请求，按固定状态码与响应体返回。 */
    private class MockUpstream(
        private val status: Int = 200,
        private val response: String = "{}",
    ) : AutoCloseable {
        private val server: HttpServer = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)

        @Volatile var lastMethod: String = ""
        @Volatile var lastPath: String = ""
        @Volatile var lastQuery: String = ""
        @Volatile var lastHeaders: Map<String, String> = emptyMap()
        @Volatile var lastBody: String = ""

        val baseUrl: String get() = "http://127.0.0.1:${server.address.port}"

        init {
            server.createContext("/") { ex ->
                lastMethod = ex.requestMethod
                lastPath = ex.requestURI.path
                lastQuery = ex.requestURI.query.orEmpty()
                lastHeaders = ex.requestHeaders.entries.associate {
                    it.key.lowercase() to it.value.firstOrNull().orEmpty()
                }
                lastBody = ex.requestBody.readBytes().toString(Charsets.UTF_8)
                val bytes = response.toByteArray(Charsets.UTF_8)
                ex.responseHeaders.add("Content-Type", "application/json")
                ex.sendResponseHeaders(status, bytes.size.toLong())
                ex.responseBody.use { it.write(bytes) }
            }
            server.start()
        }

        override fun close() {
            server.stop(0)
        }
    }

    private data class VisionCall(
        val endpoint: String,
        val apiKey: String,
        val model: String,
        val imageBase64: String,
        val mime: String,
        val prompt: String,
    )

    private class FakeVisionClient(private val reply: String = "一张猫图") : VisionClient {
        val calls = mutableListOf<VisionCall>()

        override suspend fun describe(
            endpoint: String,
            apiKey: String,
            model: String,
            imageBase64: String,
            mime: String,
            prompt: String,
        ): String {
            calls += VisionCall(endpoint, apiKey, model, imageBase64, mime, prompt)
            return reply
        }
    }

    private data class AsrCall(
        val endpoint: String,
        val apiKey: String,
        val model: String,
        val audio: ByteArray,
        val filename: String,
        val mime: String,
    )

    private class FakeAsrClient(private val reply: String = "语音内容") : AsrClient {
        val calls = mutableListOf<AsrCall>()

        override suspend fun transcribe(
            endpoint: String,
            apiKey: String,
            model: String,
            audio: ByteArray,
            filename: String,
            mime: String,
        ): String {
            calls += AsrCall(endpoint, apiKey, model, audio, filename, mime)
            return reply
        }
    }

    private fun visionConfig(
        enabled: Boolean = true,
        endpoint: String = "",
        key: String = "sk-vision",
        name: String = "vision-model",
    ) = EchoConfig(
        vision = VisionConfig(enabled = enabled, endpoint = endpoint, key = key, name = name),
    )

    private fun asrConfig(
        enabled: Boolean = true,
        endpoint: String = "",
        key: String = "sk-asr",
        name: String = "whisper-1",
    ) = EchoConfig(
        asr = AsrConfig(enabled = enabled, endpoint = endpoint, key = key, name = name),
    )

    // ---- OpenAI 兼容视觉 ----

    @Test
    fun `openai vision sends data url and parses choices message content`() = runBlocking {
        MockUpstream(response = """{"choices":[{"message":{"content":"一只橘猫趴在键盘上"}}]}""").use { mock ->
            val endpoint = "${mock.baseUrl}/v1/chat/completions"
            val client = VisionClientFactory.create(endpoint)

            val result = client.describe(
                endpoint = endpoint,
                apiKey = "sk-test",
                model = "gpt-4o-mini",
                imageBase64 = "aGVsbG8=",
                mime = "image/jpeg",
                prompt = "用一句话描述这张图片",
            )

            assertEquals("一只橘猫趴在键盘上", result)
            assertEquals("POST", mock.lastMethod)
            assertEquals("/v1/chat/completions", mock.lastPath)
            assertEquals("Bearer sk-test", mock.lastHeaders["authorization"])
            assertTrue(mock.lastBody.contains("\"image_url\""))
            assertTrue(mock.lastBody.contains("data:image/jpeg;base64,aGVsbG8="))
            assertTrue(mock.lastBody.contains("\"model\":\"gpt-4o-mini\""))
            assertTrue(mock.lastBody.contains("\"max_tokens\":300"))
            assertTrue(mock.lastBody.contains("\"type\":\"text\""))
        }
    }

    @Test
    fun `openai vision throws llm exception on http 401`() = runBlocking {
        MockUpstream(status = 401, response = """{"error":{"message":"invalid api key"}}""").use { mock ->
            val endpoint = "${mock.baseUrl}/v1/chat/completions"
            val client = VisionClientFactory.create(endpoint)

            val e = assertFailsWith<LlmException> {
                client.describe(endpoint, "bad-key", "gpt-4o-mini", "aGVsbG8=", "image/jpeg", "describe")
            }
            assertEquals(401, e.statusCode)
            assertTrue(e.message.orEmpty().contains("HTTP 401"))
        }
    }

    @Test
    fun `openai vision throws llm exception on empty content`() = runBlocking {
        MockUpstream(response = """{"choices":[{"message":{"content":""}}]}""").use { mock ->
            val endpoint = "${mock.baseUrl}/v1/chat/completions"
            val client = VisionClientFactory.create(endpoint)

            val e = assertFailsWith<LlmException> {
                client.describe(endpoint, "sk-test", "gpt-4o-mini", "aGVsbG8=", "image/jpeg", "describe")
            }
            assertTrue(e.message.orEmpty().contains("空响应"))
        }
    }

    // ---- Anthropic 视觉 ----

    @Test
    fun `anthropic vision sends image source and parses content text`() = runBlocking {
        MockUpstream(response = """{"content":[{"type":"text","text":"一张聊天截图"}]}""").use { mock ->
            val endpoint = "${mock.baseUrl}/anthropic/v1/messages"
            val client = VisionClientFactory.create(endpoint)

            val result = client.describe(
                endpoint = endpoint,
                apiKey = "ak-test",
                model = "claude-sonnet-4-20250514",
                imageBase64 = "aGVsbG8=",
                mime = "image/png",
                prompt = "描述图片",
            )

            assertEquals("一张聊天截图", result)
            assertEquals("POST", mock.lastMethod)
            assertEquals("/anthropic/v1/messages", mock.lastPath)
            assertEquals("ak-test", mock.lastHeaders["x-api-key"])
            assertEquals("2023-06-01", mock.lastHeaders["anthropic-version"])
            assertTrue(mock.lastBody.contains("\"type\":\"image\""))
            assertTrue(mock.lastBody.contains("\"media_type\":\"image/png\""))
            assertTrue(mock.lastBody.contains("\"data\":\"aGVsbG8=\""))
            assertTrue(mock.lastBody.contains("\"max_tokens\":300"))
        }
    }

    // ---- Gemini 视觉 ----

    @Test
    fun `gemini vision appends key and parses candidates text`() = runBlocking {
        MockUpstream(response = """{"candidates":[{"content":{"parts":[{"text":"一张山景照片"}]}}]}""").use { mock ->
            val endpoint = "${mock.baseUrl}/gemini/v1beta/models/{model}:generateContent"
            val client = VisionClientFactory.create(endpoint)

            val result = client.describe(
                endpoint = endpoint,
                apiKey = "test-key",
                model = "gemini-2.0-flash",
                imageBase64 = "aGVsbG8=",
                mime = "image/jpeg",
                prompt = "描述图片",
            )

            assertEquals("一张山景照片", result)
            assertEquals("POST", mock.lastMethod)
            assertEquals("/gemini/v1beta/models/gemini-2.0-flash:generateContent", mock.lastPath)
            assertEquals("key=test-key", mock.lastQuery)
            assertTrue(mock.lastBody.contains("\"inline_data\""))
            assertTrue(mock.lastBody.contains("\"mime_type\":\"image/jpeg\""))
            assertTrue(mock.lastBody.contains("\"data\":\"aGVsbG8=\""))
        }
    }

    @Test
    fun `gemini vision keeps existing key parameter`() = runBlocking {
        MockUpstream(response = """{"candidates":[{"content":{"parts":[{"text":"ok"}]}}]}""").use { mock ->
            val endpoint = "${mock.baseUrl}/gemini/v1beta/models/{model}:generateContent?key=preset-key"
            val client = VisionClientFactory.create(endpoint)

            val result = client.describe(
                endpoint = endpoint,
                apiKey = "other-key",
                model = "gemini-2.0-flash",
                imageBase64 = "aGVsbG8=",
                mime = "image/jpeg",
                prompt = "describe",
            )

            assertEquals("ok", result)
            assertEquals("key=preset-key", mock.lastQuery)
        }
    }

    // ---- ASR ----

    @Test
    fun `openai asr sends multipart and parses text`() = runBlocking {
        MockUpstream(response = """{"text":"明天下午三点开会"}""").use { mock ->
            val endpoint = "${mock.baseUrl}/v1/audio/transcriptions"
            val client = AsrClientFactory.create()

            val result = client.transcribe(
                endpoint = endpoint,
                apiKey = "sk-asr",
                model = "whisper-1",
                audio = "fake-audio-bytes".toByteArray(),
                filename = "audio.m4a",
                mime = "audio/mp4",
            )

            assertEquals("明天下午三点开会", result)
            assertEquals("POST", mock.lastMethod)
            assertEquals("/v1/audio/transcriptions", mock.lastPath)
            assertEquals("Bearer sk-asr", mock.lastHeaders["authorization"])
            assertTrue(mock.lastBody.contains("name=\"file\""))
            assertTrue(mock.lastBody.contains("filename=\"audio.m4a\""))
            assertTrue(mock.lastBody.contains("name=\"model\""))
            assertTrue(mock.lastBody.contains("whisper-1"))
            assertTrue(mock.lastBody.contains("name=\"response_format\""))
            assertTrue(mock.lastBody.contains("fake-audio-bytes"))
        }
    }

    @Test
    fun `openai asr throws llm exception on http 500`() = runBlocking {
        MockUpstream(status = 500, response = "internal error").use { mock ->
            val endpoint = "${mock.baseUrl}/v1/audio/transcriptions"
            val client = AsrClientFactory.create()

            val e = assertFailsWith<LlmException> {
                client.transcribe(
                    endpoint,
                    "sk-asr",
                    "whisper-1",
                    "fake-audio-bytes".toByteArray(),
                    "audio.m4a",
                    "audio/mp4",
                )
            }
            assertEquals(500, e.statusCode)
            assertTrue(e.message.orEmpty().contains("HTTP 500"))
        }
    }

    @Test
    fun `openai asr throws llm exception on empty text`() = runBlocking {
        MockUpstream(response = """{"text":""}""").use { mock ->
            val endpoint = "${mock.baseUrl}/v1/audio/transcriptions"
            val client = AsrClientFactory.create()

            val e = assertFailsWith<LlmException> {
                client.transcribe(endpoint, "sk-asr", "whisper-1", "fake-audio-bytes".toByteArray(), "audio.m4a", "audio/mp4")
            }
            assertTrue(e.message.orEmpty().contains("空响应"))
        }
    }

    // ---- VisionService ----

    @Test
    fun `vision service throws when disabled or incomplete`() = runBlocking {
        val fake = FakeVisionClient()
        var factoryCalls = 0
        val service = VisionService { factoryCalls++; fake }

        val disabled = assertFailsWith<LlmException> {
            service.describe(
                visionConfig(enabled = false, endpoint = "http://127.0.0.1/v1/chat/completions"),
                "aGVsbG8=",
            )
        }
        assertEquals("视觉识别未配置", disabled.message)

        val noEndpoint = assertFailsWith<LlmException> {
            service.describe(visionConfig(enabled = true, endpoint = ""), "aGVsbG8=")
        }
        assertEquals("视觉识别未配置", noEndpoint.message)

        val noKey = assertFailsWith<LlmException> {
            service.describe(
                visionConfig(enabled = true, endpoint = "http://127.0.0.1/v1/chat/completions", key = ""),
                "aGVsbG8=",
            )
        }
        assertEquals("视觉识别未配置", noKey.message)

        assertEquals(0, factoryCalls)
        assertTrue(fake.calls.isEmpty())
    }

    @Test
    fun `vision service delegates to injected client when configured`() = runBlocking {
        val fake = FakeVisionClient(reply = "一只狗在草地上奔跑")
        val service = VisionService { fake }
        val config = visionConfig(
            enabled = true,
            endpoint = "http://127.0.0.1:9999/v1/chat/completions",
            key = "sk-vision",
            name = "gpt-4o-mini",
        )

        val result = service.describe(config, "aGVsbG8=", mime = "image/png", prompt = "描述这张图")

        assertEquals("一只狗在草地上奔跑", result)
        val call = fake.calls.single()
        assertEquals("http://127.0.0.1:9999/v1/chat/completions", call.endpoint)
        assertEquals("sk-vision", call.apiKey)
        assertEquals("gpt-4o-mini", call.model)
        assertEquals("aGVsbG8=", call.imageBase64)
        assertEquals("image/png", call.mime)
        assertEquals("描述这张图", call.prompt)
    }

    @Test
    fun `vision service uses default mime and prompt`() = runBlocking {
        val fake = FakeVisionClient()
        val service = VisionService { fake }

        service.describe(visionConfig(endpoint = "http://127.0.0.1:9999/v1/chat/completions"), "aGVsbG8=")

        val call = fake.calls.single()
        assertEquals("image/jpeg", call.mime)
        assertTrue(call.prompt.contains("描述"))
    }

    // ---- AsrService ----

    @Test
    fun `asr service throws when disabled or incomplete`() = runBlocking {
        val fake = FakeAsrClient()
        val service = AsrService(fake)

        val disabled = assertFailsWith<LlmException> {
            service.transcribe(
                asrConfig(enabled = false, endpoint = "http://127.0.0.1/v1/audio/transcriptions"),
                byteArrayOf(1, 2, 3),
            )
        }
        assertEquals("语音识别未配置", disabled.message)

        val noEndpoint = assertFailsWith<LlmException> {
            service.transcribe(asrConfig(enabled = true, endpoint = ""), byteArrayOf(1, 2, 3))
        }
        assertEquals("语音识别未配置", noEndpoint.message)

        val noKey = assertFailsWith<LlmException> {
            service.transcribe(
                asrConfig(enabled = true, endpoint = "http://127.0.0.1/v1/audio/transcriptions", key = ""),
                byteArrayOf(1, 2, 3),
            )
        }
        assertEquals("语音识别未配置", noKey.message)

        assertTrue(fake.calls.isEmpty())
    }

    @Test
    fun `asr service delegates to injected client when configured`() = runBlocking {
        val fake = FakeAsrClient(reply = "明天见")
        val service = AsrService(fake)
        val config = asrConfig(
            enabled = true,
            endpoint = "http://127.0.0.1:9999/v1/audio/transcriptions",
            key = "sk-asr",
            name = "whisper-1",
        )
        val audio = byteArrayOf(1, 2, 3, 4)

        val result = service.transcribe(config, audio)

        assertEquals("明天见", result)
        val call = fake.calls.single()
        assertEquals("http://127.0.0.1:9999/v1/audio/transcriptions", call.endpoint)
        assertEquals("sk-asr", call.apiKey)
        assertEquals("whisper-1", call.model)
        assertTrue(audio.contentEquals(call.audio))
        assertEquals("audio.m4a", call.filename)
        assertEquals("audio/mp4", call.mime)
    }
}
