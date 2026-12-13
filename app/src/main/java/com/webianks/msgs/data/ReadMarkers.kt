package com.webianks.msgs.data

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Remembers, per conversation, when the user last read it in this app. Only the default SMS app
 * may write the provider's `read` flag, so without this a conversation opened here would stay
 * "unread" forever whenever another app is the default.
 */
class ReadMarkers private constructor(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("read_markers", Context.MODE_PRIVATE)
    private val _marks = MutableStateFlow(load())
    val marks: StateFlow<Map<Long, Long>> = _marks.asStateFlow()

    @Synchronized
    fun markRead(threadId: Long, upTo: Long = System.currentTimeMillis()) {
        prefs.edit { putLong(threadId.toString(), upTo) }
        _marks.value = _marks.value + (threadId to upTo)
    }

    @Synchronized
    fun markUnread(threadId: Long) {
        prefs.edit { remove(threadId.toString()) }
        _marks.value = _marks.value - threadId
    }

    private fun load(): Map<Long, Long> =
        prefs.all.mapNotNull { (k, v) -> k.toLongOrNull()?.let { id -> (v as? Long)?.let { id to it } } }.toMap()

    companion object {
        @Volatile private var instance: ReadMarkers? = null
        fun get(context: Context): ReadMarkers =
            instance ?: synchronized(this) { instance ?: ReadMarkers(context).also { instance = it } }
    }
}
