package dev.echoreply.hook.common

import dev.echoreply.hook.common.ChatText.Row
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ChatTextTest {

    @Test
    fun `Row voicePath defaults to null and keeps assigned value`() {
        val plain = Row("你好")
        assertNull(plain.voicePath)
        val voice = Row("[语音]", voicePath = "x")
        assertEquals("x", voice.voicePath)
        assertEquals("[语音]", voice.text)
    }

    @Test
    fun `pickLastIncoming returns the last incoming text`() {
        val rows = listOf(
            Row("第一条"),
            Row("第二条"),
            Row("第三条"),
        )
        assertEquals("第三条", ChatText.pickLastIncoming(rows))
    }

    @Test
    fun `pickLastIncoming skips rows sent by me`() {
        val rows = listOf(
            Row("你好"),
            Row("我发的最后一条", fromMe = true),
        )
        assertEquals("你好", ChatText.pickLastIncoming(rows))
    }

    @Test
    fun `pickLastIncoming skips system rows`() {
        val rows = listOf(
            Row("在吗"),
            Row("系统提示文本", system = true),
        )
        assertEquals("在吗", ChatText.pickLastIncoming(rows))
    }

    @Test
    fun `pickLastIncoming skips trailing time rows`() {
        val rows = listOf(
            Row("明天见"),
            Row("12:30"),
            Row("昨天 23:59"),
        )
        assertEquals("明天见", ChatText.pickLastIncoming(rows))
    }

    @Test
    fun `pickLastIncoming skips media placeholder rows`() {
        val rows = listOf(
            Row("看看这个"),
            Row("[图片]"),
            Row("[表情][表情]"),
        )
        assertEquals("看看这个", ChatText.pickLastIncoming(rows))
    }

    @Test
    fun `pickLastIncoming returns null for empty rows`() {
        assertNull(ChatText.pickLastIncoming(emptyList()))
    }

    @Test
    fun `pickLastIncoming returns null when everything is noise`() {
        val rows = listOf(
            Row("12:30"),
            Row("[图片]"),
            Row("以下为新消息"),
            Row("我发的", fromMe = true),
            Row("系统行", system = true),
            Row("   "),
        )
        assertNull(ChatText.pickLastIncoming(rows))
    }

    @Test
    fun `pickLastIncoming cleans whitespace of the picked text`() {
        val rows = listOf(Row("  你好 \n\n   世界\t！  "))
        assertEquals("你好 世界 ！", ChatText.pickLastIncoming(rows))
    }

    @Test
    fun `pickLastIncoming keeps normal message that mentions recall`() {
        val rows = listOf(
            Row("在吗"),
            Row("我撤回了一条消息吗哈哈"),
        )
        assertEquals("我撤回了一条消息吗哈哈", ChatText.pickLastIncoming(rows))
    }

    @Test
    fun `cleanText collapses whitespace and newlines`() {
        assertEquals("你好 世界 ！", ChatText.cleanText("  你好 \n\n  世界\t！ "))
        assertEquals("a b c", ChatText.cleanText("a\u3000\u3000b\r\nc"))
    }

    @Test
    fun `cleanText returns empty for empty or blank text`() {
        assertEquals("", ChatText.cleanText(""))
        assertEquals("", ChatText.cleanText("   \n\t  "))
        assertEquals("", ChatText.cleanText("\u3000\u3000"))
    }

    @Test
    fun `isNoise treats blank and punctuation as noise but keeps bare numbers`() {
        assertTrue(ChatText.isNoise(""))
        assertTrue(ChatText.isNoise("   \n\t "))
        assertTrue(ChatText.isNoise("..."))
        assertTrue(ChatText.isNoise("。。。"))
        assertTrue(ChatText.isNoise("！？"))
        // 纯数字是常见聊天回复（「1」「666」），不再当噪声。
        assertFalse(ChatText.isNoise("1"))
        assertFalse(ChatText.isNoise("12345"))
        assertFalse(ChatText.isNoise("  42  "))
    }

    @Test
    fun `isNoise recognizes pure time and date rows`() {
        val samples = listOf(
            "12:30",
            "上午 10:05",
            "下午3:20",
            "昨天 12:30",
            "昨天 23:59",
            "星期三 12:30",
            "周三 09:00",
            "2026-01-01 12:00",
            "2026/1/1",
            "1月1日",
            "刚刚",
            "昨天",
            "今天",
            "前天",
        )
        samples.forEach { sample ->
            assertTrue(ChatText.isNoise(sample), "expected noise: $sample")
        }
    }

    @Test
    fun `isNoise recognizes system notices`() {
        val samples = listOf(
            "以下为新消息",
            "以上是历史消息",
            "你撤回了一条消息",
            "对方撤回了一条消息",
            "张三 撤回了一条消息",
            "张三拍了拍你",
            "张三邀请李四加入了群聊",
            "张三修改群名为新群",
            "群公告",
            "现在可以开始聊天了",
            "你已添加了张三，现在可以开始聊天了。",
            "张三开启了朋友验证",
            "消息已发出，但被对方拒收了。",
            "对方还不是你的朋友",
            "你领取了你的红包",
            "微信转账",
            "已收款",
            "已退还",
        )
        samples.forEach { sample ->
            assertTrue(ChatText.isNoise(sample), "expected noise: $sample")
        }
    }

    @Test
    fun `isNoise recognizes media placeholders`() {
        val samples = listOf(
            "[图片]",
            "[语音]",
            "[表情]",
            "[动画表情]",
            "[视频]",
            "[位置]",
            "[名片]",
            "[文件]",
            "[链接]",
            "[小程序]",
            "[转账]",
            "[红包]",
        )
        samples.forEach { sample ->
            assertTrue(ChatText.isNoise(sample), "expected noise: $sample")
        }
        assertTrue(ChatText.isNoise("[图片][表情]"))
    }

    @Test
    fun `isNoise keeps normal chat messages`() {
        val samples = listOf(
            "在吗",
            "好的，明天见",
            "12点吃饭吗",
            "我撤回了一条消息吗哈哈",
            "1月1日有空吗",
            "上午10点开会",
            "[图片] 这个怎么弄",
            "收到，谢谢",
            "OK",
        )
        samples.forEach { sample ->
            assertFalse(ChatText.isNoise(sample), "unexpected noise: $sample")
        }
    }
}
