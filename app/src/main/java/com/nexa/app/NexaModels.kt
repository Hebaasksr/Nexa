package com.nexa.app

import java.time.LocalDate

/*
 * Shared data models for the NEXA app.
 * This file has no Android dependencies so the models can be reused by screens,
 * view models and plain unit tests.
 */

// ---------------------------------------------------------------------------
// Tasks
// ---------------------------------------------------------------------------

enum class TaskStatus(val title: String) {
    Todo("To Do"),
    Progress("In Progress"),
    Done("Completed"),
}

data class TaskCheck(val title: String, val checked: Boolean = false)

data class NexaTask(
    val id: String,
    val project: String,
    val title: String,
    val description: String,
    val assignee: String,
    val due: LocalDate,
    val priority: String,
    val category: String = "General",
    val status: TaskStatus = TaskStatus.Todo,
    val checklist: List<TaskCheck> = emptyList(),
    val comments: List<String> = emptyList(),
    /** Firestore ids. [project] and [assignee] hold display names resolved from these. */
    val projectId: String = "",
    val assigneeId: String? = null,
)

data class TaskFields(
    val project: String = "",
    val title: String = "",
    val description: String = "",
    val assignee: String = "",
    val due: String = "",
    val priority: String = "",
)

// ---------------------------------------------------------------------------
// Workspace: people, projects, chat, invitations
// ---------------------------------------------------------------------------

data class TeamMember(
    val name: String,
    val role: String,
    val status: String,
    val accent: Long,
    val userId: String = "",
    val email: String = "",
    /** Ids of the projects this person shares with the signed-in user. */
    val projectIds: Set<String> = emptySet(),
)

enum class InviteRole(val title: String, val permissions: String) {
    Member("Member", "Can view the project, update assigned tasks, share files, and join project conversations."),
    Admin("Admin", "Can manage members, tasks, files, and project settings."),
    Viewer("Viewer", "Can view project content and read conversations."),
}

data class ProjectChannel(
    val id: String,
    val name: String,
    val description: String = "",
    val startDate: String = "",
    val endDate: String = "",
    val teamName: String = "Product team",
    val status: String = "Active",
    val progress: Int = 0,
    val archived: Boolean = false,
    val ownerId: String = "",
    /** Code other students enter to join the project. */
    val joinCode: String = "",
    /** The signed-in user's role in this project (OWNER, ADMIN, MEMBER, VIEWER). */
    val myRole: String = "",
    val memberCount: Int = 0,
)

data class ChatMessage(
    val author: String,
    val time: String,
    val body: String,
    val attachment: String? = null,
    val senderId: String = "",
    /** Download URL of the attached file, when there is one. */
    val attachmentUrl: String? = null,
)

data class Invitation(
    val email: String,
    val role: InviteRole,
    val projectId: String,
    val note: String = "",
    val id: String = "",
    val projectName: String = "",
    val invitedBy: String = "",
)

// ---------------------------------------------------------------------------
// Account and preferences
// ---------------------------------------------------------------------------

data class UserAccount(
    val name: String,
    val email: String,
    val role: String = "Team member",
    val userId: String = "",
)

data class UserPreferences(
    val taskAlerts: Boolean = true,
    val mentions: Boolean = true,
    val emailDigest: Boolean = false,
)

// ---------------------------------------------------------------------------
// Files
// ---------------------------------------------------------------------------

enum class FileType(val title: String, val label: String) {
    Document("Documents", "DOC"),
    Image("Images", "IMG"),
    Video("Videos", "VID"),
    Other("Others", "FILE"),
}

data class ProjectFile(
    val id: String,
    val name: String,
    val sizeBytes: Long,
    val addedOn: LocalDate,
    val addedBy: String,
    val project: String,
    val type: FileType,
    /** Download URL of the file content (Cloud Storage). */
    val uri: String? = null,
    val projectId: String = "",
)

// ---------------------------------------------------------------------------
// Notifications
// ---------------------------------------------------------------------------

enum class NotificationIconType {
    TASK_ASSIGNED,
    MENTION,
    DEADLINE,
    FILE_UPDATED,
    INVITATION,
}

data class NotificationItem(
    val id: String,
    val title: String,
    val bodyText: String,
    val metadataText: String,
    val iconType: NotificationIconType,
    val isNew: Boolean = false,
    /** True for items in the "Today" section, false for "Earlier". */
    val isToday: Boolean = true,
    /** Navigation route to open when the notification is tapped. */
    val route: String? = null,
)
