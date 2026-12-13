package com.webianks.msgs.data

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Archived conversations (by thread id), stored on the device. */
class ConversationPrefs private constructor(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("conversation_prefs", Context.MODE_PRIVATE)
    private val _archived = MutableStateFlow(read())
    val archived: StateFlow<Set<Long>> = _archived.asStateFlow()

    @Synchronized
    fun setArchived(threadId: Long, archived: Boolean) {
        val next = if (archived) _archived.value + threadId else _archived.value - threadId
        prefs.edit { putStringSet(KEY_ARCHIVED, next.map(Long::toString).toSet()) }
        _archived.value = next
    }

    /** A new message brings an archived conversation back to the inbox. */
    fun unarchive(threadId: Long) {
        if (threadId in _archived.value) setArchived(threadId, false)
    }

    private fun read(): Set<Long> =
        prefs.getStringSet(KEY_ARCHIVED, emptySet()).orEmpty().mapNotNull(String::toLongOrNull).toSet()

    companion object {
        private const val KEY_ARCHIVED = "archived"

        @Volatile private var instance: ConversationPrefs? = null
        fun get(context: Context): ConversationPrefs =
            instance ?: synchronized(this) { instance ?: ConversationPrefs(context).also { instance = it } }
    }
}
