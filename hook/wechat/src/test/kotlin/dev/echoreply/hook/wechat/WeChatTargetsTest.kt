package dev.echoreply.hook.wechat

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WeChatTargetsTest {

    @Test
    fun `all known chat activities are recognized`() {
        val expected = setOf(
            "com.tencent.mm.ui.chatting.ChattingUI",
            "com.tencent.mm.ui.chatting.variants.ChattingMainUI",
            "com.tencent.mm.ui.chatting.variants.ChattingMainUIV2",
            "com.tencent.mm.ui.chatting.ChatRoomUI",
        )
        assertEquals(expected, WeChatTargets.CHAT_ACTIVITIES)
        expected.forEach { className ->
            assertTrue(WeChatTargets.isChatActivity(className), "expected chat activity: $className")
        }
    }

    @Test
    fun `non chat activities are rejected`() {
        assertFalse(WeChatTargets.isChatActivity("com.tencent.mm.ui.LauncherUI"))
        assertFalse(WeChatTargets.isChatActivity("com.tencent.mm.ui.chatting.ChattingUI\$1"))
        assertFalse(WeChatTargets.isChatActivity("com.tencent.mm.ui.chatting.ChattingUIFragment"))
        assertFalse(WeChatTargets.isChatActivity("ChattingUI"))
    }

    @Test
    fun `null and blank activity names are rejected`() {
        assertFalse(WeChatTargets.isChatActivity(null))
        assertFalse(WeChatTargets.isChatActivity(""))
        assertFalse(WeChatTargets.isChatActivity("   "))
    }

    @Test
    fun `all known chat fragments are recognized`() {
        val expected = setOf(
            "com.tencent.mm.ui.chatting.BaseChattingUIFragment",
            "com.tencent.mm.ui.chatting.ChattingUIFragment",
            "com.tencent.mm.ui.chatting.variants.ChattingMainUI",
        )
        assertEquals(expected, WeChatTargets.CHAT_FRAGMENTS)
        expected.forEach { className ->
            assertTrue(WeChatTargets.isChatFragment(className), "expected chat fragment: $className")
        }
    }

    @Test
    fun `non chat fragments and null are rejected`() {
        assertFalse(WeChatTargets.isChatFragment("com.tencent.mm.ui.chatting.ChattingUI"))
        assertFalse(WeChatTargets.isChatFragment("com.tencent.mm.ui.chatting.ChattingUIFragment\$Inner"))
        assertFalse(WeChatTargets.isChatFragment(null))
        assertFalse(WeChatTargets.isChatFragment(""))
    }

    @Test
    fun `group talkers end with chatroom suffix`() {
        assertTrue(WeChatTargets.isGroupTalker("123456@chatroom"))
        assertTrue(WeChatTargets.isGroupTalker("  123456@chatroom  "))
        // 按 trim 后 endsWith 的字面规则：裸 @chatroom 也命中（调用方可自行要求非空前缀）。
        assertTrue(WeChatTargets.isGroupTalker("@chatroom"))
        assertFalse(WeChatTargets.isGroupTalker("wxid_abc123"))
        assertFalse(WeChatTargets.isGroupTalker("123456@chatroomX"))
        assertFalse(WeChatTargets.isGroupTalker(""))
    }

    @Test
    fun `official talkers start with gh underscore`() {
        assertTrue(WeChatTargets.isOfficialTalker("gh_1234567890"))
        assertTrue(WeChatTargets.isOfficialTalker("  gh_abc  "))
        assertFalse(WeChatTargets.isOfficialTalker("wxid_abc123"))
        assertFalse(WeChatTargets.isOfficialTalker("gh"))
        assertFalse(WeChatTargets.isOfficialTalker("GH_abc"))
        assertFalse(WeChatTargets.isOfficialTalker(""))
    }

    @Test
    fun `send button labels match chinese and english text`() {
        assertTrue(WeChatTargets.looksLikeSendButton("发送", null))
        assertTrue(WeChatTargets.looksLikeSendButton(" 发送 ", null))
        assertTrue(WeChatTargets.looksLikeSendButton("Send", null))
        assertTrue(WeChatTargets.looksLikeSendButton("send", null))
        assertTrue(WeChatTargets.looksLikeSendButton(" 发 送 ", null))
        assertTrue(WeChatTargets.looksLikeSendButton("发送消息", null))
    }

    @Test
    fun `send button falls back to content description`() {
        assertTrue(WeChatTargets.looksLikeSendButton("好的", "发送"))
        assertTrue(WeChatTargets.looksLikeSendButton(null, " 发送 "))
        assertTrue(WeChatTargets.looksLikeSendButton("", "Send"))
        assertFalse(WeChatTargets.looksLikeSendButton(null, null))
        assertFalse(WeChatTargets.looksLikeSendButton("", ""))
        assertFalse(WeChatTargets.looksLikeSendButton("好的", "输入框"))
    }

    @Test
    fun `ordinary text is not a send button`() {
        assertFalse(WeChatTargets.looksLikeSendButton("好的", null))
        assertFalse(WeChatTargets.looksLikeSendButton("在吗", "消息"))
        assertFalse(WeChatTargets.looksLikeSendButton("   ", "   "))
    }

    @Test
    fun `talker keys and send labels keep expected values`() {
        assertEquals(
            listOf("Chat_User", "chat_user", "talkerUserName", "talker", "username", "user_name"),
            WeChatTargets.TALKER_KEYS,
        )
        assertEquals(listOf("发送", "Send", "send"), WeChatTargets.SEND_LABELS)
    }
}
