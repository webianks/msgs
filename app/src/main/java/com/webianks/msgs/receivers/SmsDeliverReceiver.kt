package com.webianks.msgs.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.webianks.msgs.data.ConversationPrefs
import com.webianks.msgs.data.SmsRepository
import com.webianks.msgs.notifications.MessageNotifications

/**
 * Receives incoming SMS while this app is the default SMS app (SMS_DELIVER). The default app is
 * responsible for writing the message to the provider and notifying the user.
 */
class SmsDeliverReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_DELIVER_ACTION) return
        val parts = Telephony.Sms.Intents.getMessagesFromIntent(intent)?.filterNotNull().orEmpty()
        if (parts.isEmpty()) return

        val pending = goAsync()
        Thread {
            try {
                val repo = SmsRepository.get(context)
                // A long message arrives as several PDUs from the same sender; join them back together.
                parts.groupBy { it.displayOriginatingAddress.orEmpty() }.forEach { (address, pdus) ->
                    val body = pdus.joinToString(separator = "") { it.displayMessageBody.orEmpty() }
                    val sentAt = pdus.first().timestampMillis
                    repo.insertIncoming(address, body, sentAt)
                    val threadId = repo.threadIdFor(address)
                    ConversationPrefs.get(context).unarchive(threadId)
                    MessageNotifications.showIncoming(context, threadId, address, body)
                }
            } finally {
                pending.finish()
            }
        }.start()
    }
}
