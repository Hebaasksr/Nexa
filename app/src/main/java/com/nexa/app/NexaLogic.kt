package com.nexa.app

import java.security.MessageDigest
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/*
 * Plain Kotlin helpers shared by the screens and view models.
 * No Android dependencies, so these can be unit tested on the JVM.
 */

internal val shortDate: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)
internal val longDate: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM dd, yyyy", Locale.ENGLISH)
internal val headerDate: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.ENGLISH)
internal val monthYear: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)

// ---------------------------------------------------------------------------
// Project progress
// ---------------------------------------------------------------------------

/** How far a single task is, from 0 to 100. */
internal fun taskProgressPercent(task: NexaTask): Int = when (task.status) {
    TaskStatus.Done -> 100
    TaskStatus.Todo -> 0
    TaskStatus.Progress -> if (task.checklist.isEmpty()) {
        50
    } else {
        25 + task.checklist.count { it.checked } * 50 / task.checklist.size
    }
}

/** Tasks of a project: matched by Firestore id, or by name for tasks without one. */
internal fun tasksForProject(project: ProjectChannel, tasks: List<NexaTask>): List<NexaTask> =
    tasks.filter {
        if (it.projectId.isNotEmpty()) it.projectId == project.id
        else it.project.trim().equals(project.name.trim(), ignoreCase = true)
    }

/**
 * Returns a copy of the project whose progress and status reflect its tasks.
 * Projects without tasks keep their stored values.
 */
internal fun ProjectChannel.withStats(tasks: List<NexaTask>): ProjectChannel {
    val own = tasksForProject(this, tasks)
    if (own.isEmpty()) return if (archived) copy(status = "Archived") else this
    val percent = own.sumOf { taskProgressPercent(it) } / own.size
    val allDone = own.all { it.status == TaskStatus.Done }
    val newStatus = when {
        archived -> "Archived"
        allDone -> "Completed"
        percent >= 75 -> "Near Done"
        status in setOf("Completed", "Near Done", "Archived") -> "In Progress"
        else -> status
    }
    return copy(progress = percent, status = newStatus)
}

// ---------------------------------------------------------------------------
// Notifications
// ---------------------------------------------------------------------------

/**
 * Deadline reminders computed on the device from the task list: overdue tasks and tasks due today
 * that are assigned to [userName] or to nobody. Ids are stable so read state can be remembered.
 * (Assignments, comments and mentions are stored as Firestore notifications instead.)
 */
internal fun deadlineNotifications(
    tasks: List<NexaTask>,
    userName: String,
    readIds: Set<String>,
    today: LocalDate,
    taskRoute: (String) -> String,
    preferences: UserPreferences = UserPreferences(),
): List<NotificationItem> {
    if (!preferences.taskAlerts) return emptyList()
    val mine = tasks.filter {
        it.status != TaskStatus.Done &&
            (it.assignee.isBlank() || it.assignee.trim().equals(userName.trim(), ignoreCase = true))
    }
    val items = mutableListOf<NotificationItem>()
    mine.filter { it.due.isBefore(today) }.forEach { task ->
        items += NotificationItem(
            id = "overdue-${task.id}-${task.due}",
            title = "Task overdue",
            bodyText = "${task.title} was due ${task.due.format(shortDate)}. Status: ${task.status.title}.",
            metadataText = "${task.project} · ${task.due.format(shortDate)} ›",
            iconType = NotificationIconType.DEADLINE,
            route = taskRoute(task.id),
        )
    }
    mine.filter { it.due == today }.forEach { task ->
        items += NotificationItem(
            id = "due-${task.id}-${task.due}",
            title = "Deadline today",
            bodyText = "${task.title} is due today. Status: ${task.status.title}.",
            metadataText = "${task.project} · Today ›",
            iconType = NotificationIconType.DEADLINE,
            route = taskRoute(task.id),
        )
    }
    return items.map { it.copy(isNew = it.id !in readIds) }
}

/** One notification per pending invitation sent to the signed-in user. */
internal fun invitationNotifications(
    invitations: List<Invitation>,
    readIds: Set<String>,
    route: String,
): List<NotificationItem> = invitations.map { invitation ->
    val id = "invite-${invitation.id.ifBlank { invitation.projectId + invitation.email }}"
    NotificationItem(
        id = id,
        title = "You're invited to ${invitation.projectName.ifBlank { "a project" }}",
        bodyText = buildString {
            append(invitation.invitedBy.ifBlank { "A teammate" })
            append(" invited you as ${invitation.role.title}.")
            if (invitation.note.isNotBlank()) append(" “${invitation.note}”")
        },
        metadataText = "Open Projects to accept or decline ›",
        iconType = NotificationIconType.INVITATION,
        isNew = id !in readIds,
        route = route,
    )
}

