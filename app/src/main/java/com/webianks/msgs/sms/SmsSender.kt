package com.webianks.msgs.sms

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Telephony
import android.telephony.SmsManager
import com.webianks.msgs.data.SmsRepository
import com.webianks.msgs.receivers.SmsStatusReceiver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Sends text messages. When this app is the default SMS app it must record outgoing messages
 * itself, so the message is written to the outbox first and moved to sent/failed by [SmsStatusReceiver].
 */
object SmsSender {

    sealed interface Result {
        data class Sent(val threadId: Long) : Result
        data class Error(val reason: Throwable) : Result
    }

    suspend fun send(context: Context, address: String, body: String): Result = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        val repo = SmsRepository.get(app)
        try {
            val smsManager = app.getSystemService(SmsManager::class.java)
                ?: return@withContext Result.Error(IllegalStateException("No SMS service on this device"))
            val messageUri: Uri? = if (DefaultSmsApp.isDefault(app)) repo.insertOutgoing(address, body) else null
            val parts = smsManager.divideMessage(body)
            val sentIntents = ArrayList<PendingIntent>(parts.size)
            val deliveredIntents = ArrayList<PendingIntent>(parts.size)
            parts.indices.forEach { index ->
                val isLast = index == parts.lastIndex
                sentIntents += statusIntent(app, SmsStatusReceiver.ACTION_SENT, messageUri, isLast, index)
                deliveredIntents += statusIntent(app, SmsStatusReceiver.ACTION_DELIVERED, messageUri, isLast, index)
            }
            if (parts.size == 1) {
                smsManager.sendTextMessage(address, null, body, sentIntents[0], deliveredIntents[0])
            } else {
                smsManager.sendMultipartTextMessage(address, null, parts, sentIntents, deliveredIntents)
            }
            Result.Sent(repo.threadIdFor(address))
        } catch (e: Exception) {
            Result.Error(e)
        }
    }

    private fun statusIntent(
        context: Context, action: String, messageUri: Uri?, isLastPart: Boolean, index: Int,
    ): PendingIntent {
        val intent = Intent(context, SmsStatusReceiver::class.java)
            .setAction(action)
            .setData(messageUri)
            .putExtra(SmsStatusReceiver.EXTRA_LAST_PART, isLastPart)
        val requestCode = (messageUri?.lastPathSegment?.toIntOrNull() ?: 0) * 100 + index
        return PendingIntent.getBroadcast(
            context, requestCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    /** Message type to store for a send result code from SmsManager. */
    fun typeForResult(resultCode: Int): Int =
        if (resultCode == android.app.Activity.RESULT_OK) Telephony.Sms.MESSAGE_TYPE_SENT
        else Telephony.Sms.MESSAGE_TYPE_FAILED
}
