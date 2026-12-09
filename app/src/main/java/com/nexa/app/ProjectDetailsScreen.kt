package com.nexa.app

import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import java.time.LocalDate

/**
 * Project overview. Progress, counts and the next deadline come from the project's tasks.
 */
@Composable
fun ProjectDetailsScreen(
    project: ProjectChannel,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenFiles: () -> Unit,
    onOpenTeam: () -> Unit,
    onTabSelected: (Int) -> Unit,
    onNew: () -> Unit,
    tasks: List<NexaTask> = emptyList(),
    canManage: Boolean = true,
    isOwner: Boolean = true,
    onOpenChat: () -> Unit = {},
    onAddTask: () -> Unit = {},
    onArchiveToggle: () -> Unit = {},
    onLeave: () -> Unit = {},
) {
    var section by rememberSaveable(project.id) { mutableIntStateOf(0) }
    var confirmLeave by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val today = LocalDate.now()
    val done = tasks.count { it.status == TaskStatus.Done }
    val nextTask = tasks.filter { it.status != TaskStatus.Done }.minByOrNull { it.due }
    val overdue = tasks.count { it.status != TaskStatus.Done && it.due.isBefore(today) }

    NexaWorkspacePage(
        title = project.name,
        subtitle = "${project.teamName} · ${project.status}",
        onBack = onBack,
        selectedTab = 0,
        onTabSelected = onTabSelected,
        onNew = onNew,
        action = {
            if (canManage) {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, "Edit project", tint = Color.White)
                }
            }
        },
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                listOf("Overview", "Tasks", "Files", "Team", "Chat").forEachIndexed { index, label ->
                    TextButton(onClick = {
                        section = index
                        when (index) {
                            1 -> onOpenTasks()
                            2 -> onOpenFiles()
                            3 -> onOpenTeam()
                            4 -> onOpenChat()
                        }
                    }) {
                        Text(label, color = if (section == index) Purple else Muted, fontWeight = if (section == index) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    NexaCard {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Project Progress", Modifier.weight(1f), fontWeight = FontWeight.Bold)
                                Text("${project.progress}%", color = Purple, fontWeight = FontWeight.Bold)
                            }
                            LinearProgressIndicator(progress = { project.progress / 100f }, modifier = Modifier.fillMaxWidth(), color = Purple, trackColor = Outline)
                            Text(
                                if (tasks.isEmpty()) "No tasks yet — add the first one below."
                                else "$done of ${tasks.size} tasks completed · ${tasks.size - done} left",
                                color = Muted,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        NexaCard(Modifier.weight(1f)) {
                            Column(Modifier.padding(14.dp)) {
                                Text("START DATE", color = Muted, style = MaterialTheme.typography.labelSmall)
                                Text(project.startDate.ifBlank { "—" }, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(8.dp))
                                Text("END DATE", color = Muted, style = MaterialTheme.typography.labelSmall)
                                Text(project.endDate.ifBlank { "—" }, color = Color(0xFFB84B00), fontWeight = FontWeight.Bold)
                            }
                        }
                        NexaCard(Modifier.weight(1f)) {
                            Column(Modifier.padding(14.dp)) {
                                Text("TEAM", color = Muted, style = MaterialTheme.typography.labelSmall)
                                Text("${project.memberCount} ${if (project.memberCount == 1) "Member" else "Members"}", fontWeight = FontWeight.Bold)
                                Text("Your role: ${roleTitle(project.myRole)}", color = Muted, style = MaterialTheme.typography.bodySmall)
                                TextButton(onClick = onOpenTeam) { Text("View team") }
                            }
                        }
                    }
                }
                if (project.joinCode.isNotBlank()) {
                    item {
                        NexaCard {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("JOIN CODE", color = Muted, style = MaterialTheme.typography.labelSmall)
                                    Text(project.joinCode, color = Purple, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                                    Text("Classmates enter this code in Projects → Join with a code.", color = Muted, style = MaterialTheme.typography.bodySmall)
                                }
                                IconButton(onClick = {
                                    context.getSystemService(ClipboardManager::class.java)
                                        ?.setPrimaryClip(ClipData.newPlainText("NEXA join code", project.joinCode))
                                    Toast.makeText(context, "Join code copied", Toast.LENGTH_SHORT).show()
                                }) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy join code", tint = Purple)
                                }
                            }
                        }
                    }
                }
                item {
                    NexaCard {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("NEXT DEADLINE", color = Muted, style = MaterialTheme.typography.labelSmall)
                                Text(nextTask?.title ?: "Nothing open", fontWeight = FontWeight.Bold)
                                if (nextTask != null) {
                                    Text("Due ${nextTask.due.format(taskDate)}", color = Muted, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            AssistChip(
                                onClick = onOpenTasks,
                                label = {
                                    Text(
                                        when {
                                            tasks.isEmpty() -> "No tasks"
                                            overdue > 0 -> "$overdue overdue"
                                            done == tasks.size -> "All done"
                                            else -> "On track"
                                        },
                                    )
                                },
                            )
                        }
                    }
                }
                item {
                    NexaCard {
                        Column(Modifier.padding(16.dp)) {
                            Text("Description", fontWeight = FontWeight.Bold)
                            Text(project.description.ifBlank { "No description added yet." }, Modifier.padding(top = 5.dp), color = Muted)
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onOpenTasks, modifier = Modifier.weight(1f).height(50.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Purple),
                        ) {
                            Text("View tasks →", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(onClick = onAddTask, modifier = Modifier.weight(1f).height(50.dp)) {
                            Text("+ Add task", color = Purple, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (canManage) {
                            OutlinedButton(onClick = onArchiveToggle, modifier = Modifier.weight(1f)) {
                                Text(if (project.archived) "Restore project" else "Archive project", color = Muted)
                            }
                        }
                        if (!isOwner) {
                            OutlinedButton(onClick = { confirmLeave = true }, modifier = Modifier.weight(1f)) {
                                Text("Leave project", color = Color(0xFFBE2345))
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmLeave) {
        AlertDialog(
            onDismissRequest = { confirmLeave = false },
            title = { Text("Leave ${project.name}?") },
            text = { Text("You'll lose access to its tasks, files and chat until someone invites you again.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmLeave = false
                    onLeave()
                }) { Text("Leave", color = Color(0xFFBE2345)) }
            },
            dismissButton = { TextButton(onClick = { confirmLeave = false }) { Text("Cancel") } },
        )
    }
}

@Preview(showBackground = true, widthDp = 393, heightDp = 850)
@Composable
private fun ProjectDetailsPreview() {
    NexaTheme {
        ProjectDetailsScreen(
            ProjectChannel("redesign", "Mobile App Redesign", "Redesign the mobile application with a focus on user experience and accessibility.",
                "Aug 20, 2026", "Oct 15, 2026", "5 members", progress = 60, joinCode = "K7Q2MX", myRole = "OWNER", memberCount = 5),
            {}, {}, {}, {}, {}, {}, {},
            tasks = demoTasks().filter { it.project == "Mobile App Redesign" },
        )
    }
}
