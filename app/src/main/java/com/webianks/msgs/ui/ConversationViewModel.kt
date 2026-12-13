package com.webianks.msgs.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.webianks.msgs.data.Message
import com.webianks.msgs.data.SmsRepository
import com.webianks.msgs.notifications.MessageNotifications
import com.webianks.msgs.sms.SmsSender
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import com.webianks.msgs.sms.Blocking
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ConversationViewModel(app: Application, state: SavedStateHandle) : AndroidViewModel(app) {

    private val repo = SmsRepository.get(app)
    val threadId: Long = state[ConversationActivity.EXTRA_THREAD_ID] ?: -1L
    val address: String = state[ConversationActivity.EXTRA_ADDRESS] ?: ""

    private val _errors = MutableSharedFlow<Throwable>(extraBufferCapacity = 1)
    val errors: SharedFlow<Throwable> = _errors

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val messages: StateFlow<List<Message>?> = repo.changes()
        .flatMapLatest { flow { emit(repo.messages(threadId)) } }
        .onEach { list ->
            // Opening the conversation reads everything in it.
            if (list.any { it.isIncoming && !it.read }) repo.markThreadRead(threadId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Contact name once looked up; the number until then. */
    val title: StateFlow<String> = flow { emit(repo.contacts.nameFor(address)) }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.Eagerly, address)

    private val _blocked = MutableStateFlow(false)
    /** Whether this number is on the phone's block list (only readable by the default SMS app). */
    val blocked: StateFlow<Boolean> = _blocked

    fun refreshBlocked() {
        viewModelScope.launch(Dispatchers.IO) { _blocked.value = Blocking.isBlocked(getApplication(), address) }
    }

    /** Blocks or unblocks the number; returns false when the block list can't be changed. */
    fun setBlocked(block: Boolean, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                if (block) Blocking.block(getApplication(), address) else Blocking.unblock(getApplication(), address)
            }
            if (ok) _blocked.value = block
            onResult(ok)
        }
    }

    fun onOpened() {
        MessageNotifications.cancel(getApplication(), threadId)
    }

    fun send(body: String) {
        viewModelScope.launch {
            val result = SmsSender.send(getApplication(), address, body)
            if (result is SmsSender.Result.Error) _errors.tryEmit(result.reason)
        }
    }

    fun delete(message: Message) {
        viewModelScope.launch { repo.deleteMessage(message.id) }
    }

    fun deleteThread(onDone: () -> Unit) {
        viewModelScope.launch {
            repo.deleteThread(threadId)
            onDone()
        }
    }
}
