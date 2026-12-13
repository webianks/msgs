package com.webianks.msgs.data

/**
 * Collapses a list of messages (any order) into one [Conversation] per thread,
 * newest conversation first. Kept free of Android types so it can be unit tested.
 */
object ConversationGrouper {

    /**
     * @param readUpTo per-thread time up to which the user has read the conversation in this app;
     *   incoming messages at or before it count as read even if the provider still says unread
     *   (the provider can only be written to by the default SMS app).
     */
    fun group(messages: List<Message>, readUpTo: Map<Long, Long> = emptyMap()): List<Conversation> =
        messages
            .groupBy { it.threadId }
            .map { (threadId, inThread) ->
                val latest = inThread.maxBy { it.date }
                val readMark = readUpTo[threadId] ?: Long.MIN_VALUE
                Conversation(
                    threadId = threadId,
                    address = latest.address,
                    snippet = latest.body,
                    date = latest.date,
                    unreadCount = inThread.count { it.isIncoming && !it.read && it.date > readMark },
                    lastMessageId = latest.id,
                    lastIsOutgoing = !latest.isIncoming,
                )
            }
            .sortedByDescending { it.date }
}
