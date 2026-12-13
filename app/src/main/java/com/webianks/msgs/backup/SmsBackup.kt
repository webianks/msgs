package com.webianks.msgs.backup

import android.content.Context
import android.net.Uri
import android.util.JsonReader
import android.util.JsonToken
import android.util.JsonWriter
import com.webianks.msgs.data.Message
import com.webianks.msgs.data.SmsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStreamReader
import java.io.OutputStreamWriter

/**
 * Exports all SMS to a JSON file the user picks (local storage, Drive, etc. through the system file
 * picker) and restores them. Replaces the shut-down Google Drive Android API backup.
 *
 * Format: {"version":1,"messages":[{"address","body","date","type","read"}]}
 */
object SmsBackup {

    private const val VERSION = 1

    suspend fun export(context: Context, target: Uri): Int = withContext(Dispatchers.IO) {
        val messages = SmsRepository.get(context).allMessages()
        val stream = context.contentResolver.openOutputStream(target, "wt")
            ?: error("Can't open the selected file")
        JsonWriter(OutputStreamWriter(stream, Charsets.UTF_8)).use { w ->
            w.setIndent("  ")
            w.beginObject()
            w.name("version").value(VERSION.toLong())
            w.name("messages").beginArray()
            messages.forEach { m ->
                w.beginObject()
                w.name("address").value(m.address)
                w.name("body").value(m.body)
                w.name("date").value(m.date)
                w.name("type").value(m.type.toLong())
                w.name("read").value(m.read)
                w.endObject()
            }
            w.endArray()
            w.endObject()
        }
        messages.size
    }

    /** Returns how many messages were added (duplicates already on the phone are skipped). */
    suspend fun restore(context: Context, source: Uri): Int = withContext(Dispatchers.IO) {
        val repo = SmsRepository.get(context)
        val stream = context.contentResolver.openInputStream(source) ?: error("Can't open the selected file")
        var added = 0
        JsonReader(InputStreamReader(stream, Charsets.UTF_8)).use { r ->
            r.beginObject()
            while (r.hasNext()) {
                when (r.nextName()) {
                    "messages" -> {
                        r.beginArray()
                        while (r.hasNext()) {
                            val m = readMessage(r)
                            if (m != null && repo.insertRaw(m)) added++
                        }
                        r.endArray()
                    }
                    else -> r.skipValue()
                }
            }
            r.endObject()
        }
        added
    }

    private fun readMessage(r: JsonReader): Message? {
        var address: String? = null
        var body: String? = null
        var date = 0L
        var type = 1
        var read = true
        r.beginObject()
        while (r.hasNext()) {
            when (r.nextName()) {
                "address" -> address = r.nextStringOrNull()
                "body" -> body = r.nextStringOrNull()
                "date" -> date = r.nextLong()
                "type" -> type = r.nextInt()
                "read" -> read = r.nextBoolean()
                else -> r.skipValue()
            }
        }
        r.endObject()
        if (address.isNullOrBlank() || body == null || date == 0L) return null
        return Message(id = 0, threadId = 0, address = address, body = body, date = date, type = type, read = read)
    }

    private fun JsonReader.nextStringOrNull(): String? =
        if (peek() == JsonToken.NULL) { nextNull(); null } else nextString()
}
