package com.webianks.msgs.ui

import android.os.Bundle
import android.view.MenuItem
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.google.android.material.snackbar.Snackbar
import com.webianks.msgs.R
import com.webianks.msgs.backup.SmsBackup
import com.webianks.msgs.databinding.ActivityBackupBinding
import com.webianks.msgs.sms.DefaultSmsApp
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BackupActivity : AppCompatActivity() {

    private lateinit var binding: ActivityBackupBinding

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
        binding = ActivityBackupBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.appBar.padForSystemBars(top = true)
        binding.content.padForSystemBars(bottom = true)

        binding.exportButton.setOnClickListener {
            val stamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            createFile.launch("msgs-backup-$stamp.json")
        }
        binding.importButton.setOnClickListener {
            if (DefaultSmsApp.isDefault(this)) openFile.launch(arrayOf("application/json", "text/plain", "*/*"))
            else Snackbar.make(binding.root, R.string.needs_default_app, Snackbar.LENGTH_LONG).show()
        }
    }

    private fun runTask(block: suspend () -> String) {
        binding.progress.isVisible = true
        binding.exportButton.isEnabled = false
        binding.importButton.isEnabled = false
        lifecycleScope.launch {
            val message = runCatching { block() }.getOrElse { getString(R.string.backup_failed, it.message ?: "") }
            binding.progress.isVisible = false
            binding.exportButton.isEnabled = true
            binding.importButton.isEnabled = true
            Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG).show()
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean =
        if (item.itemId == android.R.id.home) true.also { finish() } else super.onOptionsItemSelected(item)
}
