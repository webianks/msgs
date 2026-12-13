package com.webianks.msgs.ui

import androidx.compose.animation.AnimatedContent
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
import com.webianks.msgs.data.Conversation
import com.webianks.msgs.ui.components.Avatar
import androidx.compose.runtime.LaunchedEffect

/** Everything the list screen needs from its activity, kept as plain values and callbacks. */
data class ListScreenState(
    val conversations: List<Conversation>?, // null while loading
    val query: String,
    val isDefaultSmsApp: Boolean,
    val hasSmsPermission: Boolean,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ConversationListScreen(
    state: ListScreenState,
    onQueryChange: (String) -> Unit,
    onOpen: (Conversation) -> Unit,
    onDelete: (Conversation) -> Unit,
    onNewMessage: () -> Unit,
    onBackup: () -> Unit,
    onSetDefault: () -> Unit,
    onGrantPermission: () -> Unit,
) {
    var searching by rememberSaveable { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<Conversation?>(null) }
    val listState = rememberLazyListState()
    val fabExpanded by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 } }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val unread = state.conversations.orEmpty().count { it.unreadCount > 0 }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            AnimatedContent(targetState = searching, label = "topBar") { isSearching ->
                if (isSearching) {
                    SearchTopBar(
                        query = state.query,
                        onQueryChange = onQueryChange,
                        onClose = { searching = false; onQueryChange("") },
                    )
                } else {
                    MediumFlexibleTopAppBar(
                        title = { Text(stringResource(R.string.app_name)) },
                        subtitle = if (unread > 0) {
                            { Text(pluralStringResource(R.plurals.unread_conversations, unread, unread)) }
                        } else null,
                        actions = {
                            IconButton(onClick = { searching = true }, enabled = state.hasSmsPermission) {
                                Icon(Icons.Default.Search, contentDescription = stringResource(R.string.search))
                            }
                            OverflowMenu(onBackup)
                        },
                        scrollBehavior = scrollBehavior,
                    )
                }
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                text = { Text(stringResource(R.string.label_new_message)) },
                icon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                onClick = onNewMessage,
                expanded = fabExpanded,
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                !state.hasSmsPermission -> EmptyState(
                    title = stringResource(R.string.permission_needed),
                    action = stringResource(R.string.grant_permission),
                    onAction = onGrantPermission,
                )
                state.conversations == null -> LoadingIndicator(Modifier.align(Alignment.Center))
                else -> ConversationList(
                    conversations = state.conversations,
                    showDefaultBanner = !state.isDefaultSmsApp && state.query.isEmpty(),
                    isSearching = state.query.isNotEmpty(),
                    listState = listState,
                    onOpen = onOpen,
                    onLongPress = { toDelete = it },
                    onSetDefault = onSetDefault,
                )
            }
        }
    }

    toDelete?.let { conversation ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text(stringResource(R.string.delete_conversation_title)) },
            text = { Text(stringResource(R.string.delete_conversation_message, conversation.displayName)) },
            confirmButton = {
                TextButton(onClick = { onDelete(conversation); toDelete = null }) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { toDelete = null }) { Text(stringResource(android.R.string.cancel)) }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ConversationList(
    conversations: List<Conversation>,
    showDefaultBanner: Boolean,
    isSearching: Boolean,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onOpen: (Conversation) -> Unit,
    onLongPress: (Conversation) -> Unit,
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
                EmptyState(
                    title = stringResource(if (isSearching) R.string.no_results else R.string.empty_conversations),
                    modifier = Modifier.fillParentMaxHeight(0.7f),
                )
            }
        }
        itemsIndexed(conversations, key = { _, c -> c.threadId }) { index, conversation ->
            ConversationRow(
                conversation = conversation,
                index = index,
                count = conversations.size,
                onClick = { onOpen(conversation) },
                onLongClick = { onLongPress(conversation) },
                modifier = Modifier.animateItem(),
            )
        }
    }
}

/** A conversation as one segment of an expressive grouped list. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ConversationRow(
    conversation: Conversation,
    index: Int,
    count: Int,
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
        onLongClickLabel = stringResource(R.string.delete_conversation),
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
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
private fun OverflowMenu(onBackup: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.more_options))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.backup_title)) },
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
