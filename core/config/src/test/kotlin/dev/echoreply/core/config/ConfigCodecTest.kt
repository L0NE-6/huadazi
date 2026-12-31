package dev.echoreply.core.config

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ConfigCodecTest {

    @Test
    fun `default config survives encode decode roundtrip`() {
        val original = EchoConfig()

        val encoded = ConfigCodec.encode(original)
        val decoded = ConfigCodec.decode(encoded)

        assertEquals(original, decoded)
        assertTrue(encoded.contains("\"schema\": 1"))
        assertTrue(encoded.contains("\"candidates\": 3"))
    }

    @Test
    fun `missing fields fall back to defaults`() {
        assertEquals(EchoConfig(), ConfigCodec.decode("{}"))

        val decoded = ConfigCodec.decode("""{"model":{"key":"sk-abc"},"reply":{"candidates":2}}""")

        assertEquals("sk-abc", decoded.model.key)
        assertEquals(ModelConfig().name, decoded.model.name)
        assertEquals(ModelConfig().endpoint, decoded.model.endpoint)
        assertEquals(2, decoded.reply.candidates)
        assertEquals("concise", decoded.reply.style)
        assertEquals(listOf("safe", "follow", "push"), decoded.reply.strategies)
        assertEquals(ScopeConfig(), decoded.reply.scope)
        assertEquals(HooksConfig(), decoded.hooks)
        assertFalse(decoded.hooks.autoAnswerCall)
        assertFalse(decoded.hooks.autoHangupCall)
        assertEquals(PrivacyConfig(), decoded.privacy)
        assertEquals(VisionConfig(), decoded.vision)
        assertEquals(AsrConfig(), decoded.asr)
        assertEquals(2, ConfigCodec.decode("""{"schema":2}""").schema)
    }

    @Test
    fun `unknown fields are ignored`() {
        val json = """
            {
              "unknownTop": 123,
              "model": {"key": "sk-keep", "futureField": "ignored"},
              "reply": {"candidates": 4, "unknownReplyField": true},
              "hooks": {"moments": {"keywordFilter": ["广告"], "extra": "x"}}
            }
        """.trimIndent()

        val decoded = ConfigCodec.decode(json)

        assertEquals("sk-keep", decoded.model.key)
        assertEquals(4, decoded.reply.candidates)
        assertEquals(listOf("广告"), decoded.hooks.moments.keywordFilter)
    }

    @Test
    fun `invalid or blank input returns default config`() {
        assertEquals(EchoConfig(), ConfigCodec.decode(null))
        assertEquals(EchoConfig(), ConfigCodec.decode(""))
        assertEquals(EchoConfig(), ConfigCodec.decode("   "))
        assertEquals(EchoConfig(), ConfigCodec.decode("{not valid json"))
        assertEquals(EchoConfig(), ConfigCodec.decode("[]"))
        assertEquals(EchoConfig(), ConfigCodec.decode("""{"model":"wrong-type"}"""))
    }

    @Test
    fun `modified fields survive roundtrip`() {
        val original = EchoConfig(
            updatedAt = 1_700_000_000_000L,
            model = ModelConfig(
                presetId = "custom",
                kind = "openai-compatible",
                endpoint = "https://llm.example.invalid/v1/chat/completions",
                key = "sk-local-test-key",
                name = "echo-test-model",
                temperature = 0.3,
                maxTokens = 1024,
                stream = false,
            ),
            vision = VisionConfig(
                enabled = true,
                endpoint = "https://vision.example.invalid",
                key = "vk",
                name = "vision-model",
            ),
            asr = AsrConfig(
                enabled = true,
                endpoint = "https://asr.example.invalid",
                key = "ak",
                name = "asr-model",
            ),
            reply = ReplyConfig(
                style = "warm",
                persona = "慢热的朋友",
                strategies = listOf("safe", "stop"),
                candidates = 2,
                autoSend = true,
                scope = ScopeConfig(privateChat = false, groupChat = true, official = true),
            ),
            hooks = HooksConfig(
                antiRecall = false,
                recallArchive = false,
                moments = MomentsConfig(
                    autoRefresh = true,
                    keywordFilter = listOf("广告", "投票"),
                    hideAds = true,
                    hideVisitor = true,
                    autoComment = true,
                    monitorContacts = listOf("张三", "李四"),
                    autoEnter = true,
                    disableVideoAutoplay = true,
                ),
                autoGreet = true,
                autoComment = true,
                greetText = "你好，很高兴认识你",
                groupQa = true,
                autoAnswerCall = true,
                autoHangupCall = true,
            ),
            privacy = PrivacyConfig(localOnly = false, logUpload = true),
        )

        val decoded = ConfigCodec.decode(ConfigCodec.encode(original))

        assertEquals(original, decoded)
        assertEquals("sk-local-test-key", decoded.model.key)
        assertEquals(2, decoded.reply.candidates)
        assertEquals(listOf("广告", "投票"), decoded.hooks.moments.keywordFilter)
        assertEquals(0.3, decoded.model.temperature)
        assertFalse(decoded.model.stream)
        assertTrue(decoded.reply.autoSend)
        assertFalse(decoded.privacy.localOnly)
        assertTrue(decoded.hooks.moments.hideVisitor)
        assertTrue(decoded.hooks.moments.autoComment)
        assertEquals(listOf("张三", "李四"), decoded.hooks.moments.monitorContacts)
        assertTrue(decoded.hooks.moments.autoEnter)
        assertTrue(decoded.hooks.moments.disableVideoAutoplay)
        assertEquals("你好，很高兴认识你", decoded.hooks.greetText)
        assertTrue(decoded.hooks.groupQa)
        assertTrue(decoded.hooks.autoAnswerCall)
        assertTrue(decoded.hooks.autoHangupCall)
    }

    @Test
    fun `config keys expose host packages and authority`() {
        assertTrue(ConfigKeys.HOST_PACKAGES.contains("com.tencent.mm"))
        assertEquals("dev.echoreply.config", ConfigKeys.AUTHORITY)
        assertEquals("echoreply", ConfigKeys.APP_ID)
        assertEquals("echoreply_prefs", ConfigKeys.PREFS)
        assertEquals("config_json", ConfigKeys.PREFS_CONFIG)
        assertEquals("active", ConfigKeys.CONFIG_QUERY)
        assertEquals("state", ConfigKeys.STATE_CALL)
        assertEquals("dev.echoreply.action.CONFIG_CHANGED", ConfigKeys.ACTION_CONFIG_CHANGED)
        assertEquals("echoreply-config.json", ConfigKeys.CACHE_FILE)
        assertTrue(ConfigKeys.HOST_PACKAGES.size >= 8)
    }
}
