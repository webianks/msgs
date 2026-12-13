package com.webianks.msgs.ui

import androidx.compose.animation.AnimatedContent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.launch
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.webianks.msgs.R
import com.webianks.msgs.ui.theme.appBarColors
import com.webianks.msgs.data.Conversation
import com.webianks.msgs.ui.components.Avatar
import androidx.compose.runtime.LaunchedEffect

/** Everything the list screen needs from its activity, kept as plain values and callbacks. */
data class ListScreenState(
    val conversations: List<Conversation>?, // null while loading
    val query: String,
    val isDefaultSmsApp: Boolean,
    val hasSmsPermission: Boolean,
    val showArchived: Boolean = false,
    val archivedCount: Int = 0,
)

/** What the list screen can ask its activity to do. */
class ListScreenActions(
    val onQueryChange: (String) -> Unit,
    val onOpen: (Conversation) -> Unit,
    /** Returns false when the conversation can't be deleted (not the default SMS app). */
    val onDelete: (Conversation) -> Boolean,
    val onArchive: (Conversation, archived: Boolean) -> Unit,
    val onShowArchived: (Boolean) -> Unit,
    val onBlock: (Conversation) -> Unit,
    val onBlockedNumbers: () -> Unit,
    val onNewMessage: () -> Unit,
    val onBackup: () -> Unit,
    val onSetDefault: () -> Unit,
    val onGrantPermission: () -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ConversationListScreen(state: ListScreenState, actions: ListScreenActions, snackbar: SnackbarHostState) {
    var searching by rememberSaveable { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<Conversation?>(null) }
    var toBlock by remember { mutableStateOf<Conversation?>(null) }
    var sheetFor by remember { mutableStateOf<Conversation?>(null) }
    // Hidden right away when deletion is confirmed, before the provider catches up.
    var deleting by remember { mutableStateOf(emptySet<Long>()) }
    val listState = rememberLazyListState()
    val fabExpanded by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 } }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val unread = state.conversations.orEmpty().count { it.unreadCount > 0 }
    val scope = rememberCoroutineScope()
    val archivedText = stringResource(R.string.archived_snackbar)
    val unarchivedText = stringResource(R.string.unarchived_snackbar)
    val undoText = stringResource(R.string.undo)

    BackHandler(enabled = state.showArchived && !searching) { actions.onShowArchived(false) }

    // Archive (or move back to the inbox) with an Undo snackbar.
    val toggleArchive: (Conversation) -> Unit = { conversation ->
        val archive = !state.showArchived
        actions.onArchive(conversation, archive)
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val result = snackbar.showSnackbar(
                message = if (archive) archivedText else unarchivedText,
                actionLabel = undoText,
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) actions.onArchive(conversation, !archive)
        }
    }
    // Returns true when the confirm dialog is shown.
    val requestDelete: (Conversation) -> Boolean = { conversation ->
        if (state.isDefaultSmsApp) {
            toDelete = conversation
            true
        } else {
            actions.onDelete(conversation)
            false
        }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            AnimatedContent(targetState = searching to state.showArchived, label = "topBar") { (isSearching, archived) ->
                when {
                    isSearching -> SearchTopBar(
                        query = state.query,
                        onQueryChange = actions.onQueryChange,
                        onClose = { searching = false; actions.onQueryChange("") },
                    )
                    archived -> TopAppBar(
                        colors = appBarColors(),
                        navigationIcon = {
                            IconButton(onClick = { actions.onShowArchived(false) }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                            }
                        },
                        title = { Text(stringResource(R.string.archived)) },
                    )
                    else -> MediumFlexibleTopAppBar(
                        colors = appBarColors(),
                        title = { Text(stringResource(R.string.app_name)) },
                        subtitle = if (unread > 0) {
                            { Text(pluralStringResource(R.plurals.unread_conversations, unread, unread)) }
                        } else null,
                        actions = {
                            IconButton(onClick = { searching = true }, enabled = state.hasSmsPermission) {
                                Icon(Icons.Default.Search, contentDescription = stringResource(R.string.search))
                            }
                            OverflowMenu(
                                archivedCount = state.archivedCount,
                                showBlocked = state.isDefaultSmsApp,
                                onArchived = { actions.onShowArchived(true) },
                                onBlockedNumbers = actions.onBlockedNumbers,
                                onBackup = actions.onBackup,
                            )
                        },
                        scrollBehavior = scrollBehavior,
                    )
                }
            }
        },
        floatingActionButton = {
            AnimatedVisibility(!state.showArchived, enter = scaleIn() + fadeIn(), exit = scaleOut() + fadeOut()) {
                ExtendedFloatingActionButton(
                    text = { Text(stringResource(R.string.label_new_message)) },
                    icon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                    onClick = actions.onNewMessage,
                    expanded = fabExpanded,
                    elevation = FloatingActionButtonDefaults.loweredElevation(),
                )
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                !state.hasSmsPermission -> EmptyState(
                    title = stringResource(R.string.permission_needed),
                    action = stringResource(R.string.grant_permission),
                    onAction = actions.onGrantPermission,
                )
                state.conversations == null -> LoadingIndicator(Modifier.align(Alignment.Center))
                else -> ConversationList(
                    conversations = state.conversations.filter { it.threadId !in deleting },
                    showDefaultBanner = !state.isDefaultSmsApp && state.query.isEmpty() && !state.showArchived,
                    emptyText = stringResource(
                        when {
                            state.query.isNotEmpty() -> R.string.no_results
                            state.showArchived -> R.string.no_archived
                            else -> R.string.empty_conversations
                        },
                    ),
                    archivedView = state.showArchived,
                    pendingDelete = toDelete?.threadId,
                    listState = listState,
                    onOpen = actions.onOpen,
                    onLongPress = { sheetFor = it },
                    onSwipeArchive = toggleArchive,
                    onSwipeDelete = requestDelete,
                    onSetDefault = actions.onSetDefault,
                )
            }
        }
    }

    sheetFor?.let { conversation ->
        ConversationActionsSheet(
            conversation = conversation,
            archivedView = state.showArchived,
            canBlock = state.isDefaultSmsApp,
            onDismiss = { sheetFor = null },
            onArchive = { sheetFor = null; toggleArchive(conversation) },
            onBlock = { sheetFor = null; toBlock = conversation },
            onDelete = { sheetFor = null; requestDelete(conversation) },
        )
    }

    toDelete?.let { conversation ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            icon = { Icon(Icons.Outlined.Delete, contentDescription = null) },
            title = { Text(stringResource(R.string.delete_conversation_title)) },
            text = { Text(stringResource(R.string.delete_conversation_message, conversation.displayName)) },
            confirmButton = {
                TextButton(onClick = {
                    if (actions.onDelete(conversation)) deleting = deleting + conversation.threadId
                    toDelete = null
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { toDelete = null }) { Text(stringResource(android.R.string.cancel)) }
            },
        )
    }

    toBlock?.let { conversation ->
        BlockDialog(
            name = conversation.displayName,
            onConfirm = { actions.onBlock(conversation); toBlock = null },
            onDismiss = { toBlock = null },
        )
    }

    // Forget hidden ids once the provider no longer lists them.
    LaunchedEffect(state.conversations) {
        val ids = state.conversations.orEmpty().mapTo(HashSet()) { it.threadId }
        if (deleting.any { it !in ids }) deleting = deleting.filterTo(HashSet()) { it in ids }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ConversationList(
    conversations: List<Conversation>,
    showDefaultBanner: Boolean,
    emptyText: String,
    archivedView: Boolean,
    pendingDelete: Long?,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onOpen: (Conversation) -> Unit,
    onLongPress: (Conversation) -> Unit,
    onSwipeArchive: (Conversation) -> Unit,
    onSwipeDelete: (Conversation) -> Boolean,
    onSetDefault: () -> Unit,
) {
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        modifier = Modifier.fillMaxSize(),
    ) {
        if (showDefaultBanner) {
            item(key = "banner") {
                DefaultAppBanner(onSetDefault, Modifier.padding(bottom = 12.dp))
            }
        }
        if (conversations.isEmpty()) {
            item(key = "empty") {
                EmptyState(title = emptyText, modifier = Modifier.fillParentMaxHeight(0.7f))
            }
        }
        itemsIndexed(conversations, key = { _, c -> c.threadId }) { index, conversation ->
            SwipeableConversationRow(
                conversation = conversation,
                index = index,
                count = conversations.size,
                archivedView = archivedView,
                deletePending = pendingDelete == conversation.threadId,
                onClick = { onOpen(conversation) },
                onLongClick = { onLongPress(conversation) },
                onArchive = { onSwipeArchive(conversation) },
                onDelete = { onSwipeDelete(conversation) },
                modifier = Modifier.animateItem(),
            )
        }
    }
}

