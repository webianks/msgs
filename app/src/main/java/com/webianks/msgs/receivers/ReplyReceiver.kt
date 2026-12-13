package com.webianks.msgs.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.RemoteInput
import com.webianks.msgs.data.SmsRepository
import com.webianks.msgs.notifications.MessageNotifications
import com.webianks.msgs.sms.SmsSender
import kotlinx.coroutines.runBlocking

/** Sends the reply typed into a message notification. */
class ReplyReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val threadId = intent.getLongExtra(MessageNotifications.EXTRA_THREAD_ID, -1)
        val address = intent.getStringExtra(MessageNotifications.EXTRA_ADDRESS) ?: return
        val text = RemoteInput.getResultsFromIntent(intent)
            ?.getCharSequence(MessageNotifications.KEY_REPLY)?.toString()?.trim()
        if (threadId < 0 || text.isNullOrEmpty()) return

        val pending = goAsync()
        Thread {
            try {
                runBlocking {
                    SmsSender.send(context, address, text)
                    SmsRepository.get(context).markThreadRead(threadId)
                }
                MessageNotifications.cancel(context, threadId)
            } finally {
                pending.finish()
            }
        }.start()
    }
}
