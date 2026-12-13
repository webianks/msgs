package com.webianks.msgs.ui

import android.text.format.DateUtils
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import android.content.ClipData
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.webianks.msgs.R
import com.webianks.msgs.ui.theme.appBarColors
import com.webianks.msgs.data.Message
import com.webianks.msgs.ui.components.Avatar
import java.util.Calendar
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import com.webianks.msgs.sms.OtpDetector
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ConversationScreen(
    title: String,
    messages: List<Message>?, // null while loading
    snackbar: SnackbarHostState,
    canModify: Boolean,
    onBack: () -> Unit,
    onCall: () -> Unit,
    onSend: (String) -> Unit,
    onDeleteMessage: (Message) -> Unit,
    onDeleteConversation: () -> Unit,
    onNeedsDefault: () -> Unit,
    blocked: Boolean = false,
    onSetBlocked: (Boolean) -> Unit = {},
    onCopyCode: (String) -> Unit = {},
    draft: TextFieldState = rememberTextFieldState(),
) {
    var confirmBlock by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Message?>(null) }
    var confirmDeleteThread by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val items = remember(messages) { messages.orEmpty().toChatItems() }

    // Newest at the bottom: the list is reversed, so index 0 is the latest message.
    LaunchedEffect(items.size) { if (items.isNotEmpty()) listState.animateScrollToItem(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = appBarColors(),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(title, size = 36.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                },
                actions = {
                    IconButton(onClick = onCall) {
                        Icon(Icons.Outlined.Call, contentDescription = stringResource(R.string.call))
                    }
                    var open by remember { mutableStateOf(false) }
                    Box {
                        IconButton(onClick = { open = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.more_options))
                        }
                        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                            DropdownMenuItem(
                                text = {
                                    Text(stringResource(if (blocked) R.string.unblock_number else R.string.block_number, title))
                                },
                                leadingIcon = { Icon(Icons.Outlined.Block, null) },
                                onClick = {
                                    open = false
                                    when {
                                        !canModify -> onNeedsDefault()
                                        blocked -> onSetBlocked(false)
                                        else -> confirmBlock = true
                                    }
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.delete_conversation)) },
                                leadingIcon = { Icon(Icons.Outlined.Delete, null) },
                                onClick = {
                                    open = false
                                    if (canModify) confirmDeleteThread = true else onNeedsDefault()
                                },
                            )
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            Composer(
                state = draft,
                onSend = {
                    onSend(draft.text.toString().trim())
                    draft.clearText()
                },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            if (messages == null) {
                LoadingIndicator(Modifier.align(Alignment.Center))
            } else {
                LazyColumn(
                    state = listState,
                    reverseLayout = true,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(items, key = { it.key }) { item ->
                        when (item) {
                            is ChatItem.Day -> DayHeader(item.millis, Modifier.animateItem())
                            is ChatItem.Bubble -> MessageBubble(
                                item = item,
                                onLongClick = { selected = item.message },
                                onCopyCode = onCopyCode,
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }
                }
            }
        }
    }

    selected?.let { message ->
        MessageActionsSheet(
            onDismiss = { selected = null },
            message = message,
            onDelete = {
                selected = null
                if (canModify) onDeleteMessage(message) else onNeedsDefault()
            },
        )
    }

    if (confirmBlock) {
        BlockDialog(
            name = title,
            onConfirm = { confirmBlock = false; onSetBlocked(true) },
            onDismiss = { confirmBlock = false },
        )
    }

    if (confirmDeleteThread) {
        AlertDialog(
            onDismissRequest = { confirmDeleteThread = false },
            title = { Text(stringResource(R.string.delete_conversation_title)) },
            text = { Text(stringResource(R.string.delete_conversation_message, title)) },
            confirmButton = {
                TextButton(onClick = { confirmDeleteThread = false; onDeleteConversation() }) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteThread = false }) { Text(stringResource(android.R.string.cancel)) }
            },
        )
    }
}

/** Rows of the chat, newest first (the list is drawn bottom-up). */
private sealed interface ChatItem {
    val key: String

    data class Day(val millis: Long) : ChatItem {
        override val key = "day-$millis"
    }

    /** [joinsAbove]/[joinsBelow]: a neighbouring bubble from the same side within a few minutes. */
    data class Bubble(val message: Message, val joinsAbove: Boolean, val joinsBelow: Boolean) : ChatItem {
        override val key = "msg-${message.id}"
    }
}

private const val GROUP_WINDOW = 5 * DateUtils.MINUTE_IN_MILLIS

