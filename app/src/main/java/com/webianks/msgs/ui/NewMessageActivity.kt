package com.webianks.msgs.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.lifecycleScope
import com.webianks.msgs.R
import com.webianks.msgs.sms.SmsSender
import com.webianks.msgs.ui.theme.MsgsTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Compose a message to a new number. Also handles sms:/smsto: links and "share as text" from other apps.
 */
class NewMessageActivity : ComponentActivity() {

    private var recipient by mutableStateOf("")

    private val pickPhone = registerForActivityResult(PickPhoneNumber()) { uri ->
        uri ?: return@registerForActivityResult
        lifecycleScope.launch {
            val number = withContext(Dispatchers.IO) {
                contentResolver.query(
                    uri, arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER), null, null, null,
                )?.use { if (it.moveToFirst()) it.getString(0) else null }
            }
            if (number != null) recipient = number
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val data: Uri? = intent.data
        val initialRecipient = if (data != null && data.scheme in setOf("sms", "smsto", "mms", "mmsto")) {
            data.schemeSpecificPart.substringBefore('?')
        } else ""
        val initialText = intent.getStringExtra("sms_body") ?: intent.getStringExtra(Intent.EXTRA_TEXT) ?: ""
        recipient = savedInstanceState?.getString(STATE_RECIPIENT) ?: initialRecipient

        setContent {
            MsgsTheme {
                var message by rememberSaveable { mutableStateOf(initialText) }
                var recipientError by remember { mutableStateOf(false) }
                var messageError by remember { mutableStateOf(false) }
                var sending by remember { mutableStateOf(false) }
                val snackbar = remember { SnackbarHostState() }
                val scope = rememberCoroutineScope()
                val failed = stringResource(R.string.message_failed)

                NewMessageScreen(
                    recipient = recipient,
                    message = message,
                    recipientError = recipientError,
                    messageError = messageError,
                    sending = sending,
                    snackbar = snackbar,
                    onRecipientChange = { recipient = it; recipientError = false },
                    onMessageChange = { message = it; messageError = false },
                    onPickContact = { pickPhone.launch(Unit) },
                    onBack = ::finish,
                    onSend = {
                        val number = recipient.trim()
                        val text = message.trim()
                        recipientError = number.isEmpty()
                        messageError = text.isEmpty()
                        if (!recipientError && !messageError) {
                            sending = true
                            scope.launch {
                                when (val result = SmsSender.send(this@NewMessageActivity, number, text)) {
                                    is SmsSender.Result.Sent -> {
                                        startActivity(ConversationActivity.intent(this@NewMessageActivity, result.threadId, number))
                                        finish()
                                    }
                                    is SmsSender.Result.Error -> {
                                        sending = false
                                        snackbar.showSnackbar(failed)
                                    }
                                }
                            }
                        }
                    },
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_RECIPIENT, recipient)
    }

    /** Opens the contacts app's phone-number picker. Needs no contacts permission. */
    private class PickPhoneNumber : ActivityResultContract<Unit, Uri?>() {
        override fun createIntent(context: Context, input: Unit) =
            Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)

        override fun parseResult(resultCode: Int, intent: Intent?): Uri? =
            if (resultCode == RESULT_OK) intent?.data else null
    }

    private companion object {
        const val STATE_RECIPIENT = "recipient"
    }
}
