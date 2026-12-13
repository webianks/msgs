package com.webianks.msgs.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.webianks.msgs.R
import com.webianks.msgs.sms.DefaultSmsApp
import com.webianks.msgs.ui.theme.MsgsTheme

class MainActivity : ComponentActivity() {

    private val viewModel: ConversationListViewModel by viewModels()
    private var isDefault by mutableStateOf(false)
    private var hasReadSms by mutableStateOf(false)

    private val requestRole = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        refreshState()
        askForPermissions()
    }

    private val requestPermissions =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
            if (granted[Manifest.permission.READ_CONTACTS] == true) viewModel.onContactsPermissionGranted()
            refreshState()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        refreshState()

        setContent {
            MsgsTheme {
                val conversations by viewModel.conversations.collectAsStateWithLifecycle()
                val query by viewModel.query.collectAsStateWithLifecycle()
                ConversationListScreen(
                    state = ListScreenState(conversations, query, isDefault, hasReadSms),
                    onQueryChange = viewModel::setQuery,
                    onOpen = { startActivity(ConversationActivity.intent(this, it.threadId, it.address)) },
                    onDelete = {
                        if (isDefault) viewModel.deleteThread(it.threadId)
                        else Toast.makeText(this, R.string.needs_default_app, Toast.LENGTH_LONG).show()
                    },
                    onNewMessage = { startActivity(Intent(this, NewMessageActivity::class.java)) },
                    onBackup = { startActivity(Intent(this, BackupActivity::class.java)) },
                    onSetDefault = ::askForDefaultRole,
                    onGrantPermission = ::askForPermissions,
                )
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
        isDefault = DefaultSmsApp.isDefault(this)
        hasReadSms = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_SMS) ==
            PackageManager.PERMISSION_GRANTED
        viewModel.onPermissionsChanged(hasReadSms)
    }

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
}
