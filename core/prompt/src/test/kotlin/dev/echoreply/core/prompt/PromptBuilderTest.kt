package dev.echoreply.core.prompt

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PromptBuilderTest {

    @Test
    fun `system contains style label and instruction for every preset`() {
        for (style in StylePresets.all) {
            val pair = PromptBuilder.build(ReplyInput(incoming = "你好", style = style.id))

            assertTrue(
                pair.system.contains("【语气】${style.label}：${style.instruction}"),
                "system 缺少风格 ${style.id} 的标签与说明",
            )
        }
    }

    @Test
    fun `unknown style falls back to concise preset`() {
        val pair = PromptBuilder.build(ReplyInput(incoming = "你好", style = "not-a-style"))
        val concise = StylePresets.byId("concise")

        assertTrue(pair.system.contains("【语气】${concise.label}：${concise.instruction}"))
    }

    @Test
    fun `system shows persona or fallback when unset`() {
        val unset = PromptBuilder.build(ReplyInput(incoming = "你好"))
        assertTrue(unset.system.contains("【人设】未设置"))

        val blank = PromptBuilder.build(ReplyInput(incoming = "你好", persona = "   "))
        assertTrue(blank.system.contains("【人设】未设置"))

        val custom = PromptBuilder.build(ReplyInput(incoming = "你好", persona = "慢热但真诚的朋友"))
        assertTrue(custom.system.contains("【人设】慢热但真诚的朋友"))
        assertFalse(custom.system.contains("【人设】未设置"))
    }

    @Test
    fun `system maps scene to chinese label`() {
        val privateScene = PromptBuilder.build(ReplyInput(incoming = "hi", scene = "private")).system
        assertTrue(privateScene.contains("【场景】私聊"))

        val groupScene = PromptBuilder.build(ReplyInput(incoming = "hi", scene = "group")).system
        assertTrue(groupScene.contains("【场景】群聊"))

        val officialScene = PromptBuilder.build(ReplyInput(incoming = "hi", scene = "official")).system
        assertTrue(officialScene.contains("【场景】公众号/服务通知"))

        val unknownScene = PromptBuilder.build(ReplyInput(incoming = "hi", scene = "unknown")).system
        assertTrue(unknownScene.contains("【场景】私聊"))
    }

    @Test
    fun `system lists all available strategies`() {
        val system = PromptBuilder.build(ReplyInput(incoming = "你好")).system

        for (strategy in Strategy.entries) {
            assertTrue(system.contains("- ${strategy.id}（${strategy.label}）"))
        }
    }

    @Test
    fun `user contains incoming memory style samples and history`() {
        val input = ReplyInput(
            incoming = "今晚一起吃饭吗？",
            memory = listOf("对方喜欢猫", "最近在加班"),
            styleSamples = listOf("哈哈哈好呀", "晚点再说"),
            history = listOf("me" to "在吗", "other" to "在的"),
        )

        val user = PromptBuilder.build(input).user

        assertTrue(user.contains("【对方刚刚说】"))
        assertTrue(user.contains("今晚一起吃饭吗？"))
        assertTrue(user.contains("【最近对话】"))
        assertTrue(user.contains("me: 在吗"))
        assertTrue(user.contains("other: 在的"))
        assertTrue(user.contains("【关于对方的记忆】"))
        assertTrue(user.contains("- 对方喜欢猫"))
        assertTrue(user.contains("- 最近在加班"))
        assertTrue(user.contains("【用户平时说话的样子（示例）】"))
        assertTrue(user.contains("- 哈哈哈好呀"))
        assertTrue(user.contains("- 晚点再说"))
    }

    @Test
    fun `user omits optional sections when lists are empty`() {
        val user = PromptBuilder.build(ReplyInput(incoming = "在吗")).user

        assertTrue(user.contains("在吗"))
        assertFalse(user.contains("【最近对话】"))
        assertFalse(user.contains("【关于对方的记忆】"))
        assertFalse(user.contains("【用户平时说话的样子（示例）】"))
    }

    @Test
    fun `strategies are deduplicated and truncated by candidate count`() {
        val input = ReplyInput(
            incoming = "周末有空吗",
            strategies = listOf(Strategy.SAFE, Strategy.SAFE, Strategy.FOLLOW, Strategy.PUSH),
            candidateCount = 2,
        )

        val pair = PromptBuilder.build(input)

        assertTrue(pair.system.contains("共 2 条，策略不重复，每条不超过 60 字。"))
        assertEquals("请给出 2 条回复，策略依次为：safe、follow。", pair.user.lines().last())
    }

    @Test
    fun `candidate count is clamped between one and four`() {
        val four = ReplyInput(
            incoming = "hi",
            strategies = listOf(Strategy.SAFE, Strategy.FOLLOW, Strategy.PUSH, Strategy.STOP),
            candidateCount = 10,
        )

        val fourPair = PromptBuilder.build(four)
        assertTrue(fourPair.system.contains("共 4 条，策略不重复"))
        assertEquals(
            "请给出 4 条回复，策略依次为：safe、follow、push、stop。",
            fourPair.user.lines().last(),
        )

        val onePair = PromptBuilder.build(four.copy(candidateCount = 0))
        assertTrue(onePair.system.contains("共 1 条，策略不重复"))
        assertEquals("请给出 1 条回复，策略依次为：safe。", onePair.user.lines().last())
    }

    @Test
    fun `duplicate strategies are filled from defaults up to candidate count`() {
        val input = ReplyInput(
            incoming = "hi",
            strategies = listOf(Strategy.FOLLOW, Strategy.SAFE, Strategy.FOLLOW),
            candidateCount = 3,
        )

        val pair = PromptBuilder.build(input)

        assertTrue(pair.system.contains("共 3 条，策略不重复"))
        assertEquals("请给出 3 条回复，策略依次为：follow、safe、push。", pair.user.lines().last())
    }

    @Test
    fun `build with default arguments returns non empty prompts`() {
        val pair = PromptBuilder.build(ReplyInput(incoming = "你好呀"))

        assertTrue(pair.system.isNotBlank())
        assertTrue(pair.user.isNotBlank())
        assertTrue(pair.system.contains("【语气】简洁："))
        assertTrue(pair.system.contains("【人设】未设置"))
        assertTrue(pair.system.contains("【场景】私聊"))
        assertTrue(pair.user.contains("你好呀"))
        assertEquals("请给出 3 条回复，策略依次为：safe、follow、push。", pair.user.lines().last())
    }

    @Test
    fun `history keeps last ten entries and memory keeps twenty`() {
        val history = (1..12).map { "u$it" to "消息$it" }
        val memory = (1..25).map { "记忆$it" }
        val styleSamples = (1..12).map { "示例$it" }

        val user = PromptBuilder.build(
            ReplyInput(
                incoming = "hi",
                history = history,
                memory = memory,
                styleSamples = styleSamples,
            ),
        ).user

        assertFalse(user.contains("u1: 消息1"))
        assertFalse(user.contains("u2: 消息2"))
        assertTrue(user.contains("u3: 消息3"))
        assertTrue(user.contains("u12: 消息12"))

        assertTrue(user.contains("- 记忆1"))
        assertTrue(user.contains("- 记忆20"))
        assertFalse(user.contains("- 记忆21"))

        assertTrue(user.contains("- 示例1"))
        assertTrue(user.contains("- 示例10"))
        assertFalse(user.contains("- 示例11"))
    }
}
