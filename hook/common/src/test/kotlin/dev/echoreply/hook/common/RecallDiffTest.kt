package dev.echoreply.hook.common

import dev.echoreply.hook.common.ChatText.Row
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RecallDiffTest {

    @Test
    fun `hasRecallNotice detects recall rows`() {
        assertTrue(RecallDiff.hasRecallNotice(listOf(Row("对方撤回了一条消息", system = true))))
        assertTrue(RecallDiff.hasRecallNotice(listOf(Row("你撤回了一条消息", system = true))))
        assertTrue(RecallDiff.hasRecallNotice(listOf(Row("撤回了一条消息", system = true))))
        assertTrue(
            RecallDiff.hasRecallNotice(
                listOf(Row("第一条"), Row("对方撤回了一条消息")),
            ),
        )
        assertFalse(RecallDiff.hasRecallNotice(emptyList()))
        assertFalse(RecallDiff.hasRecallNotice(listOf(Row("第一条"), Row("第二条"))))
    }

    @Test
    fun `no recall notice returns empty list`() {
        val previous = listOf("第一条", "第二条")
        val rows = listOf(
            Row("第一条"),
            Row("明天见"),
        )
        assertEquals(emptyList<String>(), RecallDiff.recalled(previous, rows))
    }

    @Test
    fun `recall notice with one missing incoming returns that message`() {
        val previous = listOf("第一条", "第二条")
        val rows = listOf(
            Row("第一条"),
            Row("对方撤回了一条消息", system = true),
        )
        assertEquals(listOf("第二条"), RecallDiff.recalled(previous, rows))
    }

    @Test
    fun `recall notice row without system flag still detects recall`() {
        val previous = listOf("第一条", "第二条")
        val rows = listOf(
            Row("第一条"),
            Row("对方撤回了一条消息"),
        )
        assertEquals(listOf("第二条"), RecallDiff.recalled(previous, rows))
    }

    @Test
    fun `recall notice with all incoming still present returns empty list`() {
        val previous = listOf("第一条", "第二条")
        val rows = listOf(
            Row("第一条"),
            Row("第二条"),
            Row("对方撤回了一条消息", system = true),
        )
        assertEquals(emptyList<String>(), RecallDiff.recalled(previous, rows))
    }

    @Test
    fun `empty previous incoming returns empty list`() {
        val rows = listOf(
            Row("第一条"),
            Row("对方撤回了一条消息", system = true),
        )
        assertEquals(emptyList<String>(), RecallDiff.recalled(emptyList(), rows))
    }

    @Test
    fun `no incoming rows in current rows returns empty list`() {
        val previous = listOf("第一条")
        val onlySystemRows = listOf(
            Row("对方撤回了一条消息", system = true),
            Row("系统提示", system = true),
        )
        assertEquals(emptyList<String>(), RecallDiff.recalled(previous, onlySystemRows))

        val onlyFromMeRows = listOf(
            Row("我发的消息", fromMe = true),
            Row("对方撤回了一条消息", system = true),
        )
        assertEquals(emptyList<String>(), RecallDiff.recalled(previous, onlyFromMeRows))
    }

    @Test
    fun `fromMe and system rows are excluded from current incoming`() {
        val previous = listOf("在吗")
        val rows = listOf(
            Row("在吗"),
            Row("我发的消息", fromMe = true),
            Row("系统提示", system = true),
            Row("对方撤回了一条消息", system = true),
        )
        assertEquals(emptyList<String>(), RecallDiff.recalled(previous, rows))
    }

    @Test
    fun `multiple missing incoming keep previous order and are distinct`() {
        val previous = listOf("第一条", "第二条", "第三条", "第二条")
        val rows = listOf(
            Row("第三条"),
            Row("对方撤回了一条消息", system = true),
        )
        assertEquals(listOf("第一条", "第二条"), RecallDiff.recalled(previous, rows))
    }

    @Test
    fun `missing incoming order follows previous list not current list`() {
        val previous = listOf("B", "A", "C")
        val rows = listOf(
            Row("C"),
            Row("对方撤回了一条消息", system = true),
        )
        assertEquals(listOf("B", "A"), RecallDiff.recalled(previous, rows))
    }

    @Test
    fun `texts are compared after cleanText`() {
        val previous = listOf("  你好  世界  ")
        val stillThere = listOf(
            Row("你好 世界"),
            Row("对方撤回了一条消息", system = true),
        )
        assertEquals(emptyList<String>(), RecallDiff.recalled(previous, stillThere))

        val previousRaw = listOf("  你好 \n 世界  ")
        val missing = listOf(
            Row("别的消息"),
            Row("对方撤回了一条消息", system = true),
        )
        assertEquals(listOf("你好 世界"), RecallDiff.recalled(previousRaw, missing))
    }

    @Test
    fun `blank previous entries are ignored`() {
        val previous = listOf("", "   ", "第一条")
        val rows = listOf(
            Row("别的消息"),
            Row("对方撤回了一条消息", system = true),
        )
        assertEquals(listOf("第一条"), RecallDiff.recalled(previous, rows))
    }
}