private fun List<Message>.toChatItems(): List<ChatItem> {
    val out = ArrayList<ChatItem>(size + 8)
    // this list is oldest first; build oldest first then reverse.
    forEachIndexed { i, m ->
        val prev = getOrNull(i - 1)
        val next = getOrNull(i + 1)
        if (prev == null || !sameDay(prev.date, m.date)) out += ChatItem.Day(startOfDay(m.date))
        val joinsAbove = prev != null && prev.isIncoming == m.isIncoming &&
            m.date - prev.date < GROUP_WINDOW && sameDay(prev.date, m.date)
        val joinsBelow = next != null && next.isIncoming == m.isIncoming &&
            next.date - m.date < GROUP_WINDOW && sameDay(next.date, m.date)
        out += ChatItem.Bubble(m, joinsAbove, joinsBelow)
    }
    return out.asReversed()
}

private fun startOfDay(millis: Long): Long = Calendar.getInstance().apply {
    timeInMillis = millis
    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
}.timeInMillis

private fun sameDay(a: Long, b: Long) = startOfDay(a) == startOfDay(b)

@Composable
private fun DayHeader(millis: Long, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val label = when {
        DateUtils.isToday(millis) -> stringResource(R.string.today)
        DateUtils.isToday(millis + DateUtils.DAY_IN_MILLIS) -> stringResource(R.string.yesterday)
        else -> DateUtils.formatDateTime(
            context, millis, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_WEEKDAY or DateUtils.FORMAT_ABBREV_ALL,
        )
    }
    Box(modifier.fillMaxWidth().padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageBubble(
    item: ChatItem.Bubble,
    onLongClick: () -> Unit,
    onCopyCode: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val m = item.message
    val code = remember(m.body) { if (m.isIncoming) OtpDetector.find(m.body) else null }
    val context = LocalContext.current
    val incoming = m.isIncoming
    val big = 24.dp
    val small = 6.dp
    // Expressive grouping: bubbles in a run share tight corners on the sender's side.
    val topStart by animateDpAsState(if (incoming && item.joinsAbove) small else big, label = "ts")
    val bottomStart by animateDpAsState(if (incoming && item.joinsBelow) small else big, label = "bs")
    val topEnd by animateDpAsState(if (!incoming && item.joinsAbove) small else big, label = "te")
    val bottomEnd by animateDpAsState(if (!incoming && item.joinsBelow) small else big, label = "be")
    val shape = RoundedCornerShape(topStart, topEnd, bottomEnd, bottomStart)

    val colors = MaterialTheme.colorScheme
    val container = when {
        m.isFailed -> colors.errorContainer
        incoming -> colors.surfaceContainerHighest
        else -> colors.primary
    }
    val content = when {
        m.isFailed -> colors.onErrorContainer
        incoming -> colors.onSurface
        else -> colors.onPrimary
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = if (item.joinsAbove) 2.dp else 8.dp),
        horizontalArrangement = if (incoming) Arrangement.Start else Arrangement.End,
    ) {
        Column(horizontalAlignment = if (incoming) Alignment.Start else Alignment.End) {
            Box(
                modifier = Modifier
                    .widthIn(max = 300.dp)
                    .background(container, shape)
                    .combinedClickable(onClick = {}, onLongClick = onLongClick)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Text(m.body, color = content, style = MaterialTheme.typography.bodyLarge)
            }
            if (code != null) CopyCodeChip(code, onCopyCode)
            AnimatedVisibility(!item.joinsBelow || m.isPending || m.isFailed) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    if (m.isFailed) {
                        Icon(
                            Icons.Outlined.ErrorOutline, null,
                            tint = colors.error, modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        when {
                            m.isFailed -> stringResource(R.string.status_failed)
                            m.isPending -> stringResource(R.string.status_sending)
                            else -> context.messageTime(m.date)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (m.isFailed) colors.error else colors.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** One-tap copy for a verification code found in an incoming message. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CopyCodeChip(code: String, onCopyCode: (String) -> Unit) {
    var copied by remember(code) { mutableStateOf(false) }
    val scale by animateFloatAsState(
        if (copied) 1.06f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "chipScale",
    )
    LaunchedEffect(copied) {
        if (copied) { delay(1_500); copied = false }
    }
    AssistChip(
        onClick = { onCopyCode(code); copied = true },
        label = {
            Text(
                if (copied) stringResource(R.string.code_copied, code) else stringResource(R.string.action_copy_code, code),
                style = MaterialTheme.typography.labelLarge,
            )
        },
        leadingIcon = {
            Icon(
                if (copied) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                contentDescription = null,
                modifier = Modifier.size(AssistChipDefaults.IconSize),
            )
        },
        shape = CircleShape,
        colors = AssistChipDefaults.assistChipColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            labelColor = MaterialTheme.colorScheme.onSecondaryContainer,
            leadingIconContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
        border = null,
        modifier = Modifier.padding(top = 4.dp).graphicsLayer { scaleX = scale; scaleY = scale },
    )
}

/**
 * Floating, expressive message composer: a pill-shaped field that floats above the chat with a
 * separate send button. The field's corners relax as it grows to several lines; the send button
 * springs in (scale + rotation + colour) once there is something to send and morphs its shape
 * while pressed. Long messages show how many SMS parts they will be sent as.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Composer(state: TextFieldState, onSend: () -> Unit) {
    val text = state.text
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val canSend = text.isNotBlank()
    var lineCount by remember { mutableIntStateOf(1) }
    val corner by animateDpAsState(if (lineCount > 1) 24.dp else 32.dp, motion.defaultSpatialSpec(), label = "corner")
    val sendScale by animateFloatAsState(if (canSend) 1f else 0.85f, motion.fastSpatialSpec(), label = "scale")
    val sendRotation by animateFloatAsState(if (canSend) 0f else -45f, motion.defaultSpatialSpec(), label = "rotation")
    val sendContainer by animateColorAsState(
        if (canSend) colors.primary else colors.surfaceContainerHighest, motion.defaultEffectsSpec(), label = "container",
    )
    val sendContent by animateColorAsState(
        if (canSend) colors.onPrimary else colors.onSurfaceVariant, motion.defaultEffectsSpec(), label = "content",
    )
    val parts = smsParts(text)

    Row(
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 12.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(corner),
            color = colors.surfaceContainerHigh,
            shadowElevation = 3.dp,
            modifier = Modifier.weight(1f).heightIn(min = 56.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 20.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
            ) {
                Box(Modifier.weight(1f).padding(vertical = 8.dp)) {
                    if (text.isEmpty()) {
                        Text(
                            stringResource(R.string.write_message),
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    BasicTextField(
                        state = state,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
                        cursorBrush = SolidColor(colors.primary),
                        lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = 6),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        onTextLayout = { result -> result()?.let { lineCount = it.lineCount } },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                AnimatedVisibility(
                    visible = parts > 1,
                    enter = scaleIn(motion.fastSpatialSpec()) + fadeIn(motion.fastEffectsSpec()),
                    exit = scaleOut(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.tertiaryContainer,
                        contentColor = colors.onTertiaryContainer,
                        modifier = Modifier.padding(start = 8.dp),
                    ) {
                        Text(
                            stringResource(R.string.sms_parts, parts),
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        // Funky send: a rocket that lifts off (flies up and out) on every send, then a fresh one
        // pops back in from below.
        val scope = rememberCoroutineScope()
        val liftOff = remember { Animatable(0f) }
        FilledIconButton(
            onClick = {
                onSend()
                scope.launch {
                    liftOff.snapTo(0f)
                    liftOff.animateTo(1f, tween(durationMillis = 320, easing = FastOutLinearInEasing))
                    liftOff.snapTo(-1f)
                    liftOff.animateTo(0f, motion.fastSpatialSpec())
                }
            },
            enabled = canSend,
            shapes = IconButtonDefaults.shapes(),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = sendContainer,
                contentColor = sendContent,
                disabledContainerColor = sendContainer,
                disabledContentColor = sendContent,
            ),
            modifier = Modifier
                .size(56.dp)
                .graphicsLayer {
                    scaleX = sendScale
                    scaleY = sendScale
                },
        ) {
            Icon(
                Icons.Rounded.RocketLaunch,
                contentDescription = stringResource(R.string.action_send),
                modifier = Modifier
                    .rotate(sendRotation)
                    .graphicsLayer {
                        val p = liftOff.value
                        // p in 0..1: lift off up and to the right; p in -1..0: rise back into place.
                        translationX = if (p > 0f) p * 28.dp.toPx() else 0f
                        translationY = if (p > 0f) -p * 28.dp.toPx() else -p * 18.dp.toPx()
                        alpha = 1f - kotlin.math.abs(p)
                        val sc = 1f - 0.3f * kotlin.math.abs(p)
                        scaleX = sc; scaleY = sc
                    },
            )
        }
    }
}

/** Number of SMS parts a GSM-7 text will be split into (160 chars, or 153 per part when split). */
private fun smsParts(text: CharSequence): Int = when {
    text.length <= 160 -> 1
    else -> (text.length + 152) / 153
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MessageActionsSheet(onDismiss: () -> Unit, message: Message, onDelete: () -> Unit) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Text(
            message.body,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
        )
        ListItem(
            onClick = {
                scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("message", message.body))) }
                onDismiss()
            },
            leadingContent = { Icon(Icons.Outlined.ContentCopy, null) },
        ) { Text(stringResource(R.string.copy_text)) }
        ListItem(
            onClick = onDelete,
            leadingContent = { Icon(Icons.Outlined.Delete, null) },
        ) { Text(stringResource(R.string.delete)) }
        Spacer(Modifier.padding(bottom = 16.dp))
    }
}
