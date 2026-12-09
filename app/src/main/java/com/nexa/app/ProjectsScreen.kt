package com.nexa.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

@Composable
fun ProjectsScreen(
    projects: List<ProjectChannel>,
    onOpenProject: (String) -> Unit,
    onAddProject: () -> Unit,
    onTabSelected: (Int) -> Unit,
    onNew: () -> Unit,
    onBack: (() -> Unit)? = null,
    invitations: List<Invitation> = emptyList(),
    onAcceptInvitation: (Invitation) -> Unit = {},
    onDeclineInvitation: (Invitation) -> Unit = {},
    onJoinWithCode: (code: String, onResult: (String) -> Unit) -> Unit = { _, _ -> },
    onLoadSamples: (() -> Unit)? = null,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableIntStateOf(0) }
    var joining by rememberSaveable { mutableStateOf(false) }
    var joinCode by rememberSaveable { mutableStateOf("") }
    var joinMessage by rememberSaveable { mutableStateOf("") }
    var joinBusy by remember { mutableStateOf(false) }

    val shown = projects.filter {
        it.name.contains(query, ignoreCase = true) &&
                when (filter) {
                    1 -> !it.archived
                    2 -> it.archived
                    else -> true
                }
    }
    val activeCount = projects.count { !it.archived }

    NexaWorkspacePage(
        title = "Projects",
        subtitle = "$activeCount active ${if (activeCount == 1) "project" else "projects"}",
        onBack = onBack,
        selectedTab = 4,
        onTabSelected = onTabSelected,
        onNew = onNew,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                placeholder = { Text("Search projects…") },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = null, tint = Muted)
                },
                singleLine = true,
                shape = RoundedCornerShape(30.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = Panel,
                    focusedContainerColor = Panel,
                ),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("All", "Active", "Archived").forEachIndexed { index, label ->
                    FilterChip(
                        selected = filter == index,
                        onClick = { filter = index },
                        label = { Text(label) },
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
                if (invitations.isNotEmpty()) {
                    item {
                        Text("Invitations for you", fontWeight = FontWeight.Bold)
                    }
                    items(invitations.size, key = { "invite-" + invitations[it].id }) { index ->
                        val invitation = invitations[index]
                        NexaCard {
                            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(invitation.projectName.ifBlank { "A project" }, fontWeight = FontWeight.Bold)
                                Text(
                                    "${invitation.invitedBy} invited you as ${invitation.role.title}",
                                    color = Muted,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                if (invitation.note.isNotBlank()) {
                                    Text("“${invitation.note}”", color = Aqua, style = MaterialTheme.typography.bodySmall)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onAcceptInvitation(invitation) },
                                        colors = ButtonDefaults.buttonColors(containerColor = Purple),
                                    ) { Text("Accept") }
                                    OutlinedButton(onClick = { onDeclineInvitation(invitation) }) { Text("Decline") }
                                }
                            }
                        }
                    }
                }

                items(shown.size, key = { shown[it].id }) { index ->
                    val project = shown[index]
                    ProjectListCard(project) { onOpenProject(project.id) }
                }

                if (shown.isEmpty()) {
                    item {
                        if (projects.isEmpty()) {
                            NexaCard {
                                Column(
                                    Modifier.fillMaxWidth().padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text("No projects yet", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "Create a project, join one with a code from a teammate, or load sample projects to explore NEXA.",
                                        color = Muted,
                                    )
                                    if (onLoadSamples != null) {
                                        OutlinedButton(onClick = onLoadSamples) { Text("Load sample projects") }
                                    }
                                }
                            }
                        } else {
                            Text(
                                "No projects match this search.",
                                color = Muted,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    }
                }

                item {
                    Button(
                        onClick = onAddProject,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Purple),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("New project", fontWeight = FontWeight.Bold)
                    }
                }

                item {
                    OutlinedButton(
                        onClick = {
                            joinCode = ""
                            joinMessage = ""
                            joining = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Text("Join with a code", color = Purple, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (joining) {
        AlertDialog(
            onDismissRequest = { if (!joinBusy) joining = false },
            title = { Text("Join a project") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter the 6-character code a teammate shared with you.", color = Muted)
                    OutlinedTextField(
                        value = joinCode,
                        onValueChange = { joinCode = it.uppercase().take(8); joinMessage = "" },
                        singleLine = true,
                        placeholder = { Text("e.g. K7Q2MX") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (joinMessage.isNotBlank()) {
                        Text(joinMessage, color = if (joinMessage.startsWith("Joined")) Aqua else MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = joinCode.isNotBlank() && !joinBusy,
                    onClick = {
                        joinBusy = true
                        onJoinWithCode(joinCode) { message ->
                            joinBusy = false
                            joinMessage = message
                            if (message.startsWith("Joined")) joining = false
                        }
                    },
                ) { Text(if (joinBusy) "Joining…" else "Join") }
            },
            dismissButton = { TextButton(onClick = { joining = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun ProjectListCard(project: ProjectChannel, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CardShape,
        color = Panel,
        shadowElevation = 2.dp,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row {
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Purple)
                Text(project.name, Modifier.weight(1f), fontWeight = FontWeight.Bold)
                Text("${project.progress}%", color = Purple, fontWeight = FontWeight.Bold)
            }

            Text(
                "${project.teamName} · ${project.status}",
                color = Muted,
                style = MaterialTheme.typography.bodySmall,
            )

            LinearProgressIndicator(
                progress = { project.progress / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
                color = Purple,
                trackColor = Outline,
            )

            Text(
                "${project.startDate} – ${project.endDate}",
                color = Muted,
                style = MaterialTheme.typography.bodySmall,
            )

            if (project.description.isNotBlank()) {
                Text(
                    project.description,
                    color = Aqua,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                )
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 393, heightDp = 850)
@Composable
private fun ProjectsScreenPreview() {
    NexaTheme {
        ProjectsScreen(
            projects = listOf(
                ProjectChannel(
                    "redesign",
                    "Mobile App Redesign",
                    "UI/UX Design · Team Project",
                    progress = 60,
                ),
                ProjectChannel(
                    "website",
                    "Website Development",
                    "Frontend · Personal",
                    status = "In Progress",
                    progress = 35,
                ),
            ),
            onOpenProject = {},
            onAddProject = {},
            onTabSelected = {},
            onNew = {},
            onBack = {},
        )
    }
}