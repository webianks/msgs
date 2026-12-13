package com.webianks.msgs.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.webianks.msgs.R
import com.webianks.msgs.data.Message
import com.webianks.msgs.databinding.ActivityConversationBinding
import com.webianks.msgs.sms.DefaultSmsApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ConversationActivity : AppCompatActivity() {

    private lateinit var binding: ActivityConversationBinding
    private val viewModel: ConversationViewModel by viewModels()
    private val adapter = MessageAdapter(::showMessageActions)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        binding = ActivityConversationBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = viewModel.address

        binding.appBar.padForSystemBars(top = true)
        binding.composer.padForSystemBars(bottom = true, ime = true)
        binding.list.adapter = adapter

        lifecycleScope.launch {
            val name = withContext(Dispatchers.IO) { viewModel.title() }
            supportActionBar?.title = name
        }

        binding.input.doAfterTextChanged { binding.send.isEnabled = !it.isNullOrBlank() }
        binding.send.isEnabled = false
        binding.send.setOnClickListener {
            val text = binding.input.text?.toString().orEmpty().trim()
            if (text.isNotEmpty()) {
                viewModel.send(text)
                binding.input.text = null
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.messages.collect { list ->
                        val items = list.orEmpty()
                        val atBottom = !binding.list.canScrollVertically(1)
                        adapter.submitList(items) {
                            if (atBottom && items.isNotEmpty()) binding.list.scrollToPosition(items.lastIndex)
                        }
                    }
                }
                launch {
                    viewModel.errors.collect {
                        Toast.makeText(this@ConversationActivity, R.string.message_failed, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
        viewModel.onOpened()
    }

    private fun showMessageActions(message: Message) {
        val actions = arrayOf(getString(R.string.copy_text), getString(R.string.delete))
        MaterialAlertDialogBuilder(this)
            .setItems(actions) { _, which ->
                when (which) {
                    0 -> copy(message.body)
                    1 -> if (DefaultSmsApp.isDefault(this)) viewModel.delete(message)
                    else Toast.makeText(this, R.string.needs_default_app, Toast.LENGTH_LONG).show()
                }
            }
            .show()
    }

    private fun copy(text: String) {
        getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("message", text))
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.conversation, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean = when (item.itemId) {
        android.R.id.home -> true.also { finish() }
        R.id.action_call -> true.also {
            startActivity(Intent(Intent.ACTION_DIAL, android.net.Uri.fromParts("tel", viewModel.address, null)))
        }
        R.id.action_delete_thread -> true.also {
            if (!DefaultSmsApp.isDefault(this)) {
                Toast.makeText(this, R.string.needs_default_app, Toast.LENGTH_LONG).show()
            } else {
                MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.delete_conversation_title)
                    .setMessage(getString(R.string.delete_conversation_message, supportActionBar?.title ?: ""))
                    .setPositiveButton(R.string.delete) { _, _ -> viewModel.deleteThread { finish() } }
                    .setNegativeButton(android.R.string.cancel, null)
                    .show()
            }
        }
        else -> super.onOptionsItemSelected(item)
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
