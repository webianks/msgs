package com.webianks.msgs.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Android only offers the default SMS role to apps that declare an MMS (WAP_PUSH_DELIVER) receiver.
 * MMS download is not supported yet, so incoming MMS notifications are ignored.
 */
class MmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != "android.provider.Telephony.WAP_PUSH_DELIVER") return
        // Not handled yet.
    }
}
