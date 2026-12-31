package dev.echoreply.core.prompt

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ResponseParserTest {

    @Test
    fun `pure json without code fence is parsed into strategy and text`() {
        val raw =
            """{"candidates":[{"strategy":"safe","text":"好的，我晚点回你"},{"strategy":"follow","text":"听起来今天挺累的"}]}"""

        val result = ResponseParser.parse(raw, emptyList(), 3)

        assertEquals(
            listOf(
                ReplyCandidate(Strategy.SAFE, "好的，我晚点回你"),
                ReplyCandidate(Strategy.FOLLOW, "听起来今天挺累的"),
            ),
            result,
        )
    }

    @Test
    fun `json wrapped in markdown code fence is still parsed`() {
        val raw = """
            ```json
            {"candidates":[{"strategy":"push","text":"周末要不要一起吃饭？"}]}
            ```
        """.trimIndent()

        val result = ResponseParser.parse(raw, emptyList(), 3)

        assertEquals(listOf(ReplyCandidate(Strategy.PUSH, "周末要不要一起吃饭？")), result)
    }

    @Test
    fun `json strategy accepts chinese labels`() {
        val raw =
            """{"candidates":[{"strategy":"稳妥","text":"先这样吧"},{"strategy":"接住","text":"辛苦啦"},{"strategy":"推进","text":"明天再聊？"},{"strategy":"收手","text":"那你先忙"}]}"""

        val result = ResponseParser.parse(raw, emptyList(), 4)

        assertEquals(
            listOf(
                ReplyCandidate(Strategy.SAFE, "先这样吧"),
                ReplyCandidate(Strategy.FOLLOW, "辛苦啦"),
                ReplyCandidate(Strategy.PUSH, "明天再聊？"),
                ReplyCandidate(Strategy.STOP, "那你先忙"),
            ),
            result,
        )
    }

    @Test
    fun `strategy from recognizes ids labels and falls back to safe`() {
        assertEquals(Strategy.SAFE, Strategy.from("safe"))
        assertEquals(Strategy.SAFE, Strategy.from("稳妥"))
        assertEquals(Strategy.FOLLOW, Strategy.from("follow"))
        assertEquals(Strategy.FOLLOW, Strategy.from("接住"))
        assertEquals(Strategy.PUSH, Strategy.from("push"))
        assertEquals(Strategy.PUSH, Strategy.from("推进"))
        assertEquals(Strategy.STOP, Strategy.from("stop"))
        assertEquals(Strategy.STOP, Strategy.from("收手"))
        assertEquals(Strategy.SAFE, Strategy.from("unknown"))
        assertEquals(Strategy.SAFE, Strategy.from(""))
    }

    @Test
    fun `invalid json falls back to line based parsing`() {
        val raw = """
            {"candidates": [broken
            1. [稳妥] 先这样吧
            2. 推进 周末有空吗
            - [safe] 收到
        """.trimIndent()

        val result = ResponseParser.parse(
            raw,
            listOf(Strategy.SAFE, Strategy.FOLLOW, Strategy.PUSH),
            5,
        )

        assertEquals(3, result.size)
        assertEquals(ReplyCandidate(Strategy.SAFE, "先这样吧"), result[0])
        // "2. 推进 ..." 无方括号也能识别策略标签，文本不再带 "推进 " 前缀。
        assertEquals(ReplyCandidate(Strategy.PUSH, "周末有空吗"), result[1])
        // "- [safe] 收到" 的 bullet 前缀会被剥离，标签正常识别。
        assertEquals(ReplyCandidate(Strategy.SAFE, "收到"), result[2])
    }

    @Test
    fun `pretty printed empty candidates json returns empty list`() {
        val raw = """
            {
              "candidates": []
            }
        """.trimIndent()

        assertTrue(ResponseParser.parse(raw, emptyList(), 3).isEmpty())
    }

    @Test
    fun `plain strategy label with colon or space is recognized`() {
        val raw = """
            safe: 先这样
            接住：辛苦啦
            推进 明天再聊？
            收手 那你先忙
        """.trimIndent()

        val result = ResponseParser.parse(raw, emptyList(), 5)

        assertEquals(
            listOf(
                ReplyCandidate(Strategy.SAFE, "先这样"),
                ReplyCandidate(Strategy.FOLLOW, "辛苦啦"),
                ReplyCandidate(Strategy.PUSH, "明天再聊？"),
                ReplyCandidate(Strategy.STOP, "那你先忙"),
            ),
            result,
        )
    }

    @Test
    fun `line fallback recognizes bracket tags and numbered prefixes`() {
        val raw = """
            1. [稳妥] 先这样吧
            2、[接住] 辛苦啦
            3) [推进] 明天再聊？
            4）[收手] 那你先忙
            * 5. [follow] 好呀
            [safe] 直接带标签
        """.trimIndent()

        val result = ResponseParser.parse(raw, emptyList(), 10)

        assertEquals(
            listOf(
                ReplyCandidate(Strategy.SAFE, "先这样吧"),
                ReplyCandidate(Strategy.FOLLOW, "辛苦啦"),
                ReplyCandidate(Strategy.PUSH, "明天再聊？"),
                ReplyCandidate(Strategy.STOP, "那你先忙"),
                ReplyCandidate(Strategy.FOLLOW, "好呀"),
                ReplyCandidate(Strategy.SAFE, "直接带标签"),
            ),
            result,
        )
    }

    @Test
    fun `empty input returns empty list`() {
        assertTrue(ResponseParser.parse("", emptyList(), 3).isEmpty())
        assertTrue(ResponseParser.parse("   \n\t  ", emptyList(), 3).isEmpty())
        assertTrue(ResponseParser.parse("""{"candidates":[]}""", emptyList(), 3).isEmpty())
    }

    @Test
    fun `json results are truncated to max`() {
        val raw =
            """{"candidates":[{"strategy":"safe","text":"第一条"},{"strategy":"follow","text":"第二条"},{"strategy":"push","text":"第三条"}]}"""

        val result = ResponseParser.parse(raw, emptyList(), 2)

        assertEquals(listOf("第一条", "第二条"), result.map { it.text })
        assertEquals(1, ResponseParser.parse(raw, emptyList(), 0).size)
        assertEquals(3, ResponseParser.parse(raw, emptyList(), 3).size)
    }

    @Test
    fun `line fallback is truncated to max and capped at eight`() {
        val lines = (1..10).joinToString("\n") { "$it. [safe] 第${it}条" }

        val capped = ResponseParser.parse(lines, emptyList(), 20)

        assertEquals(8, capped.size)
        assertEquals("第1条", capped.first().text)
        assertEquals("第8条", capped.last().text)

        val two = ResponseParser.parse("1. 甲\n2. 乙\n3. 丙", emptyList(), 2)

        assertEquals(listOf("甲", "乙"), two.map { it.text })
    }

    @Test
    fun `unknown strategy falls back to safe`() {
        val raw =
            """{"candidates":[{"strategy":"mystery","text":"先这样"},{"text":"缺省策略"},{"strategy":"safe","text":"   "}]}"""

        val result = ResponseParser.parse(raw, emptyList(), 3)

        assertEquals(
            listOf(
                ReplyCandidate(Strategy.SAFE, "先这样"),
                ReplyCandidate(Strategy.SAFE, "缺省策略"),
            ),
            result,
        )
    }

    @Test
    fun `untagged lines rotate through fallback strategies`() {
        val raw = "第一句\n第二句\n第三句\n第四句"

        val result = ResponseParser.parse(raw, emptyList(), 10)

        assertEquals(
            listOf(Strategy.SAFE, Strategy.FOLLOW, Strategy.PUSH, Strategy.SAFE),
            result.map { it.strategy },
        )
        assertEquals(listOf("第一句", "第二句", "第三句", "第四句"), result.map { it.text })

        val single = ResponseParser.parse("只有一句\n还有一句", listOf(Strategy.STOP), 5)

        assertEquals(listOf(Strategy.STOP, Strategy.STOP), single.map { it.strategy })
    }
}