/**
 * Swipe right to archive (or move back to the inbox), swipe left to delete. The action's colour
 * fills in and its icon springs up once the swipe passes the threshold.
 */
/**
 * Screenshot hook: rows listed here are drawn partly swiped, by a fraction of their width
 * (positive = towards the end, negative = towards the start). Empty in the app.
 */
internal val LocalSwipePreview = staticCompositionLocalOf<Map<Long, Float>> { emptyMap() }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SwipeableConversationRow(
    conversation: Conversation,
    index: Int,
    count: Int,
    archivedView: Boolean,
    deletePending: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Boolean,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val swipe = rememberSwipeToDismissBoxState()
    val shapes = ListItemDefaults.segmentedShapes(index = index, count = count)

    LocalSwipePreview.current[conversation.threadId]?.let { fraction ->
        Box(modifier.clip(shapes.shape)) {
            Row(Modifier.matchParentSize()) {
                SwipeBackground(
                    direction = if (fraction > 0) SwipeToDismissBoxValue.StartToEnd else SwipeToDismissBoxValue.EndToStart,
                    armed = true,
                    archivedView = archivedView,
                )
            }
            Box(Modifier.graphicsLayer { translationX = fraction * size.width }) {
                ConversationRow(conversation, shapes, onClick, onLongClick)
            }
        }
        return
    }

    // A delete swipe waits for the dialog; slide back if it was cancelled.
    LaunchedEffect(deletePending) {
        if (!deletePending && swipe.settledValue == SwipeToDismissBoxValue.EndToStart) swipe.reset()
    }

    SwipeToDismissBox(
        state = swipe,
        modifier = modifier.clip(shapes.shape),
        onDismiss = { direction ->
            when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> onArchive()
                SwipeToDismissBoxValue.EndToStart -> if (!onDelete()) scope.launch { swipe.reset() }
                SwipeToDismissBoxValue.Settled -> Unit
            }
        },
        backgroundContent = {
            SwipeBackground(
                direction = swipe.dismissDirection,
                armed = swipe.targetValue != SwipeToDismissBoxValue.Settled,
                archivedView = archivedView,
            )
        },
    ) {
        ConversationRow(
            conversation = conversation,
            shapes = shapes,
            onClick = onClick,
            onLongClick = onLongClick,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RowScope.SwipeBackground(direction: SwipeToDismissBoxValue, armed: Boolean, archivedView: Boolean) {
    val colors = MaterialTheme.colorScheme
    val container by animateColorAsState(
        when {
            !armed -> colors.surfaceContainerHigh
            direction == SwipeToDismissBoxValue.EndToStart -> colors.errorContainer
            else -> colors.tertiaryContainer
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "swipeColor",
    )
    val iconScale by animateFloatAsState(
        if (armed) 1.25f else 0.85f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "swipeIcon",
    )
    val deleting = direction == SwipeToDismissBoxValue.EndToStart
    Box(
        Modifier.fillMaxSize().background(container).padding(horizontal = 28.dp),
        contentAlignment = if (deleting) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        if (direction != SwipeToDismissBoxValue.Settled) {
            Icon(
                imageVector = when {
                    deleting -> Icons.Outlined.Delete
                    archivedView -> Icons.Outlined.Unarchive
                    else -> Icons.Outlined.Archive
                },
                contentDescription = null,
                tint = if (deleting) colors.onErrorContainer else colors.onTertiaryContainer,
                modifier = Modifier.graphicsLayer { scaleX = iconScale; scaleY = iconScale },
            )
        }
    }
}

/** A conversation as one segment of an expressive grouped list. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ConversationRow(
    conversation: Conversation,
    shapes: ListItemShapes,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val unread = conversation.unreadCount > 0
    val weight = if (unread) FontWeight.Bold else FontWeight.Normal
    SegmentedListItem(
        onClick = onClick,
        onLongClick = onLongClick,
        onLongClickLabel = stringResource(R.string.more_options),
        shapes = shapes,
        modifier = modifier,
        leadingContent = { Avatar(conversation.displayName) },
        trailingContent = {
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    context.shortTime(conversation.date),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = weight,
                    color = if (unread) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (unread) {
                    Spacer(Modifier.height(6.dp))
                    Badge { Text(if (conversation.unreadCount > 99) "99+" else conversation.unreadCount.toString()) }
                }
            }
        },
        supportingContent = {
            val snippet = if (conversation.lastIsOutgoing) {
                stringResource(R.string.snippet_you, conversation.snippet)
            } else conversation.snippet
            Text(snippet, maxLines = 2, overflow = TextOverflow.Ellipsis, fontWeight = weight)
        },
    ) {
        Text(
            conversation.displayName,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontWeight = if (unread) FontWeight.Bold else FontWeight.Medium,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConversationActionsSheet(
    conversation: Conversation,
    archivedView: Boolean,
    canBlock: Boolean,
    onDismiss: () -> Unit,
    onArchive: () -> Unit,
    onBlock: () -> Unit,
    onDelete: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
        ) {
            Avatar(conversation.displayName, size = 40.dp)
            Spacer(Modifier.width(16.dp))
            Text(
                conversation.displayName,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        ListItem(
            onClick = onArchive,
            leadingContent = { Icon(if (archivedView) Icons.Outlined.Unarchive else Icons.Outlined.Archive, null) },
        ) { Text(stringResource(if (archivedView) R.string.unarchive else R.string.archive)) }
        if (canBlock) {
            ListItem(
                onClick = onBlock,
                leadingContent = { Icon(Icons.Outlined.Block, null) },
            ) { Text(stringResource(R.string.block_number, conversation.displayName)) }
        }
        ListItem(
            onClick = onDelete,
            leadingContent = { Icon(Icons.Outlined.Delete, null) },
        ) { Text(stringResource(R.string.delete_conversation)) }
        Spacer(Modifier.padding(bottom = 16.dp))
    }
}

/** Confirms adding a number to the phone's block list. Shared by the list and the chat. */
@Composable
fun BlockDialog(name: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.Block, contentDescription = null) },
        title = { Text(stringResource(R.string.block_title, name)) },
        text = { Text(stringResource(R.string.block_message)) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.block)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) } },
    )
}

