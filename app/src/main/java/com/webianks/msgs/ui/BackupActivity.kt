package com.webianks.msgs.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.webianks.msgs.R
import com.webianks.msgs.backup.SmsBackup
import com.webianks.msgs.sms.DefaultSmsApp
import com.webianks.msgs.ui.theme.MsgsTheme
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BackupActivity : ComponentActivity() {

    private val snackbar = SnackbarHostState()
    private var working by mutableStateOf(false)

    private val createFile = registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri ?: return@registerForActivityResult
        runTask { SmsBackup.export(this, uri).let { resources.getQuantityString(R.plurals.export_done, it, it) } }
    }

    private val openFile = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri ?: return@registerForActivityResult
        runTask { SmsBackup.restore(this, uri).let { resources.getQuantityString(R.plurals.import_done, it, it) } }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            MsgsTheme {
                BackupScreen(
                    working = working,
                    snackbar = snackbar,
                    onBack = ::finish,
                    onExport = {
                        val stamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                        createFile.launch("msgs-backup-$stamp.json")
                    },
                    onImport = {
                        if (DefaultSmsApp.isDefault(this)) openFile.launch(arrayOf("application/json", "text/plain", "*/*"))
                        else lifecycleScope.launch { snackbar.showSnackbar(getString(R.string.needs_default_app)) }
                    },
                )
            }
        }
    }

    private fun runTask(block: suspend () -> String) {
        working = true
        lifecycleScope.launch {
            val message = runCatching { block() }.getOrElse { getString(R.string.backup_failed, it.message ?: "") }
            working = false
            snackbar.showSnackbar(message)
        }
    }
}
