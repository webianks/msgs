package com.webianks.msgs.receivers

import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PersistableBundle
import android.widget.Toast
import com.webianks.msgs.R
import com.webianks.msgs.notifications.MessageNotifications

/** "Copy code" notification action: puts the one-time code on the clipboard. */
class CopyCodeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val code = intent.getStringExtra(EXTRA_CODE) ?: return
        copyCode(context, code)
        Toast.makeText(context, context.getString(R.string.code_copied, code), Toast.LENGTH_SHORT).show()
        val threadId = intent.getLongExtra(MessageNotifications.EXTRA_THREAD_ID, -1)
        if (threadId >= 0) MessageNotifications.cancel(context, threadId)
    }

    companion object {
        const val EXTRA_CODE = "code"

        /** Copies [code], flagged as sensitive so the system doesn't show it in the clipboard preview. */
        fun copyCode(context: Context, code: String) {
            val clip = ClipData.newPlainText("code", code).apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    description.extras = PersistableBundle().apply {
                        putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
                    }
                }
            }
            context.getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)
        }
    }
}
