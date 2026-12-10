package com.nexa.app.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue

/*
 * Firestore documents for NEXA, following the Milestone 3-A design
 * (docs/database/Team05_M3A_Database.pdf). Field names match the data dictionary.
 *
 * Mapping is written by hand (no reflection), so field names stay explicit and
 * documents written by older versions still load.
 *
 * Fields added on top of the M3A schema are marked "Extra".
 */

object Collections {
    const val USERS = "users"
    const val PROJECTS = "projects"
    const val PROJECT_MEMBERS = "projectMembers"
    const val INVITATIONS = "invitations"
    const val TASKS = "tasks"
    const val TASK_COMMENTS = "taskComments"
    const val PROJECT_FILES = "projectFiles"
    const val CHAT_MESSAGES = "chatMessages"
    const val NOTIFICATIONS = "notifications"
}

/** Enum values are saved as strings (M3A section 6). */
object ProjectStatus { const val ACTIVE = "ACTIVE"; const val ARCHIVED = "ARCHIVED" }
object MemberRole { const val OWNER = "OWNER"; const val ADMIN = "ADMIN"; const val MEMBER = "MEMBER"; const val VIEWER = "VIEWER" }
object InvitationStatus { const val PENDING = "PENDING"; const val ACCEPTED = "ACCEPTED"; const val DECLINED = "DECLINED" }
object TaskStatusValue { const val TODO = "TODO"; const val IN_PROGRESS = "IN_PROGRESS"; const val DONE = "DONE" }
object TaskPriority { const val LOW = "LOW"; const val MEDIUM = "MEDIUM"; const val HIGH = "HIGH" }

/** users/{userId} — userId is the Firebase Auth UID. */
data class User(
    val userId: String,
    val fullName: String,
    val email: String,
    val photoUrl: String? = null,
    val createdAt: Timestamp? = null,
) {
    fun toMap(): Map<String, Any?> = mapOf(
        "userId" to userId,
        "fullName" to fullName,
        "email" to email,
        "photoUrl" to photoUrl,
        "createdAt" to (createdAt ?: FieldValue.serverTimestamp()),
    )
}

/** projects/{projectId} */
data class Project(
    val projectId: String,
    val ownerId: String,
    val name: String,
    val description: String? = null,
    val startDate: Timestamp? = null,
    val endDate: Timestamp? = null,
    val joinCode: String,
    val status: String = ProjectStatus.ACTIVE,
) {
    fun toMap(): Map<String, Any?> = mapOf(
        "projectId" to projectId,
        "ownerId" to ownerId,
        "name" to name,
        "description" to description,
        "startDate" to startDate,
        "endDate" to endDate,
        "joinCode" to joinCode,
        "status" to status,
    )
}

/** projectMembers/{projectId_userId} */
data class ProjectMember(
    val membershipId: String,
    val projectId: String,
    val userId: String,
    val role: String = MemberRole.MEMBER,
    val joinedAt: Timestamp? = null,
    /** Extra: set when the membership comes from an invitation, so security rules can verify the role. */
    val invitationId: String? = null,
) {
    fun toMap(): Map<String, Any?> = buildMap {
        put("membershipId", membershipId)
        put("projectId", projectId)
        put("userId", userId)
        put("role", role)
        put("joinedAt", joinedAt ?: FieldValue.serverTimestamp())
        if (invitationId != null) put("invitationId", invitationId)
    }

    companion object {
        fun idFor(projectId: String, userId: String) = "${projectId}_$userId"
    }
}

/** invitations/{invitationId} */
data class Invitation(
    val invitationId: String,
    val projectId: String,
    val invitedById: String,
    val email: String,
    val role: String = MemberRole.MEMBER,
    val note: String? = null,
    val status: String = InvitationStatus.PENDING,
    val createdAt: Timestamp? = null,
    /** Extra: the invited student is not a member yet, so they cannot read the project document. */
    val projectName: String = "",
    /** Extra: shown to the invited student ("Ghaida invited you"). */
    val invitedByName: String = "",
) {
    fun toMap(): Map<String, Any?> = mapOf(
        "invitationId" to invitationId,
        "projectId" to projectId,
        "invitedById" to invitedById,
        "email" to email,
        "role" to role,
        "note" to note,
        "status" to status,
        "createdAt" to (createdAt ?: FieldValue.serverTimestamp()),
        "projectName" to projectName,
        "invitedByName" to invitedByName,
    )
}