@Composable
private fun DefaultAppBanner(onSetDefault: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        ),
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Sms, contentDescription = null)
                Spacer(Modifier.width(12.dp))
                Text(stringResource(R.string.not_default_title), style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.not_default_body), style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(12.dp))
            FilledTonalButton(
                onClick = onSetDefault,
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.align(Alignment.End),
            ) { Text(stringResource(R.string.set_default)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchTopBar(query: String, onQueryChange: (String) -> Unit, onClose: () -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    TopAppBar(
        colors = appBarColors(),
        navigationIcon = {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.close_search))
            }
        },
        title = {
            TextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text(stringResource(R.string.search_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                shape = MaterialTheme.shapes.extraLarge,
                colors = TextFieldDefaults.colors(
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
                trailingIcon = {
                    AnimatedVisibility(query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.clear))
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().padding(end = 12.dp).focusRequester(focus),
            )
        },
    )
}

@Composable
private fun OverflowMenu(
    archivedCount: Int,
    showBlocked: Boolean,
    onArchived: () -> Unit,
    onBlockedNumbers: () -> Unit,
    onBackup: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.more_options))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.archived)) },
                leadingIcon = { Icon(Icons.Outlined.Archive, null) },
                trailingIcon = if (archivedCount > 0) {
                    { Text(archivedCount.toString(), style = MaterialTheme.typography.labelLarge) }
                } else null,
                onClick = { open = false; onArchived() },
            )
            if (showBlocked) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.blocked_numbers)) },
                    leadingIcon = { Icon(Icons.Outlined.Block, null) },
                    onClick = { open = false; onBlockedNumbers() },
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.backup_title)) },
                leadingIcon = { Icon(Icons.Outlined.Backup, null) },
                onClick = { open = false; onBackup() },
            )
        }
    }
}

@Composable
private fun EmptyState(
    title: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: () -> Unit = {},
) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            Icons.AutoMirrored.Outlined.Chat,
            contentDescription = null,
            modifier = Modifier.padding(bottom = 16.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Text(title, style = MaterialTheme.typography.titleMedium)
        if (action != null) {
            Spacer(Modifier.height(16.dp))
            Button(onClick = onAction, shapes = ButtonDefaults.shapes()) { Text(action) }
        }
    }
}
