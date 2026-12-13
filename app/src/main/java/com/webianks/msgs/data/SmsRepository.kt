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
import kotlinx.coroutines.withContext

/**
 * All reads and writes to the system SMS provider. Every suspend function runs on [Dispatchers.IO].
 */
class SmsRepository(context: Context) {

    private val appContext = context.applicationContext
    private val resolver = appContext.contentResolver
    val contacts = ContactNames(appContext)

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
    }.conflate()

    /**
     * One summary per thread, newest first. With a [query], keeps threads whose contact name,
     * number or any message body contains it.
     */
    suspend fun conversations(query: String? = null): List<Conversation> = withContext(Dispatchers.IO) {
        val messages = queryMessages(null, null, SORT_DESC)
        val all = ConversationGrouper.group(messages).map { it.copy(displayName = contacts.nameFor(it.address)) }
        val q = query?.trim().orEmpty()
        if (q.isEmpty()) return@withContext all
        val bodyHits = messages.filter { it.body.contains(q, ignoreCase = true) }.mapTo(HashSet()) { it.threadId }
        all.filter {
            it.threadId in bodyHits ||
                it.displayName.contains(q, ignoreCase = true) ||
                it.address.contains(q, ignoreCase = true)
        }
    }

    suspend fun messages(threadId: Long): List<Message> = withContext(Dispatchers.IO) {
        queryMessages("${Telephony.Sms.THREAD_ID} = ?", arrayOf(threadId.toString()), SORT_ASC)
    }

    suspend fun allMessages(): List<Message> = withContext(Dispatchers.IO) {
        queryMessages(null, null, SORT_ASC)
    }

    suspend fun markThreadRead(threadId: Long) = withContext(Dispatchers.IO) {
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

    private fun queryMessages(selection: String?, args: Array<String>?, sort: String): List<Message> {
        val cursor = runCatching {
            resolver.query(Telephony.Sms.CONTENT_URI, PROJECTION, selection, args, sort)
        }.getOrNull() ?: return emptyList()
        return cursor.use { it.toMessages() }
    }

    private fun Cursor.toMessages(): List<Message> {
        val id = getColumnIndexOrThrow(Telephony.Sms._ID)
        val thread = getColumnIndexOrThrow(Telephony.Sms.THREAD_ID)
        val address = getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
        val body = getColumnIndexOrThrow(Telephony.Sms.BODY)
        val date = getColumnIndexOrThrow(Telephony.Sms.DATE)
        val type = getColumnIndexOrThrow(Telephony.Sms.TYPE)
        val read = getColumnIndexOrThrow(Telephony.Sms.READ)
        val out = ArrayList<Message>(count)
        while (moveToNext()) {
            out += Message(
                id = getLong(id),
                threadId = getLong(thread),
                address = getString(address).orEmpty(),
                body = getString(body).orEmpty(),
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
        private const val SORT_DESC = "${Telephony.Sms.DATE} DESC"
        private const val SORT_ASC = "${Telephony.Sms.DATE} ASC"

        @Volatile private var instance: SmsRepository? = null
        fun get(context: Context): SmsRepository =
            instance ?: synchronized(this) { instance ?: SmsRepository(context).also { instance = it } }
    }
}
