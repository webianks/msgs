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
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.webianks.msgs.sms.Blocking
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
                val showArchived by viewModel.showArchived.collectAsStateWithLifecycle()
                val archivedCount by viewModel.archivedCount.collectAsStateWithLifecycle()
                val snackbar = remember { SnackbarHostState() }
                val scope = rememberCoroutineScope()
                ConversationListScreen(
                    state = ListScreenState(conversations, query, isDefault, hasReadSms, showArchived, archivedCount),
                    snackbar = snackbar,
                    actions = remember {
                        ListScreenActions(
                            onQueryChange = viewModel::setQuery,
                            onOpen = { startActivity(ConversationActivity.intent(this, it.threadId, it.address)) },
                            onDelete = {
                                if (isDefault) {
                                    viewModel.deleteThread(it.threadId)
                                    true
                                } else {
                                    Toast.makeText(this, R.string.needs_default_app, Toast.LENGTH_LONG).show()
                                    false
                                }
                            },
                            onArchive = { c, archived -> viewModel.setArchived(c.threadId, archived) },
                            onShowArchived = viewModel::setShowArchived,
                            onBlock = { c ->
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) { Blocking.block(this@MainActivity, c.address) }
                                    snackbar.showSnackbar(
                                        if (ok) getString(R.string.blocked_snackbar, c.displayName)
                                        else getString(R.string.block_failed),
                                    )
                                }
                            },
                            onBlockedNumbers = {
                                Blocking.manageIntent(this)?.let { runCatching { startActivity(it) } }
                            },
                            onNewMessage = { startActivity(Intent(this, NewMessageActivity::class.java)) },
                            onBackup = { startActivity(Intent(this, BackupActivity::class.java)) },
                            onSetDefault = ::askForDefaultRole,
                            onGrantPermission = ::askForPermissions,
                        )
                    },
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
