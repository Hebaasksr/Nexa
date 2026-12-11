package com.nexa.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

@Composable
internal fun ChatListScreen(
    projects: List<ProjectChannel>,
    messages: Map<String, List<ChatMessage>>,
    onBack: () -> Unit,
    onProjectClick: (ProjectChannel) -> Unit,
    currentUserId: String = "",
) {
    var query by rememberSaveable { mutableStateOf("") }
    var newChatsOnly by rememberSaveable { mutableStateOf(false) }
    val visibleProjects = projects.filter {
        it.name.contains(query.trim(), ignoreCase = true) &&
            (!newChatsOnly || messages[it.id].isNullOrEmpty())
    }
    val hasConversations = visibleProjects.any { !messages[it.id].isNullOrEmpty() }

    Column(Modifier.fillMaxSize().navigationBarsPadding().imePadding()) {
        NexaHeader("Chats", "Project conversations", onBack)
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Search project chats") },
            singleLine = true,
            shape = CardShape,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        )
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(!newChatsOnly, { newChatsOnly = false }, { Text("All chats") })
                    FilterChip(newChatsOnly, { newChatsOnly = true }, { Text("New chats") })
                }
            }
            if (!hasConversations) {
                item {
                    NexaCard {
                        Column(
                            Modifier.fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Avatar("…", Teal, Modifier.size(48.dp))
                            Text(
                                if (query.isNotBlank() && visibleProjects.isEmpty()) "No matching projects"
                                else "No conversations yet",
                                style = MaterialTheme.typography.titleLarge,
                            )
                            if (visibleProjects.isNotEmpty()) {
                                Text("Choose a project to start a conversation.", color = Muted)
                            }
                        }
                    }
                }
            }
            items(visibleProjects, key = { it.id }) { project ->
                val latest = messages[project.id]?.lastOrNull()
                NexaCard(Modifier.clip(CardShape).clickable { onProjectClick(project) }) {
                    Row(
                        Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Avatar(initialsFor(project.name), Teal)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(project.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                latest?.let { "${if (it.senderId == currentUserId) "You" else it.author}: ${it.body.ifBlank { it.attachment.orEmpty() }}" }
                                    ?: "No messages yet",
                                color = Muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        if (latest != null) {
                            Text(latest.time, color = Aqua, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}
