package com.nexa.app

import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun ProjectChatScreen(
    project: ProjectChannel,
    messages: List<ChatMessage>,
    memberCount: Int,
    onBack: () -> Unit,
    onMembers: () -> Unit,
    onSend: (String, String?) -> Unit,
) {
    var draft by rememberSaveable(project.id) { mutableStateOf("") }
    var attachment by rememberSaveable(project.id) { mutableStateOf<String?>(null) }
    val resolver = LocalContext.current.contentResolver
    val pickAttachment = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            attachment = runCatching {
                resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                    if (it.moveToFirst()) it.getString(0) else null
                }
            }.getOrNull() ?: "Attachment"
        }
    }
    val listState = rememberLazyListState()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.scrollToItem(messages.lastIndex)
    }

    Column(Modifier.fillMaxSize().navigationBarsPadding().imePadding()) {
        NexaHeader(project.name, "Project chat · $memberCount members", onBack) {
            TextButton(onClick = onMembers) { Text("Members", color = HeaderAccent) }
        }
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            state = listState,
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (messages.isEmpty()) item { Text("No messages yet. Start the conversation.", color = Muted) }
            items(messages) { message ->
                Box(Modifier.fillMaxWidth(), contentAlignment = if (message.isMine) Alignment.CenterEnd else Alignment.CenterStart) {
                    Surface(
                        modifier = Modifier.widthIn(max = 320.dp),
                        shape = CardShape,
                        color = if (message.isMine) Purple else Panel,
                        contentColor = if (message.isMine) Color.White else Navy,
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "${if (message.isMine) "You" else message.author} · ${message.time}",
                                color = if (message.isMine) Color.White else Aqua,
                                style = MaterialTheme.typography.labelMedium,
                            )
                            if (message.body.isNotEmpty()) Text(message.body, style = MaterialTheme.typography.bodyMedium)
                            message.attachment?.let {
                                Surface(shape = CardShape, color = Panel) {
                                    Text(it, Modifier.padding(8.dp), color = Aqua,
                                        style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = Outline)
        attachment?.let { file ->
            InputChip(
                selected = false,
                onClick = { attachment = null },
                label = { Text("Remove $file", maxLines = 1) },
                modifier = Modifier.padding(horizontal = 12.dp),
            )
        }
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = { pickAttachment.launch("*/*") }) { Text("Attach") }
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                label = { Text("Message") },
                modifier = Modifier.weight(1f),
                maxLines = 4,
            )
            Button(
                onClick = {
                    onSend(draft, attachment)
                    draft = ""
                    attachment = null
                },
                enabled = draft.isNotBlank() || attachment != null,
            ) { Text("Send") }
        }
    }
}
