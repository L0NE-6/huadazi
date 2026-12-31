package dev.echoreply.core.data

import java.io.File
import java.nio.file.Files
import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EchoStoreTest {

    private fun tempStore(): Pair<EchoStore, File> {
        val dir = Files.createTempDirectory("echoreply-store-test").toFile()
        return EchoStore(dir) to dir
    }

    @Test
    fun `memory is scoped by contact id`() {
        val (store, _) = tempStore()
        store.addMemory("alice", "喜欢猫")
        store.addMemory("bob", "在加班")
        store.addMemory("alice", "周末有空")

        assertEquals(listOf("喜欢猫", "周末有空"), store.memories("alice").map { it.text })
        assertEquals(listOf("在加班"), store.memories("bob").map { it.text })
        assertTrue(store.memories("carol").isEmpty())
    }

    @Test
    fun `blank memory and style sample are ignored`() {
        val (store, _) = tempStore()
        store.addMemory("alice", "   ")
        store.addStyleSample("")
        store.addStyleSample("  \n ")

        assertTrue(store.memories("alice").isEmpty())
        assertTrue(store.styleSamples().isEmpty())
    }

    @Test
    fun `style samples are stored trimmed and capped at 200 chars`() {
        val (store, _) = tempStore()
        store.addStyleSample("  哈哈哈好呀  ")
        store.addStyleSample("长".repeat(250))

        val samples = store.styleSamples()
        assertEquals(2, samples.size)
        assertEquals("哈哈哈好呀", samples[0].text)
        assertEquals(200, samples[1].text.length)
    }

    @Test
    fun `recall and reply history are persisted across instances`() {
        val (store, dir) = tempStore()
        store.addRecall(RecallRecord("alice", "other", "撤回的内容", 100L))
        store.addReplyRecord(ReplyRecord("alice", "在吗", listOf("在的", "怎么啦"), 200L))

        val reopened = EchoStore(dir)
        assertEquals(listOf("撤回的内容"), reopened.recallRecords().map { it.text })
        assertEquals(1, reopened.recallRecords().size)
        assertEquals(listOf("在的", "怎么啦"), reopened.replyHistory().single().candidates)
        assertEquals("在吗", reopened.replyHistory().single().incoming)
    }

    @Test
    fun `corrupted json file degrades to empty list`() {
        val (store, dir) = tempStore()
        File(dir, "memory.json").writeText("{not valid json")
        File(dir, "style.json").writeText("not json at all")

        assertTrue(store.memories("alice").isEmpty())
        assertTrue(store.styleSamples().isEmpty())
    }

    @Test
    fun `memory list is capped at 500 entries`() {
        val (store, _) = tempStore()
        repeat(520) { store.addMemory("alice", "m$it") }

        val list = store.memories("alice")
        assertEquals(500, list.size)
        assertEquals("m20", list.first().text)
        assertEquals("m519", list.last().text)
    }

    @Test
    fun `style samples are capped at 300 entries`() {
        val (store, _) = tempStore()
        repeat(310) { store.addStyleSample("s$it") }

        val list = store.styleSamples()
        assertEquals(300, list.size)
        assertEquals("s10", list.first().text)
        assertEquals("s309", list.last().text)
    }

    /** 固定本地日期（中午 12 点，避免时区边界抖动）对应的时间戳。 */
    private fun epochOf(date: String): Long =
        LocalDate.parse(date)
            .atTime(12, 0)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

    @Test
    fun `usage starts at zero and counts two generations as two`() {
        val (store, _) = tempStore()
        val day = epochOf("2026-03-01")

        assertEquals(0, store.usageToday(day))

        store.addUsage(day)
        store.addUsage(day)
        assertEquals(2, store.usageToday(day))
    }

    @Test
    fun `usage is tracked per day and persisted across instances`() {
        val (store, dir) = tempStore()
        val day1 = epochOf("2026-03-01")
        val day2 = epochOf("2026-03-02")
        val day3 = epochOf("2026-03-03")

        store.addUsage(day1)
        store.addUsage(day2)
        store.addUsage(day2)

        assertEquals(1, store.usageToday(day1))
        assertEquals(2, store.usageToday(day2))
        assertEquals(0, store.usageToday(day3))

        val reopened = EchoStore(dir)
        assertEquals(1, reopened.usageToday(day1))
        assertEquals(2, reopened.usageToday(day2))
        assertEquals(0, reopened.usageToday(day3))
        assertTrue(File(dir, "usage.json").isFile)
    }

    @Test
    fun `usage prunes entries older than 30 days`() {
        val (store, dir) = tempStore()
        val old = epochOf("2026-01-01")
        val recent = epochOf("2026-01-30")
        val later = epochOf("2026-02-15")

        store.addUsage(old)
        store.addUsage(recent)
        store.addUsage(later)

        assertEquals(0, store.usageToday(old))
        assertEquals(1, store.usageToday(recent))
        assertEquals(1, store.usageToday(later))

        val text = File(dir, "usage.json").readText()
        assertFalse(text.contains("2026-01-01"))
        assertTrue(text.contains("2026-01-30"))
        assertTrue(text.contains("2026-02-15"))
    }

    @Test
    fun `usage keeps exactly the 30 day window`() {
        val (store, _) = tempStore()
        val day0 = epochOf("2026-01-01")

        store.addUsage(day0)
        // +29 天：仍在 30 天窗口内（含当天）
        store.addUsage(epochOf("2026-01-30"))
        assertEquals(1, store.usageToday(day0))

        // +30 天：超出窗口，旧日期被清理
        store.addUsage(epochOf("2026-01-31"))
        assertEquals(0, store.usageToday(day0))
        assertEquals(1, store.usageToday(epochOf("2026-01-30")))
        assertEquals(1, store.usageToday(epochOf("2026-01-31")))
    }

    @Test
    fun `clearAll removes every persisted file including usage`() {
        val (store, dir) = tempStore()
        val day = epochOf("2026-03-01")
        store.addMemory("alice", "喜欢猫")
        store.addStyleSample("好呀")
        store.addRecall(RecallRecord("alice", "other", "撤回的内容", 1L))
        store.addReplyRecord(ReplyRecord("alice", "在吗", listOf("在的"), 2L))
        store.addUsage(day)

        store.clearAll()

        val reopened = EchoStore(dir)
        assertTrue(reopened.memories("alice").isEmpty())
        assertTrue(reopened.styleSamples().isEmpty())
        assertTrue(reopened.recallRecords().isEmpty())
        assertTrue(reopened.replyHistory().isEmpty())
        assertEquals(0, reopened.usageToday(day))
    }
}
