package com.webianks.msgs.data

import android.provider.Telephony

/** One SMS row from the system provider. */
data class Message(
    val id: Long,
    val threadId: Long,
    val address: String,
    val body: String,
    val date: Long,
    val type: Int,
    val read: Boolean,
) {
    val isIncoming: Boolean get() = type == Telephony.Sms.MESSAGE_TYPE_INBOX
    val isPending: Boolean
        get() = type == Telephony.Sms.MESSAGE_TYPE_OUTBOX || type == Telephony.Sms.MESSAGE_TYPE_QUEUED
    val isFailed: Boolean get() = type == Telephony.Sms.MESSAGE_TYPE_FAILED
}

/** A conversation summary: the latest message of a thread plus its unread count. */
data class Conversation(
    val threadId: Long,
    val address: String,
    val snippet: String,
    val date: Long,
    val unreadCount: Int,
    val lastIsOutgoing: Boolean,
    val displayName: String = address,
    val lastMessageId: Long = 0,
)
