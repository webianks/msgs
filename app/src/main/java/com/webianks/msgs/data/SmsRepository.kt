package com.webianks.msgs.data

import android.content.ContentValues
import android.content.Context
import android.database.ContentObserver
import android.database.Cursor
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Telephony
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.withContext

/**
 * All reads and writes to the system SMS provider. Every suspend function runs on [Dispatchers.IO].
 */
@OptIn(kotlinx.coroutines.FlowPreview::class)
class SmsRepository(context: Context) {

    private val appContext = context.applicationContext
    private val resolver = appContext.contentResolver
    val contacts = ContactNames(appContext)
    private val readMarkers = ReadMarkers.get(appContext)
    val cache = ConversationCache(appContext)

    /** Emits once immediately and again whenever the SMS provider changes. */
    fun changes(): Flow<Unit> = callbackFlow {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
        resolver.registerContentObserver(Telephony.Sms.CONTENT_URI, true, observer)
        // MMS/SMS combined URI is notified by some providers instead of the SMS one.
        resolver.registerContentObserver(Telephony.MmsSms.CONTENT_URI, true, observer)
        trySend(Unit)
        awaitClose { resolver.unregisterContentObserver(observer) }
    }.conflate().debounce(300)

    /**
     * One summary per thread, newest first. With a [query], keeps threads whose contact name,
     * number or any message body contains it.
     *
     * Without a query only small columns are read for every message; message bodies, which make up
     * most of the data, are fetched just for the latest message of each conversation.
     */
    suspend fun conversations(query: String? = null): List<Conversation> = withContext(Dispatchers.IO) {
        val readUpTo = readMarkers.marks.value
        val q = query?.trim().orEmpty()
        if (q.isEmpty()) {
            val grouped = ConversationGrouper.group(queryMessages(null, null, SORT_DESC, withBody = false), readUpTo)
            val snippets = bodiesFor(grouped.map { it.lastMessageId })
            return@withContext grouped.map {
                it.copy(snippet = snippets[it.lastMessageId].orEmpty(), displayName = contacts.nameFor(it.address))
            }
        }
        val messages = queryMessages(null, null, SORT_DESC)
        val bodyHits = messages.filter { it.body.contains(q, ignoreCase = true) }.mapTo(HashSet()) { it.threadId }
        ConversationGrouper.group(messages, readUpTo)
            .map { it.copy(displayName = contacts.nameFor(it.address)) }
            .filter {
                it.threadId in bodyHits ||
                    it.displayName.contains(q, ignoreCase = true) ||
                    it.address.contains(q, ignoreCase = true)
            }
    }

    private fun bodiesFor(ids: List<Long>): Map<Long, String> {
        val out = HashMap<Long, String>(ids.size)
        ids.chunked(500).forEach { chunk ->
            runCatching {
                resolver.query(
                    Telephony.Sms.CONTENT_URI, arrayOf(Telephony.Sms._ID, Telephony.Sms.BODY),
                    "${Telephony.Sms._ID} IN (${chunk.joinToString(",")})", null, null,
                )?.use { c -> while (c.moveToNext()) out[c.getLong(0)] = c.getString(1).orEmpty() }
            }
        }
        return out
    }

    suspend fun messages(threadId: Long): List<Message> = withContext(Dispatchers.IO) {
        queryMessages("${Telephony.Sms.THREAD_ID} = ?", arrayOf(threadId.toString()), SORT_ASC)
    }

    suspend fun allMessages(): List<Message> = withContext(Dispatchers.IO) {
        queryMessages(null, null, SORT_ASC)
    }

    /** Marks a conversation read here, and in the SMS provider too when this is the default SMS app. */
    suspend fun markThreadRead(threadId: Long) = withContext(Dispatchers.IO) {
        readMarkers.markRead(threadId)
        val values = ContentValues().apply {
            put(Telephony.Sms.READ, 1)
            put(Telephony.Sms.SEEN, 1)
        }
        runCatching {
            resolver.update(
                Telephony.Sms.CONTENT_URI, values,
                "${Telephony.Sms.THREAD_ID} = ? AND ${Telephony.Sms.READ} = 0", arrayOf(threadId.toString()),
            )
        }
    }

    suspend fun deleteMessage(id: Long): Boolean = withContext(Dispatchers.IO) {
        runCatching { resolver.delete(Uri.withAppendedPath(Telephony.Sms.CONTENT_URI, id.toString()), null, null) > 0 }
            .getOrDefault(false)
    }

