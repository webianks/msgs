package com.webianks.msgs.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.webianks.msgs.data.SmsRepository
import com.webianks.msgs.notifications.MessageNotifications
import kotlinx.coroutines.runBlocking

/** Handles the "Mark as read" notification action. */
class MarkReadReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val threadId = intent.getLongExtra(MessageNotifications.EXTRA_THREAD_ID, -1)
        if (threadId < 0) return
        MessageNotifications.cancel(context, threadId)
        val pending = goAsync()
        Thread {
            try {
                runBlocking { SmsRepository.get(context).markThreadRead(threadId) }
            } finally {
                pending.finish()
            }
        }.start()
    }
}
