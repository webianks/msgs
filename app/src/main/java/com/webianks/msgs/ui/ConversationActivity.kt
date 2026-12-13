package com.webianks.msgs.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.webianks.msgs.R
import com.webianks.msgs.receivers.CopyCodeReceiver
import androidx.compose.ui.platform.LocalContext
import com.webianks.msgs.sms.DefaultSmsApp
import com.webianks.msgs.ui.theme.MsgsTheme
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope

class ConversationActivity : ComponentActivity() {

    private val viewModel: ConversationViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        viewModel.onOpened()
        viewModel.refreshBlocked()

        setContent {
            MsgsTheme {
                val title by viewModel.title.collectAsStateWithLifecycle()
                val messages by viewModel.messages.collectAsStateWithLifecycle()
                val blocked by viewModel.blocked.collectAsStateWithLifecycle()
                val context = LocalContext.current
                val snackbar = remember { SnackbarHostState() }
                val scope = rememberCoroutineScope()
                val failed = stringResource(R.string.message_failed)
                val needsDefault = stringResource(R.string.needs_default_app)

                LaunchedEffect(Unit) { viewModel.errors.collect { snackbar.showSnackbar(failed) } }

                ConversationScreen(
                    title = title,
                    messages = messages,
                    snackbar = snackbar,
                    canModify = DefaultSmsApp.isDefault(this),
                    onBack = ::finish,
                    onCall = {
                        startActivity(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", viewModel.address, null)))
                    },
                    onSend = viewModel::send,
                    onDeleteMessage = viewModel::delete,
                    onDeleteConversation = { viewModel.deleteThread { finish() } },
                    onNeedsDefault = { scope.launch { snackbar.showSnackbar(needsDefault) } },
                    blocked = blocked,
                    onSetBlocked = { block ->
                        viewModel.setBlocked(block) { ok ->
                            val text = when {
                                !ok -> getString(R.string.block_failed)
                                block -> getString(R.string.blocked_snackbar, title)
                                else -> getString(R.string.unblocked_snackbar, title)
                            }
                            scope.launch { snackbar.showSnackbar(text) }
                        }
                    },
                    onCopyCode = { code -> CopyCodeReceiver.copyCode(context, code) },
                )
            }
        }
    }

    companion object {
        const val EXTRA_THREAD_ID = "thread_id"
        const val EXTRA_ADDRESS = "address"

        fun intent(context: Context, threadId: Long, address: String): Intent =
            Intent(context, ConversationActivity::class.java)
                .putExtra(EXTRA_THREAD_ID, threadId)
                .putExtra(EXTRA_ADDRESS, address)
    }
}