/** Extra: one acceptance-checklist entry, stored inside the task document. */
data class ChecklistItem(val title: String, val checked: Boolean = false) {
    fun toMap(): Map<String, Any> = mapOf("title" to title, "checked" to checked)
}

/** tasks/{taskId} */
data class Task(
    val taskId: String,
    val projectId: String,
    val assigneeId: String? = null,
    val title: String,
    val description: String? = null,
    val dueDate: Timestamp? = null,
    val priority: String = TaskPriority.MEDIUM,
    val status: String = TaskStatusValue.TODO,
    val createdAt: Timestamp? = null,
    /** Extra: label shown on task cards (e.g. "Frontend"). */
    val category: String = "General",
    /** Extra: acceptance checklist shown on Task Details. */
    val checklist: List<ChecklistItem> = emptyList(),
) {
    fun toMap(): Map<String, Any?> = mapOf(
        "taskId" to taskId,
        "projectId" to projectId,
        "assigneeId" to assigneeId,
        "title" to title,
        "description" to description,
        "dueDate" to dueDate,
        "priority" to priority,
        "status" to status,
        "createdAt" to (createdAt ?: FieldValue.serverTimestamp()),
        "category" to category,
        "checklist" to checklist.map { it.toMap() },
    )
}

/** taskComments/{commentId} */
data class TaskComment(
    val commentId: String,
    val taskId: String,
    val authorId: String,
    val content: String,
    val createdAt: Timestamp? = null,
    /** Extra: lets security rules and queries check project membership directly. */
    val projectId: String = "",
) {
    fun toMap(): Map<String, Any?> = mapOf(
        "commentId" to commentId,
        "taskId" to taskId,
        "authorId" to authorId,
        "content" to content,
        "createdAt" to (createdAt ?: FieldValue.serverTimestamp()),
        "projectId" to projectId,
    )
}

/** projectFiles/{fileId}; file content in Storage at projects/{projectId}/files/{fileId} */
data class ProjectFile(
    val fileId: String,
    val projectId: String,
    val uploadedById: String,
    val fileName: String,
    val storageUrl: String,
    val uploadedAt: Timestamp? = null,
    /** Extra: shown in the file list. */
    val sizeBytes: Long = 0L,
    /** Extra: MIME type reported by the device. */
    val contentType: String? = null,
) {
    fun toMap(): Map<String, Any?> = mapOf(
        "fileId" to fileId,
        "projectId" to projectId,
        "uploadedById" to uploadedById,
        "fileName" to fileName,
        "storageUrl" to storageUrl,
        "uploadedAt" to (uploadedAt ?: FieldValue.serverTimestamp()),
        "sizeBytes" to sizeBytes,
        "contentType" to contentType,
    )
}

/** chatMessages/{messageId} */
data class ChatMessage(
    val messageId: String,
    val projectId: String,
    val senderId: String,
    val attachmentFileId: String? = null,
    val body: String,
    val sentAt: Timestamp? = null,
) {
    fun toMap(): Map<String, Any?> = mapOf(
        "messageId" to messageId,
        "projectId" to projectId,
        "senderId" to senderId,
        "attachmentFileId" to attachmentFileId,
        "body" to body,
        "sentAt" to (sentAt ?: FieldValue.serverTimestamp()),
    )
}

/** notifications/{notificationId} */
data class Notification(
    val notificationId: String,
    val userId: String,
    val projectId: String,
    val title: String,
    val body: String,
    val isRead: Boolean = false,
    val createdAt: Timestamp? = null,
) {
    fun toMap(): Map<String, Any?> = mapOf(
        "notificationId" to notificationId,
        "userId" to userId,
        "projectId" to projectId,
        "title" to title,
        "body" to body,
        "isRead" to isRead,
        "createdAt" to (createdAt ?: FieldValue.serverTimestamp()),
    )
}

// ---------------------------------------------------------------------------
// Reading documents. Each returns null when a required field is missing.
// ---------------------------------------------------------------------------

private fun DocumentSnapshot.str(field: String): String? = getString(field)

