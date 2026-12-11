package com.nexa.app
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
internal fun TeamScreen(
    members: List<TeamMember>,
    invitations: List<Invitation>,
    projects: List<ProjectChannel>,
    onInvite: () -> Unit,
    onChats: () -> Unit,
    onProjectChat: (ProjectChannel) -> Unit,
    onRevoke: (Invitation) -> Unit,
    onTabSelected: (Int) -> Unit,
    onNew: () -> Unit,
    onNotifications: () -> Unit = {},
    onBack: () -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }

    val filter = query.trim()
    val visible = members.filter {
        it.name.contains(filter, ignoreCase = true) ||
                it.role.contains(filter, ignoreCase = true)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Sheet)
            .imePadding()
    ) {
        NexaHeader(
            title = "Team",
            subtitle = "${members.size} ${if (members.size == 1) "person" else "people"} across ${projects.size} ${if (projects.size == 1) "project" else "projects"}",
            onBack = onBack,
            action = {
                IconButton(
                    onClick = onNotifications,
                    modifier = Modifier
                        .size(40.dp)
                        .background(Color.White, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = "Notifications",
                        tint = Color(0xFF171539),
                    )
                }

                IconButton(
                    onClick = onChats,
                    modifier = Modifier
                        .size(40.dp)
                        .background(Color.White, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = "Chats",
                        tint = Color(0xFF171539),
                    )
                }
            }
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text("Search members") },
                        singleLine = true,
                        shape = CardShape,
                        modifier = Modifier.weight(1f),
                    )

                    FilledIconButton(
                        onClick = onInvite,
                        modifier = Modifier.semantics {
                            contentDescription = "Invite a member"
                        },
                    ) {
                        Text("+", style = MaterialTheme.typography.titleLarge)
                    }
                }
            }

            if (visible.isEmpty()) {
                item {
                    Text("No matching members", color = Muted)
                }
            }

            items(visible, key = { it.userId.ifBlank { it.name } }) { member ->
                NexaCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Avatar(
                            initialsFor(member.name),
                            Color(member.accent),
                        )

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                member.name,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                member.role,
                                color = Muted,
                                style = MaterialTheme.typography.bodySmall,
                            )

                            val statusColor = when {
                                member.status.contains("Owner") -> Color(0xFF5A31F4)
                                member.status.contains("Admin") -> Color(0xFF146A4D)
                                member.status == "Online" -> Color(0xFF146A4D)
                                member.status == "Away" -> Color(0xFF8C4214)
                                else -> Muted
                            }

                            Text(
                                member.status,
                                color = statusColor,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }

                        (projects.firstOrNull { it.id in member.projectIds } ?: projects.firstOrNull())?.let { project ->
                            TextButton(onClick = { onProjectChat(project) }) {
                                Text("Chat")
                            }
                        }
                    }
                }
            }

            if (invitations.isNotEmpty()) {
                item {
                    Text(
                        text = "Pending invitations",
                        modifier = Modifier.padding(top = 16.dp),
                        style = MaterialTheme.typography.titleLarge,
                    )
                }

                items(
                    items = invitations,
                    key = { it.id.ifBlank { it.projectId + ":" + it.email } },
                ) { invitation ->
                    val projectName = projects
                        .firstOrNull { it.id == invitation.projectId }
                        ?.name
                        ?: invitation.projectId

                    NexaCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    invitation.email,
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    "${invitation.role.title} · $projectName",
                                    color = Muted,
                                    style = MaterialTheme.typography.bodySmall,
                                )

                                if (invitation.note.isNotBlank()) {
                                    Text(
                                        invitation.note,
                                        color = Muted,
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }

                            TextButton(onClick = { onRevoke(invitation) }) {
                                Text(
                                    "Revoke",
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
            }
        }

        NexaBottomNavigationBar(
            selectedTab = 4,
            onTabSelected = onTabSelected,
            onCreateTaskClick = onNew,
        )
    }
}

internal fun initialsFor(name: String): String =
    name.trim()
        .split(Regex("\\s+"))
        .take(2)
        .joinToString("") { it.take(1).uppercase() }