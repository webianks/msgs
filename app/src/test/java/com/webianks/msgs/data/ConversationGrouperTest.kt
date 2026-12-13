package com.webianks.msgs.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConversationGrouperTest {

    // Telephony.Sms.MESSAGE_TYPE_INBOX = 1, MESSAGE_TYPE_SENT = 2
    private fun msg(id: Long, thread: Long, date: Long, type: Int = 1, read: Boolean = true, body: String = "m$id") =
        Message(id, thread, "+1555000$thread", body, date, type, read)

    @Test
    fun `one conversation per thread, newest first`() {
        val result = ConversationGrouper.group(
            listOf(msg(1, 10, 100), msg(2, 20, 300), msg(3, 10, 200)),
        )
        assertEquals(listOf(20L, 10L), result.map { it.threadId })
        assertEquals("m3", result[1].snippet)
    }

    @Test
    fun `sent messages are included and flagged`() {
        val result = ConversationGrouper.group(listOf(msg(1, 10, 100), msg(2, 10, 200, type = 2)))
        assertEquals(1, result.size)
        assertEquals("m2", result[0].snippet)
        assertTrue(result[0].lastIsOutgoing)
    }

    @Test
    fun `counts only unread incoming messages`() {
        val result = ConversationGrouper.group(
            listOf(
                msg(1, 10, 100, read = false),
                msg(2, 10, 200, read = false),
                msg(3, 10, 300, type = 2, read = false),
            ),
        )
        assertEquals(2, result[0].unreadCount)
    }

    @Test
    fun `sent-only conversation appears`() {
        val result = ConversationGrouper.group(listOf(msg(1, 30, 100, type = 2)))
        assertEquals(1, result.size)
        assertFalse(result[0].unreadCount > 0)
    }

    @Test
    fun `empty input gives empty list`() {
        assertTrue(ConversationGrouper.group(emptyList()).isEmpty())
    }

    @Test
    fun `messages read in the app before the read mark are not unread`() {
        val messages = listOf(msg(1, 10, 100, read = false), msg(2, 10, 200, read = false))
        assertEquals(1, ConversationGrouper.group(messages, readUpTo = mapOf(10L to 150L))[0].unreadCount)
        assertEquals(0, ConversationGrouper.group(messages, readUpTo = mapOf(10L to 200L))[0].unreadCount)
    }

    @Test
    fun `latest message id is kept for snippet lookup`() {
        val result = ConversationGrouper.group(listOf(msg(7, 10, 100), msg(9, 10, 300), msg(8, 10, 200)))
        assertEquals(9L, result[0].lastMessageId)
    }
}
