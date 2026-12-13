package com.webianks.msgs.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.webianks.msgs.R
import com.webianks.msgs.ui.theme.appBarColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NewMessageScreen(
    recipient: String,
    message: String,
    recipientError: Boolean,
    messageError: Boolean,
    sending: Boolean,
    snackbar: SnackbarHostState,
    onRecipientChange: (String) -> Unit,
    onMessageChange: (String) -> Unit,
    onPickContact: () -> Unit,
    onSend: () -> Unit,
    onBack: () -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeFlexibleTopAppBar(
                colors = appBarColors(),
                title = { Text(stringResource(R.string.label_new_message)) },
                subtitle = { Text(stringResource(R.string.new_message_subtitle)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            OutlinedTextField(
                value = recipient,
                onValueChange = onRecipientChange,
                label = { Text(stringResource(R.string.hint_recipient)) },
                isError = recipientError,
                supportingText = if (recipientError) {
                    { Text(stringResource(R.string.please_write_number)) }
                } else null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                shape = MaterialTheme.shapes.large,
                trailingIcon = {
                    IconButton(onClick = onPickContact) {
                        Icon(Icons.Outlined.Contacts, contentDescription = stringResource(R.string.pick_contact))
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = message,
                onValueChange = onMessageChange,
                label = { Text(stringResource(R.string.write_message)) },
                isError = messageError,
                supportingText = {
                    if (messageError) Text(stringResource(R.string.please_write_message))
                    else Text(stringResource(R.string.character_count, message.length))
                },
                minLines = 4,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp),
            )
            // Expressive button: rounder at rest, squarer while pressed.
            Button(
                onClick = onSend,
                enabled = !sending,
                shapes = ButtonDefaults.shapes(),
                contentPadding = ButtonDefaults.MediumContentPadding,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) {
                if (sending) {
                    LoadingIndicator(Modifier.heightIn(max = 24.dp))
                } else {
                    Icon(Icons.Rounded.RocketLaunch, contentDescription = null)
                    Text(stringResource(R.string.action_send), modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}
