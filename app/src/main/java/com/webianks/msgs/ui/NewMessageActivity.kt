package com.webianks.msgs.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.view.MenuItem
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContract
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.webianks.msgs.R
import com.webianks.msgs.databinding.ActivityNewMessageBinding
import com.webianks.msgs.sms.SmsSender
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Compose a message to a new number. Also handles sms:/smsto: links and "share as text" from other apps.
 */
class NewMessageActivity : AppCompatActivity() {

    private lateinit var binding: ActivityNewMessageBinding

    private val pickPhone = registerForActivityResult(PickPhoneNumber()) { uri ->
        uri ?: return@registerForActivityResult
        lifecycleScope.launch {
            val number = withContext(Dispatchers.IO) {
                contentResolver.query(
                    uri, arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER), null, null, null,
                )?.use { if (it.moveToFirst()) it.getString(0) else null }
            }
            if (number != null) binding.recipient.setText(number)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        binding = ActivityNewMessageBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.appBar.padForSystemBars(top = true)
        binding.content.padForSystemBars(bottom = true, ime = true)

        binding.recipientLayout.setEndIconOnClickListener { pickPhone.launch(Unit) }
        binding.send.setOnClickListener { send() }

        if (savedInstanceState == null) prefillFrom(intent)
    }

    private fun prefillFrom(intent: Intent) {
        val data: Uri? = intent.data
        if (data != null && data.scheme in setOf("sms", "smsto", "mms", "mmsto")) {
            binding.recipient.setText(data.schemeSpecificPart.substringBefore('?'))
        }
        val text = intent.getStringExtra("sms_body") ?: intent.getStringExtra(Intent.EXTRA_TEXT)
        if (text != null) binding.message.setText(text)
        if (binding.recipient.text.isNullOrBlank()) binding.recipient.requestFocus() else binding.message.requestFocus()
    }

    private fun send() {
        val number = binding.recipient.text?.toString().orEmpty().trim()
        val text = binding.message.text?.toString().orEmpty().trim()
        binding.recipientLayout.error = if (number.isEmpty()) getString(R.string.please_write_number) else null
        binding.messageLayout.error = if (text.isEmpty()) getString(R.string.please_write_message) else null
        if (number.isEmpty() || text.isEmpty()) return

        binding.send.isEnabled = false
        lifecycleScope.launch {
            when (val result = SmsSender.send(this@NewMessageActivity, number, text)) {
                is SmsSender.Result.Sent -> {
                    startActivity(ConversationActivity.intent(this@NewMessageActivity, result.threadId, number))
                    finish()
                }
                is SmsSender.Result.Error -> {
                    binding.send.isEnabled = true
                    Toast.makeText(this@NewMessageActivity, R.string.message_failed, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean =
        if (item.itemId == android.R.id.home) true.also { finish() } else super.onOptionsItemSelected(item)

    /** Opens the contacts app's phone-number picker. Needs no contacts permission. */
    private class PickPhoneNumber : ActivityResultContract<Unit, Uri?>() {
        override fun createIntent(context: android.content.Context, input: Unit) =
            Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)

        override fun parseResult(resultCode: Int, intent: Intent?): Uri? =
            if (resultCode == RESULT_OK) intent?.data else null
    }
}
