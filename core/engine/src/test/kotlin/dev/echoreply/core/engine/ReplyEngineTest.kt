package dev.echoreply.core.engine

import dev.echoreply.core.config.EchoConfig
import dev.echoreply.core.config.ModelConfig
import dev.echoreply.core.config.ReplyConfig
import dev.echoreply.core.llm.LlmClient
import dev.echoreply.core.llm.LlmException
import dev.echoreply.core.llm.LlmRequest
import dev.echoreply.core.llm.LlmResponse
import dev.echoreply.core.prompt.Strategy
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ReplyEngineTest {

    private class FakeClient(
        private val reply: String = """{"candidates":[{"strategy":"safe","text":"好的"},{"strategy":"follow","text":"辛苦啦"},{"strategy":"push","text":"明天聊？"}]}""",
        private val failWith: Throwable? = null,
    ) : LlmClient {
        val requests = mutableListOf<LlmRequest>()
        var streamCalls = 0
        var chatCalls = 0

        override suspend fun chat(req: LlmRequest): LlmResponse {
            chatCalls++
            requests += req
            failWith?.let { throw it }
            return LlmResponse(reply)
        }

        override suspend fun chatStream(req: LlmRequest, onDelta: (String) -> Unit): LlmResponse {
            streamCalls++
            requests += req
            failWith?.let { throw it }
            onDelta(reply)
            return LlmResponse(reply)
        }
    }

    private fun config(stream: Boolean = false, candidates: Int = 3) = EchoConfig(
        model = ModelConfig(
            endpoint = "https://example.invalid/v1/chat/completions",
            key = "sk-test",
            name = "test-model",
            temperature = 0.4,
            maxTokens = 321,
            stream = stream,
        ),
        reply = ReplyConfig(
            style = "concise",
            persona = "测试人设",
            strategies = listOf("safe", "follow", "push"),
            candidates = candidates,
        ),
    )

    @Test
    fun `non stream generate parses candidates and passes request fields`() = runBlocking {
        val fake = FakeClient()
        val engine = ReplyEngine { fake }
        val result = engine.generate(config(), "在吗", memory = listOf("喜欢猫"), styleSamples = listOf("哈哈哈"))

        assertEquals(3, result.candidates.size)
        assertEquals(Strategy.SAFE, result.candidates[0].strategy)
        assertEquals("好的", result.candidates[0].text)
        assertEquals(1, fake.chatCalls)
        assertEquals(0, fake.streamCalls)

        val req = fake.requests.single()
        assertEquals("test-model", req.model)
        assertEquals(0.4, req.temperature)
        assertEquals(321, req.maxTokens)
        assertEquals(2, req.messages.size)
        assertEquals("system", req.messages[0].role)
        assertTrue(req.messages[0].content.contains("测试人设"))
        assertTrue(req.messages[1].content.contains("在吗"))
        assertTrue(req.messages[1].content.contains("- 喜欢猫"))
        assertTrue(req.messages[1].content.contains("- 哈哈哈"))
    }

    @Test
    fun `stream is used only when config stream and onDelta are both set`() = runBlocking {
        val fake = FakeClient()
        val engine = ReplyEngine { fake }
        val deltas = mutableListOf<String>()

        engine.generate(config(stream = true), "hi", onDelta = { deltas += it })
        assertEquals(1, fake.streamCalls)
        assertEquals(0, fake.chatCalls)
        assertEquals(1, deltas.size)

        engine.generate(config(stream = true), "hi", onDelta = null)
        assertEquals(1, fake.streamCalls)
        assertEquals(1, fake.chatCalls)

        engine.generate(config(stream = false), "hi", onDelta = { deltas += it })
        assertEquals(1, fake.streamCalls)
        assertEquals(2, fake.chatCalls)
    }

    @Test
    fun `candidate count limits parsed results`() = runBlocking {
        val fake = FakeClient()
        val engine = ReplyEngine { fake }
        val result = engine.generate(config(candidates = 2), "hi")

        assertEquals(2, result.candidates.size)
        assertTrue(fake.requests.single().messages[0].content.contains("共 2 条"))
    }

    @Test
    fun `llm errors propagate`() = runBlocking {
        val fake = FakeClient(failWith = LlmException("HTTP 401: bad key", 401))
        val engine = ReplyEngine { fake }

        val e = assertFailsWith<LlmException> { engine.generate(config(), "hi") }
        assertEquals(401, e.statusCode)
    }
}
