package com.webianks.msgs.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * The last conversation list, saved to app storage so the next launch can show it instantly
 * while the fresh list is read from the SMS provider in the background.
 */
class ConversationCache(context: Context) {

    private val file = File(context.applicationContext.filesDir, "conversations.json")

    fun read(): List<Conversation>? = runCatching {
        if (!file.exists()) return null
        val array = JSONArray(file.readText())
        List(array.length()) { i ->
            val o = array.getJSONObject(i)
            Conversation(
                threadId = o.getLong("threadId"),
                address = o.getString("address"),
                snippet = o.getString("snippet"),
                date = o.getLong("date"),
                unreadCount = o.getInt("unread"),
                lastIsOutgoing = o.getBoolean("outgoing"),
                displayName = o.getString("name"),
                lastMessageId = o.optLong("lastId"),
            )
        }
    }.getOrNull()

    fun write(conversations: List<Conversation>) {
        runCatching {
            val array = JSONArray()
            conversations.forEach {
                array.put(
                    JSONObject()
                        .put("threadId", it.threadId).put("address", it.address).put("snippet", it.snippet)
                        .put("date", it.date).put("unread", it.unreadCount).put("outgoing", it.lastIsOutgoing)
                        .put("name", it.displayName).put("lastId", it.lastMessageId),
                )
            }
            val tmp = File(file.parentFile, "${file.name}.tmp")
            tmp.writeText(array.toString())
            tmp.renameTo(file)
        }
    }
}
