package com.webianks.msgs.data

/**
 * Collapses a list of messages (any order) into one [Conversation] per thread,
 * newest conversation first. Kept free of Android types so it can be unit tested.
 */
object ConversationGrouper {

    fun group(messages: List<Message>): List<Conversation> =
        messages
            .groupBy { it.threadId }
            .map { (threadId, inThread) ->
                val latest = inThread.maxBy { it.date }
                Conversation(
                    threadId = threadId,
                    address = latest.address,
                    snippet = latest.body,
                    date = latest.date,
                    unreadCount = inThread.count { it.isIncoming && !it.read },
                    lastIsOutgoing = !latest.isIncoming,
                )
            }
            .sortedByDescending { it.date }
}
