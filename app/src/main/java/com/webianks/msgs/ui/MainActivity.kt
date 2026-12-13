package com.webianks.msgs.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.webianks.msgs.R
import com.webianks.msgs.data.Conversation
import com.webianks.msgs.databinding.ActivityMainBinding
import com.webianks.msgs.sms.DefaultSmsApp
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: ConversationListViewModel by viewModels()
    private val adapter = ConversationAdapter(::openConversation, ::confirmDelete)

    private val requestRole = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        refreshState()
    }

    private val requestPermissions =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { refreshState() }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)

        binding.appBar.padForSystemBars(top = true)
        binding.list.padForSystemBars(bottom = true)
        binding.fab.padForSystemBarsAsMargin()
        binding.list.adapter = adapter

        binding.fab.setOnClickListener { startActivity(Intent(this, NewMessageActivity::class.java)) }
        binding.defaultBannerButton.setOnClickListener { askForDefaultRole() }
        binding.permissionButton.setOnClickListener { askForPermissions() }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.conversations.collect { list ->
                    binding.progress.isVisible = list == null && hasReadSms()
                    adapter.submitList(list.orEmpty())
                    binding.empty.isVisible = list != null && list.isEmpty() && hasReadSms()
                }
            }
        }

        if (savedInstanceState == null) {
            if (!DefaultSmsApp.isDefault(this)) askForDefaultRole() else askForPermissions()
        }
    }

    override fun onResume() {
        super.onResume()
        refreshState()
    }

    private fun refreshState() {
        val readSms = hasReadSms()
        viewModel.onPermissionsChanged(readSms)
        binding.defaultBanner.isVisible = !DefaultSmsApp.isDefault(this)
        binding.permissionGroup.isVisible = !readSms
    }

    private fun hasReadSms() =
        ContextCompat.checkSelfPermission(this, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED

    private fun askForDefaultRole() {
        val intent = DefaultSmsApp.requestIntent(this)
        if (intent != null) requestRole.launch(intent) else askForPermissions()
    }

    private fun askForPermissions() {
        val wanted = buildList {
            add(Manifest.permission.READ_SMS)
            add(Manifest.permission.SEND_SMS)
            add(Manifest.permission.RECEIVE_SMS)
            add(Manifest.permission.READ_CONTACTS)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
        }.filter { ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED }
        if (wanted.isNotEmpty()) requestPermissions.launch(wanted.toTypedArray())
    }

    private fun openConversation(c: Conversation) {
        startActivity(ConversationActivity.intent(this, c.threadId, c.address))
    }

    private fun confirmDelete(c: Conversation) {
        if (!DefaultSmsApp.isDefault(this)) {
            showNeedsDefault()
            return
        }
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.delete_conversation_title)
            .setMessage(getString(R.string.delete_conversation_message, c.displayName))
            .setPositiveButton(R.string.delete) { _, _ -> viewModel.deleteThread(c.threadId) }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showNeedsDefault() {
        MaterialAlertDialogBuilder(this)
            .setMessage(R.string.needs_default_app)
            .setPositiveButton(R.string.set_default) { _, _ -> askForDefaultRole() }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main, menu)
        val searchView = menu.findItem(R.id.action_search).actionView as SearchView
        searchView.queryHint = getString(R.string.search_hint)
        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String) = true.also { viewModel.setQuery(query) }
            override fun onQueryTextChange(newText: String) = true.also { viewModel.setQuery(newText) }
        })
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean = when (item.itemId) {
        R.id.action_backup -> true.also { startActivity(Intent(this, BackupActivity::class.java)) }
        else -> super.onOptionsItemSelected(item)
    }
}