/** Reads a timestamp; a server timestamp still being written reads as "now" instead of null. */
private fun DocumentSnapshot.ts(field: String): Timestamp? =
    getTimestamp(field, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

fun DocumentSnapshot.toUser(): User? {
    return User(
        userId = str("userId") ?: id,
        fullName = str("fullName") ?: return null,
        email = str("email").orEmpty(),
        photoUrl = str("photoUrl"),
        createdAt = ts("createdAt"),
    )
}

fun DocumentSnapshot.toProject(): Project? {
    return Project(
        projectId = str("projectId") ?: id,
        ownerId = str("ownerId").orEmpty(),
        name = str("name") ?: return null,
        description = str("description"),
        startDate = ts("startDate"),
        endDate = ts("endDate"),
        joinCode = str("joinCode").orEmpty(),
        status = str("status") ?: ProjectStatus.ACTIVE,
    )
}

fun DocumentSnapshot.toProjectMember(): ProjectMember? {
    return ProjectMember(
        membershipId = str("membershipId") ?: id,
        projectId = str("projectId") ?: return null,
        userId = str("userId") ?: return null,
        role = str("role") ?: MemberRole.MEMBER,
        joinedAt = ts("joinedAt"),
        invitationId = str("invitationId"),
    )
}

fun DocumentSnapshot.toInvitation(): Invitation? {
    return Invitation(
        invitationId = str("invitationId") ?: id,
        projectId = str("projectId") ?: return null,
        invitedById = str("invitedById").orEmpty(),
        email = str("email") ?: return null,
        role = str("role") ?: MemberRole.MEMBER,
        note = str("note"),
        status = str("status") ?: InvitationStatus.PENDING,
        createdAt = ts("createdAt"),
        projectName = str("projectName").orEmpty(),
        invitedByName = str("invitedByName").orEmpty(),
    )
}

fun DocumentSnapshot.toTask(): Task? {
    @Suppress("UNCHECKED_CAST")
    val checklist = (get("checklist") as? List<Map<String, Any?>>).orEmpty().mapNotNull { entry ->
        val title = entry["title"] as? String ?: return@mapNotNull null
        ChecklistItem(title, entry["checked"] as? Boolean ?: false)
    }
    return Task(
        taskId = str("taskId") ?: id,
        projectId = str("projectId") ?: return null,
        assigneeId = str("assigneeId"),
        title = str("title") ?: return null,
        description = str("description"),
        dueDate = ts("dueDate"),
        priority = str("priority") ?: TaskPriority.MEDIUM,
        status = str("status") ?: TaskStatusValue.TODO,
        createdAt = ts("createdAt"),
        category = str("category") ?: "General",
        checklist = checklist,
    )
}

fun DocumentSnapshot.toTaskComment(): TaskComment? {
    return TaskComment(
        commentId = str("commentId") ?: id,
        taskId = str("taskId") ?: return null,
        authorId = str("authorId").orEmpty(),
        content = str("content") ?: return null,
        createdAt = ts("createdAt"),
        projectId = str("projectId").orEmpty(),
    )
}

fun DocumentSnapshot.toProjectFile(): ProjectFile? {
    return ProjectFile(
        fileId = str("fileId") ?: id,
        projectId = str("projectId") ?: return null,
        uploadedById = str("uploadedById").orEmpty(),
        fileName = str("fileName") ?: return null,
        storageUrl = str("storageUrl").orEmpty(),
        uploadedAt = ts("uploadedAt"),
        sizeBytes = getLong("sizeBytes") ?: 0L,
        contentType = str("contentType"),
    )
}

fun DocumentSnapshot.toChatMessage(): ChatMessage? {
    return ChatMessage(
        messageId = str("messageId") ?: id,
        projectId = str("projectId") ?: return null,
        senderId = str("senderId").orEmpty(),
        attachmentFileId = str("attachmentFileId"),
        body = str("body").orEmpty(),
        sentAt = ts("sentAt"),
    )
}

fun DocumentSnapshot.toNotification(): Notification? {
    return Notification(
        notificationId = str("notificationId") ?: id,
        userId = str("userId") ?: return null,
        projectId = str("projectId").orEmpty(),
        title = str("title") ?: return null,
        body = str("body").orEmpty(),
        isRead = getBoolean("isRead") ?: false,
        createdAt = ts("createdAt"),
    )
}