    suspend fun deleteThread(threadId: Long): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            resolver.delete(Telephony.Sms.CONTENT_URI, "${Telephony.Sms.THREAD_ID} = ?", arrayOf(threadId.toString())) > 0
        }.getOrDefault(false)
    }

    fun threadIdFor(address: String): Long = Telephony.Threads.getOrCreateThreadId(appContext, address)

    /** Writes a received message to the inbox. Only works while this app is the default SMS app. */
    fun insertIncoming(address: String, body: String, dateSent: Long, read: Boolean = false): Uri? {
        val values = ContentValues().apply {
            put(Telephony.Sms.ADDRESS, address)
            put(Telephony.Sms.BODY, body)
            put(Telephony.Sms.DATE, System.currentTimeMillis())
            put(Telephony.Sms.DATE_SENT, dateSent)
            put(Telephony.Sms.READ, if (read) 1 else 0)
            put(Telephony.Sms.SEEN, if (read) 1 else 0)
            put(Telephony.Sms.THREAD_ID, threadIdFor(address))
        }
        return runCatching { resolver.insert(Telephony.Sms.Inbox.CONTENT_URI, values) }.getOrNull()
    }

    /** Writes an outgoing message to the outbox. Only works while this app is the default SMS app. */
    fun insertOutgoing(address: String, body: String): Uri? {
        val values = ContentValues().apply {
            put(Telephony.Sms.ADDRESS, address)
            put(Telephony.Sms.BODY, body)
            put(Telephony.Sms.DATE, System.currentTimeMillis())
            put(Telephony.Sms.READ, 1)
            put(Telephony.Sms.SEEN, 1)
            put(Telephony.Sms.THREAD_ID, threadIdFor(address))
        }
        return runCatching { resolver.insert(Telephony.Sms.Outbox.CONTENT_URI, values) }.getOrNull()
    }

    /** Inserts a message exactly as given (used by backup restore). Skips exact duplicates. */
    fun insertRaw(message: Message): Boolean {
        val exists = resolver.query(
            Telephony.Sms.CONTENT_URI, arrayOf(Telephony.Sms._ID),
            "${Telephony.Sms.ADDRESS} = ? AND ${Telephony.Sms.DATE} = ? AND ${Telephony.Sms.BODY} = ?",
            arrayOf(message.address, message.date.toString(), message.body), null,
        )?.use { it.count > 0 } ?: false
        if (exists) return false
        val values = ContentValues().apply {
            put(Telephony.Sms.ADDRESS, message.address)
            put(Telephony.Sms.BODY, message.body)
            put(Telephony.Sms.DATE, message.date)
            put(Telephony.Sms.TYPE, message.type)
            put(Telephony.Sms.READ, if (message.read) 1 else 0)
            put(Telephony.Sms.SEEN, 1)
            put(Telephony.Sms.THREAD_ID, threadIdFor(message.address))
        }
        return resolver.insert(Telephony.Sms.CONTENT_URI, values) != null
    }

    fun setType(uri: Uri, type: Int) {
        val values = ContentValues().apply { put(Telephony.Sms.TYPE, type) }
        runCatching { resolver.update(uri, values, null, null) }
    }

    private fun queryMessages(
        selection: String?, args: Array<String>?, sort: String, withBody: Boolean = true,
    ): List<Message> {
        val cursor = runCatching {
            resolver.query(
                Telephony.Sms.CONTENT_URI, if (withBody) PROJECTION else PROJECTION_NO_BODY, selection, args, sort,
            )
        }.getOrNull() ?: return emptyList()
        return cursor.use { it.toMessages() }
    }

    private fun Cursor.toMessages(): List<Message> {
        val id = getColumnIndexOrThrow(Telephony.Sms._ID)
        val thread = getColumnIndexOrThrow(Telephony.Sms.THREAD_ID)
        val address = getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
        val body = getColumnIndex(Telephony.Sms.BODY)
        val date = getColumnIndexOrThrow(Telephony.Sms.DATE)
        val type = getColumnIndexOrThrow(Telephony.Sms.TYPE)
        val read = getColumnIndexOrThrow(Telephony.Sms.READ)
        val out = ArrayList<Message>(count)
        while (moveToNext()) {
            out += Message(
                id = getLong(id),
                threadId = getLong(thread),
                address = getString(address).orEmpty(),
                body = if (body >= 0) getString(body).orEmpty() else "",
                date = getLong(date),
                type = getInt(type),
                read = getInt(read) != 0,
            )
        }
        return out
    }

    companion object {
        private val PROJECTION = arrayOf(
            Telephony.Sms._ID, Telephony.Sms.THREAD_ID, Telephony.Sms.ADDRESS, Telephony.Sms.BODY,
            Telephony.Sms.DATE, Telephony.Sms.TYPE, Telephony.Sms.READ,
        )
        private val PROJECTION_NO_BODY = PROJECTION.filter { it != Telephony.Sms.BODY }.toTypedArray()
        private const val SORT_DESC = "${Telephony.Sms.DATE} DESC"
        private const val SORT_ASC = "${Telephony.Sms.DATE} ASC"

        @Volatile private var instance: SmsRepository? = null
        fun get(context: Context): SmsRepository =
            instance ?: synchronized(this) { instance ?: SmsRepository(context).also { instance = it } }
    }
}
