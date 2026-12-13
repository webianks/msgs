package com.webianks.msgs.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.webianks.msgs.R
import com.webianks.msgs.data.SmsRepository
import com.webianks.msgs.receivers.MarkReadReceiver
import com.webianks.msgs.ui.ConversationActivity

object MessageNotifications {

    private const val CHANNEL_ID = "incoming_messages"
    const val EXTRA_THREAD_ID = "thread_id"

    fun createChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID, context.getString(R.string.channel_messages), NotificationManager.IMPORTANCE_HIGH,
        ).apply { description = context.getString(R.string.channel_messages_description) }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    @SuppressLint("MissingPermission") // checked with areNotificationsEnabled()
    fun showIncoming(context: Context, threadId: Long, address: String, body: String) {
        // Before Android 13 there is no runtime permission; this also respects the user's app setting.
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return
        val name = SmsRepository.get(context).contacts.nameFor(address)

        val openIntent = ConversationActivity.intent(context, threadId, address)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val open = PendingIntent.getActivity(
            context, threadId.toInt(), openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val markRead = PendingIntent.getBroadcast(
            context, threadId.toInt(),
            Intent(context, MarkReadReceiver::class.java).putExtra(EXTRA_THREAD_ID, threadId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(name)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(open)
            .addAction(0, context.getString(R.string.action_mark_read), markRead)
            .build()
        NotificationManagerCompat.from(context).notify(threadId.toInt(), notification)
    }

    fun cancel(context: Context, threadId: Long) {
        NotificationManagerCompat.from(context).cancel(threadId.toInt())
    }
}