/** Names mentioned in a chat message as @FirstName, matched against [names]. */
internal fun mentionedNames(body: String, names: List<String>): List<String> =
    names.filter { name ->
        val first = name.trim().substringBefore(" ")
        first.isNotBlank() && Regex("@${Regex.escape(first)}\\b", RegexOption.IGNORE_CASE).containsMatchIn(body)
    }

/** Random code students type to join a project, e.g. "K7Q2MX". Avoids look-alike characters. */
internal fun newJoinCode(random: java.util.Random = java.security.SecureRandom()): String {
    val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    return (1..6).map { alphabet[random.nextInt(alphabet.length)] }.joinToString("")
}

// ---------------------------------------------------------------------------
// Calendar
// ---------------------------------------------------------------------------

/** Cells for a month grid that starts on Sunday. Blank leading cells are null. */
internal fun monthGrid(month: YearMonth): List<LocalDate?> {
    val first = month.atDay(1)
    // DayOfWeek: MONDAY = 1 ... SUNDAY = 7. Sunday-first offset:
    val leading = first.dayOfWeek.value % 7
    return List(leading) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
}

/** The Sunday-to-Saturday week that contains [date]. */
internal fun weekOf(date: LocalDate): List<LocalDate> {
    val sunday = date.minusDays((date.dayOfWeek.value % 7).toLong())
    return (0L until 7L).map { sunday.plusDays(it) }
}

// ---------------------------------------------------------------------------
// Search
// ---------------------------------------------------------------------------

/** Splits [text] around the first case-insensitive match of [query]. */
internal fun highlightParts(text: String, query: String): Triple<String, String, String> {
    val q = query.trim()
    if (q.isEmpty()) return Triple(text, "", "")
    val index = text.indexOf(q, ignoreCase = true)
    if (index < 0) return Triple(text, "", "")
    return Triple(text.substring(0, index), text.substring(index, index + q.length), text.substring(index + q.length))
}

internal fun matches(query: String, vararg fields: String): Boolean {
    val q = query.trim()
    return q.isNotEmpty() && fields.any { it.contains(q, ignoreCase = true) }
}

// ---------------------------------------------------------------------------
// Accounts
// ---------------------------------------------------------------------------

internal fun isStrongPassword(password: String): Boolean =
    password.length >= 8 && password.any { it.isUpperCase() } && password.any { it.isDigit() }

private val EMAIL_PATTERN = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

internal fun isValidEmail(email: String): Boolean = EMAIL_PATTERN.matches(email.trim())

/** Salted SHA-256 hash. Accounts are stored on the device only. */
internal fun hashPassword(email: String, password: String): String {
    val digest = MessageDigest.getInstance("SHA-256")
        .digest("nexa:${email.trim().lowercase()}:$password".toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
}

// ---------------------------------------------------------------------------
// Files
// ---------------------------------------------------------------------------

internal fun formatFileSize(bytes: Long): String = when {
    bytes <= 0 -> "—"
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> String.format(Locale.ENGLISH, "%.1f KB", bytes / 1024.0)
    bytes < 1024L * 1024 * 1024 -> String.format(Locale.ENGLISH, "%.1f MB", bytes / (1024.0 * 1024))
    else -> String.format(Locale.ENGLISH, "%.1f GB", bytes / (1024.0 * 1024 * 1024))
}

internal fun fileTypeFor(mimeType: String?, name: String): FileType {
    val mime = mimeType.orEmpty().lowercase()
    val ext = name.substringAfterLast('.', "").lowercase()
    return when {
        mime.startsWith("image/") || ext in setOf("png", "jpg", "jpeg", "gif", "webp", "heic", "svg", "fig") -> FileType.Image
        mime.startsWith("video/") || ext in setOf("mp4", "mov", "mkv", "webm", "3gp") -> FileType.Video
        mime.startsWith("text/") || mime == "application/pdf" || mime.contains("word") ||
            mime.contains("presentation") || mime.contains("spreadsheet") || mime.contains("document") ||
            ext in setOf("pdf", "doc", "docx", "txt", "md", "ppt", "pptx", "xls", "xlsx", "csv", "key") -> FileType.Document
        else -> FileType.Other
    }
}
