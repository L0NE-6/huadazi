package dev.echoreply.hook.common

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SentTrackerTest {

    @Test
    fun `record marks text as sent`() {
        SentTracker.clear()
        SentTracker.record("收到")
        assertTrue(SentTracker.wasSent("收到"))
        assertFalse(SentTracker.wasSent("没发过"))
    }

    @Test
    fun `comparison ignores surrounding whitespace`() {
        SentTracker.clear()
        SentTracker.record("  好的  ")
        assertTrue(SentTracker.wasSent("好的"))
        assertTrue(SentTracker.wasSent("\t好的\n"))
        assertFalse(SentTracker.wasSent("好的呀"))
    }

    @Test
    fun `keeps only the latest fifty entries`() {
        SentTracker.clear()
        for (i in 0 until 60) {
            SentTracker.record("消息$i")
        }
        assertFalse(SentTracker.wasSent("消息0"))
        assertFalse(SentTracker.wasSent("消息9"))
        assertTrue(SentTracker.wasSent("消息10"))
        assertTrue(SentTracker.wasSent("消息59"))
    }

    @Test
    fun `clear removes all recorded texts`() {
        SentTracker.clear()
        SentTracker.record("在吗")
        assertTrue(SentTracker.wasSent("在吗"))
        SentTracker.clear()
        assertFalse(SentTracker.wasSent("在吗"))
    }

    @Test
    fun `blank text is ignored`() {
        SentTracker.clear()
        SentTracker.record("   \n\t ")
        assertFalse(SentTracker.wasSent(""))
        assertFalse(SentTracker.wasSent("   "))
    }
}
