package com.webianks.msgs.receivers

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.webianks.msgs.R
import com.webianks.msgs.data.SmsRepository
import com.webianks.msgs.sms.SmsSender

/** Receives sent/delivered results for messages sent by [SmsSender]. Not exported. */
class SmsStatusReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val messageUri = intent.data
        when (intent.action) {
            ACTION_SENT -> {
                if (messageUri != null) {
                    // A failed part marks the whole message failed; the last part's success marks it sent.
                    val failed = resultCode != Activity.RESULT_OK
                    if (failed || intent.getBooleanExtra(EXTRA_LAST_PART, true)) {
                        val pending = goAsync()
                        Thread {
                            try {
                                SmsRepository.get(context).setType(messageUri, SmsSender.typeForResult(resultCode))
                            } finally {
                                pending.finish()
                            }
                        }.start()
                    }
                }
                if (resultCode != Activity.RESULT_OK) {
                    Toast.makeText(context, R.string.message_failed, Toast.LENGTH_SHORT).show()
                }
            }
            ACTION_DELIVERED -> Unit // Delivery reports are shown by the carrier on most networks.
        }
    }

    companion object {
        const val ACTION_SENT = "com.webianks.hatkemessenger.SMS_SENT"
        const val ACTION_DELIVERED = "com.webianks.hatkemessenger.SMS_DELIVERED"
        const val EXTRA_LAST_PART = "last_part"
    }
}
