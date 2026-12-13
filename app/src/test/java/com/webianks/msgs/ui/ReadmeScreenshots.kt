package com.webianks.msgs.ui

import android.provider.Telephony
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.webianks.msgs.data.Conversation
import com.webianks.msgs.data.Message
import com.webianks.msgs.ui.theme.MsgsTheme
import org.junit.Rule
import org.junit.Test
import java.util.concurrent.TimeUnit

/**
 * README screenshots, rendered from the real screens with made-up demo data.
 * Record with `./gradlew :app:recordPaparazziDebug`; images land in app/src/test/snapshots/images.
 */
class ReadmeScreenshots {

    @get:Rule val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_6, useDeviceResolution = true)

    @Test fun inbox() = shot { InboxScreen() }

    @Test fun inboxDark() = shot(dark = true) { InboxScreen() }

    @Test fun swipeToArchive() = shot { InboxScreen(swipe = mapOf(1L to 0.38f)) }

    @Test fun swipeToDelete() = shot { InboxScreen(swipe = mapOf(3L to -0.38f)) }

    @Test fun archived() = shot { InboxScreen(archived = true) }

    @Test fun chatWithCode() = shot { Chat(otpChat, "Acme Bank") }

    @Test fun chatComposer() = shot { Chat(friendChat, "Maya", draft = "Race you to the top! 🚀") }

    @Test fun chatDark() = shot(dark = true) { Chat(friendChat, "Maya") }

    @Test fun newMessage() = shot {
        NewMessageScreen(
            recipient = "+1 555 0101",
            message = "Movie night at mine on Friday? \uD83C\uDF7F I'll get the snacks.",
            recipientError = false,
            messageError = false,
            sending = false,
            snackbar = remember { SnackbarHostState() },
            onRecipientChange = {}, onMessageChange = {}, onPickContact = {}, onSend = {}, onBack = {},
        )
    }

    private fun shot(dark: Boolean = false, content: @Composable () -> Unit) =
        paparazzi.snapshot { MsgsTheme(darkTheme = dark, dynamicColor = false) { content() } }

    @Composable
    private fun InboxScreen(
        swipe: Map<Long, Float> = emptyMap(),
        archived: Boolean = false,
    ) {
        CompositionLocalProvider(LocalSwipePreview provides swipe) {
            ConversationListScreen(
                state = ListScreenState(
                    conversations = if (archived) archivedConversations else conversations,
                    query = "",
                    isDefaultSmsApp = true,
                    hasSmsPermission = true,
                    showArchived = archived,
                    archivedCount = archivedConversations.size,
                ),
                actions = ListScreenActions({}, {}, { true }, { _, _ -> }, {}, {}, {}, {}, {}, {}, {}),
                snackbar = remember { SnackbarHostState() },
            )
        }
    }

    @Composable
    private fun Chat(messages: List<Message>, title: String, draft: String = "") {
        ConversationScreen(
            title = title,
            messages = messages,
            snackbar = remember { SnackbarHostState() },
            canModify = true,
            onBack = {}, onCall = {}, onSend = {}, onDeleteMessage = {}, onDeleteConversation = {}, onNeedsDefault = {},
            draft = remember { TextFieldState(draft) },
        )
    }

    private val now = System.currentTimeMillis()
    private fun ago(minutes: Long) = now - TimeUnit.MINUTES.toMillis(minutes)

    private val conversations = listOf(
        Conversation(1, "+15550101", "Race you to the top! 🚀", ago(2), 2, false, "Maya"),
        Conversation(2, "ACMEBK", "482913 is your Acme Bank verification code.", ago(9), 1, false, "Acme Bank"),
        Conversation(3, "+15550102", "Pizza at 8? I'm buying 🍕", ago(41), 0, true, "Leo Fischer"),
        Conversation(4, "+15550103", "The plants survived the weekend 🌱", ago(130), 0, false, "Priya"),
        Conversation(5, "+15550104", "Landed! See you at arrivals", ago(60 * 26), 0, false, "Mom"),
        Conversation(6, "+15550105", "Your parcel is out for delivery", ago(60 * 30), 0, false, "+1 555 0105"),
        Conversation(7, "+15550106", "Thanks for the book recommendation!", ago(60 * 50), 0, true, "Sam Okafor"),
        Conversation(8, "+15550107", "Game night moved to Friday", ago(60 * 75), 0, false, "Board Game Club"),
        Conversation(9, "+15550108", "Can you send me the photos?", ago(60 * 100), 0, false, "Alex"),
    )

    private val archivedConversations = listOf(
        Conversation(20, "+15550120", "See you at the reunion! \uD83C\uDF89", ago(60 * 24 * 9), 0, false, "Class of 2016"),
        Conversation(21, "+15550121", "Your table for 4 is confirmed", ago(60 * 24 * 14), 0, false, "Bistro Lumen"),
        Conversation(22, "+15550122", "Happy birthday! \uD83C\uDF82", ago(60 * 24 * 30), 0, true, "Jordan"),
    )

    private fun msg(id: Long, body: String, minutesAgo: Long, incoming: Boolean) = Message(
        id = id, threadId = 1, address = "+15550101", body = body, date = ago(minutesAgo),
        type = if (incoming) Telephony.Sms.MESSAGE_TYPE_INBOX else Telephony.Sms.MESSAGE_TYPE_SENT,
        read = true,
    )

    // Newest first, like the provider returns them.
    private val friendChat = listOf(
        msg(10, "Bring snacks, it's a long climb", 2, incoming = true),
        msg(9, "Climbing gym tomorrow? 🧗", 3, incoming = true),
        msg(8, "Deal. Meet at the trailhead at 9?", 6, incoming = false),
        msg(7, "Only if we stop for coffee on the way ☕", 7, incoming = false),
        msg(6, "Let's go hiking this weekend!", 15, incoming = true),
        msg(5, "That was such a good movie", 60 * 26, incoming = false),
        msg(4, "Right?! The ending 🤯", 60 * 26 + 2, incoming = true),
        msg(3, "Popcorn is on me next time", 60 * 26 + 3, incoming = false),
    )

    private val otpChat = listOf(
        msg(23, "482913 is your Acme Bank verification code. It expires in 10 minutes. Don't share it with anyone.", 9, incoming = true),
        msg(22, "Your Acme Bank card ending 4821 was used for \$12.40 at Corner Café.", 60 * 5, incoming = true),
        msg(21, "Use OTP 731 604 to confirm your new device.", 60 * 30, incoming = true),
    ).map { it.copy(address = "ACMEBK") }
}
