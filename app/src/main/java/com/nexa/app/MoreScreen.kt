package com.nexa.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Workspaces
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

@Composable
fun MoreScreen(
    onProjects: () -> Unit,
    onTeam: () -> Unit,
    onFiles: () -> Unit,
    onMessages: () -> Unit,
    onNotifications: () -> Unit,
    onProfile: () -> Unit,
    onTabSelected: (Int) -> Unit,
    onNew: () -> Unit,
    user: UserAccount = UserAccount("Heba Askar", "heba@nexaapp.io", "Product Designer"),
    projectCount: Int = 3,
    memberCount: Int = 5,
    fileCount: Int = 0,
    chatCount: Int = 0,
    unreadCount: Int = 0,
) {
    NexaWorkspacePage("More", "Your workspace, people and preferences", selectedTab = 4, onTabSelected = onTabSelected, onNew = onNew) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            NexaCard(Modifier.clip(CardShape).clickable(onClick = onProfile)) {
                Column(Modifier.fillMaxWidth().padding(15.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(initialsFor(user.name), Color(0xFFECE4FF))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(user.name, fontWeight = FontWeight.Bold)
                            Text("${user.role} · ${user.email}", color = Muted, style = MaterialTheme.typography.bodySmall)
                        }
                        Icon(Icons.Default.ChevronRight, null, tint = Muted)
                    }
                    Text(
                        "$projectCount ${if (projectCount == 1) "project" else "projects"} · $memberCount ${if (memberCount == 1) "person" else "people"}",
                        Modifier.padding(top = 10.dp),
                        color = Aqua,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            Text("WORKSPACE", color = Muted, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            NexaCard {
                Column(Modifier.padding(vertical = 4.dp)) {
                    MoreRow(Icons.Default.Workspaces, "Projects", "$projectCount ${if (projectCount == 1) "project" else "projects"} · Join with a code", onProjects)
                    MoreRow(Icons.Default.Groups, "Team", "$memberCount ${if (memberCount == 1) "person" else "people"} · Manage invitations", onTeam)
                    MoreRow(Icons.Default.FolderOpen, "Files", "$fileCount ${if (fileCount == 1) "file" else "files"} shared in your projects", onFiles)
                    MoreRow(Icons.Outlined.ChatBubbleOutline, "Messages", "Project conversations", onMessages, badge = chatCount.takeIf { it > 0 }?.toString())
                    MoreRow(Icons.Default.Notifications, "Notifications", "Assignments, mentions and deadlines", onNotifications, badge = unreadCount.takeIf { it > 0 }?.toString())
                }
            }
            NexaCard {
                Column(Modifier.padding(vertical = 4.dp)) {
                    MoreRow(Icons.Default.Settings, "Profile & Settings", "Account, preferences and security", onProfile)
                }
            }
        }
    }
}

@Composable
private fun MoreRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    badge: String? = null,
) {
    Surface(onClick = onClick, color = Color.Transparent) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 54.dp).padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, null, tint = Purple, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = Muted, style = MaterialTheme.typography.bodySmall)
            }
            if (badge != null) Surface(color = Color(0xFFECE4FF), shape = CircleShape) {
                Text(badge, Modifier.padding(horizontal = 9.dp, vertical = 4.dp), color = Purple, style = MaterialTheme.typography.labelSmall)
            } else Icon(Icons.Default.ChevronRight, null, tint = Muted)
        }
    }
}

@Preview(showBackground = true, widthDp = 393, heightDp = 850)
@Composable
private fun MoreScreenPreview() {
    NexaTheme { MoreScreen({}, {}, {}, {}, {}, {}, {}, {}) }
}

