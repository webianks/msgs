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
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.webianks.msgs.data.ConversationPrefs
import com.webianks.msgs.data.ReadMarkers
import kotlinx.coroutines.launch

class ConversationListViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = SmsRepository.get(app)
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query
    private val permissionsGranted = MutableStateFlow(false)

    private val readMarkers = ReadMarkers.get(app)
    private val cachedList = MutableStateFlow<List<Conversation>?>(null)

    /** null while loading. */
    @OptIn(FlowPreview::class, kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val fresh: StateFlow<List<Conversation>?> =
        combine(permissionsGranted, _query.debounce(250)) { granted, q -> granted to q }
            .flatMapLatest { (granted, q) ->
                if (!granted) flow { emit(emptyList()) }
                else merge(repo.changes(), readMarkers.marks.drop(1).map { }).flatMapLatest {
                    flow {
                        val fresh = repo.conversations(q)
                        emit(fresh)
                        if (q.isBlank()) withContext(Dispatchers.IO) { repo.cache.write(fresh) }
                    }
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        // Show the list saved by the previous launch right away; the fresh list replaces it.
        viewModelScope.launch(Dispatchers.IO) {
            val cached = repo.cache.read()
            if (cached != null) cachedList.compareAndSet(null, cached)
        }
    }

    private val prefs = ConversationPrefs.get(app)
    private val _showArchived = MutableStateFlow(false)
    val showArchived: StateFlow<Boolean> = _showArchived

    /** Archived conversations are hidden from the inbox and shown on their own in the archive view. */
    private val all: StateFlow<List<Conversation>?> =
        combine(fresh, cachedList, _query, permissionsGranted) { f, cached, q, granted ->
            f ?: if (granted && q.isBlank()) cached else null
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** The fresh list once loaded; until then the cached one (only when not searching). */
    val conversations: StateFlow<List<Conversation>?> =
        combine(all, prefs.archived, _showArchived) { list, archived, showArchived ->
            list?.filter { (it.threadId in archived) == showArchived }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** How many conversations are archived, for the menu entry. */
    val archivedCount: StateFlow<Int> =
        combine(all, prefs.archived) { list, archived -> list.orEmpty().count { it.threadId in archived } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    fun setShowArchived(show: Boolean) { _showArchived.value = show }

    fun setArchived(threadId: Long, archived: Boolean) = prefs.setArchived(threadId, archived)

    fun setQuery(text: String) { _query.value = text }

    fun onPermissionsChanged(granted: Boolean) {
        permissionsGranted.value = granted
    }

    /** Contact names may change once the contacts permission is granted. */
    fun onContactsPermissionGranted() {
        repo.contacts.clear()
    }

    fun deleteThread(threadId: Long) {
        viewModelScope.launch { repo.deleteThread(threadId) }
    }
}
