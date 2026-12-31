package dev.echoreply.hook.common

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AutoReplyGateTest {

    @Test
    fun `first incoming is allowed and blank incoming is rejected`() {
        val gate = AutoReplyGate()
        assertTrue(gate.shouldReply("你好", 1_000L))
        assertFalse(gate.shouldReply("", 1_000L))
        assertFalse(gate.shouldReply("   ", 1_000L))
        assertFalse(gate.shouldReply("\t\n  \u3000", 1_000L))
    }

    @Test
    fun `never sent state allows reply at any timestamp`() {
        val gate = AutoReplyGate()
        assertTrue(gate.shouldReply("你好", 0L))
        assertTrue(gate.shouldReply("你好", 123L))
        assertTrue(gate.shouldReply("你好", -5L))
    }

    @Test
    fun `markHandled blocks the same incoming and allows a new one`() {
        val gate = AutoReplyGate()
        gate.markHandled("在吗", 1_000L)
        assertFalse(gate.shouldReply("在吗", 1_000L))
        assertFalse(gate.shouldReply("在吗", 2_000L))
        assertTrue(gate.shouldReply("明天见", 2_000L))
    }

    @Test
    fun `markHandled does not start cooldown`() {
        val gate = AutoReplyGate(3_000L)
        gate.markHandled("在吗", 1_000L)
        assertTrue(gate.shouldReply("明天见", 1_000L))
    }

    @Test
    fun `markSent blocks incoming equal to the sent text`() {
        val gate = AutoReplyGate(3_000L)
        gate.markSent("收到", 1_000L)
        // 冷却期已过（4000ms >= 3000ms），但文本等于自己刚发的，仍然不回复
        assertFalse(gate.shouldReply("收到", 5_000L))
        assertTrue(gate.shouldReply("还有一件事", 5_000L))
    }

    @Test
    fun `cooldown blocks within window and allows at or after boundary`() {
        val gate = AutoReplyGate(3_000L)
        gate.markSent("好的", 1_000L)
        assertFalse(gate.shouldReply("新消息", 1_000L))
        assertFalse(gate.shouldReply("新消息", 3_999L))
        assertTrue(gate.shouldReply("新消息", 4_000L))
        assertTrue(gate.shouldReply("新消息", 5_000L))
    }

    @Test
    fun `custom cooldown of zero allows reply immediately`() {
        val gate = AutoReplyGate(0L)
        gate.markSent("好的", 1_000L)
        assertTrue(gate.shouldReply("新消息", 1_000L))
        assertTrue(gate.shouldReply("新消息", 1_001L))
        // 但已发文本本身仍被去重挡住
        assertFalse(gate.shouldReply("好的", 1_001L))
    }

    @Test
    fun `custom cooldown of one second is respected`() {
        val gate = AutoReplyGate(1_000L)
        gate.markSent("好的", 2_000L)
        assertFalse(gate.shouldReply("新消息", 2_000L))
        assertFalse(gate.shouldReply("新消息", 2_999L))
        assertTrue(gate.shouldReply("新消息", 3_000L))
    }

    @Test
    fun `reset clears handled sent and cooldown state`() {
        val gate = AutoReplyGate(3_000L)
        gate.markHandled("在吗", 1_000L)
        gate.markSent("在的", 1_000L)
        assertFalse(gate.shouldReply("在吗", 1_100L))
        assertFalse(gate.shouldReply("在的", 1_100L))
        assertFalse(gate.shouldReply("新消息", 1_100L))

        gate.reset()

        assertTrue(gate.shouldReply("在吗", 1_100L))
        assertTrue(gate.shouldReply("在的", 1_100L))
        assertTrue(gate.shouldReply("新消息", 1_100L))
    }

    @Test
    fun `handled incoming is compared after trim`() {
        val gate = AutoReplyGate(3_000L)
        gate.markHandled("  在吗 \n", 1_000L)
        assertFalse(gate.shouldReply("在吗", 2_000L))
        assertFalse(gate.shouldReply("  在吗  ", 2_000L))
        assertTrue(gate.shouldReply("在吗？", 2_000L))
    }

    @Test
    fun `sent text is compared after trim`() {
        val gate = AutoReplyGate(3_000L)
        gate.markSent("  好的  ", 1_000L)
        assertFalse(gate.shouldReply("好的", 1_000L))
        assertFalse(gate.shouldReply("\t好的\n", 1_000L))
        // 冷却期结束后，已发文本仍不回复
        assertFalse(gate.shouldReply("  好的", 10_000L))
    }
}
