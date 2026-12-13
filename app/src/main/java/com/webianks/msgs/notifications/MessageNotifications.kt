package com.webianks.msgs.notifications

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import androidx.core.app.RemoteInput
import com.webianks.msgs.R
import com.webianks.msgs.data.SmsRepository
import com.webianks.msgs.receivers.CopyCodeReceiver
import com.webianks.msgs.receivers.MarkReadReceiver
import com.webianks.msgs.sms.OtpDetector
import com.webianks.msgs.receivers.ReplyReceiver
import com.webianks.msgs.ui.ConversationActivity

object MessageNotifications {

    private const val CHANNEL_ID = "incoming_messages"
    const val EXTRA_THREAD_ID = "thread_id"
    const val EXTRA_ADDRESS = "address"
    const val KEY_REPLY = "reply_text"

    fun createChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID, context.getString(R.string.channel_messages), NotificationManager.IMPORTANCE_HIGH,
        ).apply { description = context.getString(R.string.channel_messages_description) }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /** Shows (or updates) the notification for a conversation with its recent unread messages. */
    @SuppressLint("MissingPermission") // checked with areNotificationsEnabled()
    fun showIncoming(context: Context, threadId: Long, address: String, body: String) {
        // Before Android 13 there is no runtime permission; this also respects the user's app setting.
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return
        val name = SmsRepository.get(context).contacts.nameFor(address)
        val id = threadId.toInt()

        val sender = Person.Builder().setName(name).setKey(address).build()
        val me = Person.Builder().setName(context.getString(R.string.you)).build()
        val style = existingStyle(context, id) ?: NotificationCompat.MessagingStyle(me)
        style.addMessage(body, System.currentTimeMillis(), sender)

        val open = PendingIntent.getActivity(
            context, id,
            ConversationActivity.intent(context, threadId, address)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val markRead = PendingIntent.getBroadcast(
            context, id,
            Intent(context, MarkReadReceiver::class.java).putExtra(EXTRA_THREAD_ID, threadId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        // RemoteInput fills in the typed text, so this PendingIntent has to be mutable.
        val reply = PendingIntent.getBroadcast(
            context, id,
            Intent(context, ReplyReceiver::class.java)
                .putExtra(EXTRA_THREAD_ID, threadId)
                .putExtra(EXTRA_ADDRESS, address),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
        )
        val replyAction = NotificationCompat.Action.Builder(
            R.drawable.ic_notification, context.getString(R.string.action_reply), reply,
        )
            .addRemoteInput(RemoteInput.Builder(KEY_REPLY).setLabel(context.getString(R.string.write_message)).build())
            .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_REPLY)
            .setShowsUserInterface(false)
            .build()
        val markReadAction = NotificationCompat.Action.Builder(
            R.drawable.ic_notification, context.getString(R.string.action_mark_read), markRead,
        )
            .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_MARK_AS_READ)
            .setShowsUserInterface(false)
            .build()

        val code = OtpDetector.find(body)
        val copyAction = code?.let {
            val copy = PendingIntent.getBroadcast(
                context, id,
                Intent(context, CopyCodeReceiver::class.java)
                    .putExtra(CopyCodeReceiver.EXTRA_CODE, it)
                    .putExtra(EXTRA_THREAD_ID, threadId),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            NotificationCompat.Action.Builder(
                R.drawable.ic_notification, context.getString(R.string.action_copy_code, it), copy,
            ).setShowsUserInterface(false).build()
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setStyle(style)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setOnlyAlertOnce(false)
            .setContentIntent(open)
            .apply { if (copyAction != null) addAction(copyAction) }
            .addAction(replyAction)
            .addAction(markReadAction)
            .build()
        NotificationManagerCompat.from(context).notify(id, notification)
    }

    fun cancel(context: Context, threadId: Long) {
        NotificationManagerCompat.from(context).cancel(threadId.toInt())
    }

    private fun existingStyle(context: Context, id: Int): NotificationCompat.MessagingStyle? {
        val active = context.getSystemService(NotificationManager::class.java).activeNotifications
            .firstOrNull { it.id == id }?.notification ?: return null
        return NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(active)
    }
}
