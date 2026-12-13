package com.webianks.msgs.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.webianks.msgs.data.Conversation
import com.webianks.msgs.data.SmsRepository
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ConversationListViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = SmsRepository.get(app)
    private val query = MutableStateFlow("")
    private val permissionsGranted = MutableStateFlow(false)

    /** null while loading. */
    @OptIn(FlowPreview::class, kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val conversations: StateFlow<List<Conversation>?> =
        combine(permissionsGranted, query.debounce(250)) { granted, q -> granted to q }
            .flatMapLatest { (granted, q) ->
                if (!granted) flow { emit(emptyList()) }
                else repo.changes().flatMapLatest { flow { emit(repo.conversations(q)) } }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setQuery(text: String) { query.value = text }

    fun onPermissionsChanged(granted: Boolean) {
        if (granted) repo.contacts.clear()
        permissionsGranted.value = granted
    }

    fun deleteThread(threadId: Long) {
        viewModelScope.launch { repo.deleteThread(threadId) }
    }
}
