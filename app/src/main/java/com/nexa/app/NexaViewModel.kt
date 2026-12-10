@file:OptIn(ExperimentalCoroutinesApi::class)

package com.nexa.app

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.nexa.app.data.AuthRepository
import com.nexa.app.data.ChatRepository
import com.nexa.app.data.DataErrors
import com.nexa.app.data.DemoSeeder
import com.nexa.app.data.FileRepository
import com.nexa.app.data.NotificationRepository
import com.nexa.app.data.ProjectRepository
import com.nexa.app.data.model.InvitationStatus
import com.nexa.app.data.model.MemberRole
import com.nexa.app.data.model.Notification
import com.nexa.app.data.model.Project
import com.nexa.app.data.model.ProjectMember
import com.nexa.app.data.model.ProjectStatus
import com.nexa.app.data.model.User
import com.nexa.app.data.toLocalDate
import com.nexa.app.data.toLocalDateTime
import com.nexa.app.data.toTimestamp
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import com.nexa.app.data.model.ChatMessage as ChatMessageDoc
import com.nexa.app.data.model.Invitation as InvitationDoc
import com.nexa.app.data.model.ProjectFile as ProjectFileDoc

/** Everything the screens show, built from Firestore plus a few on-device settings. */
data class NexaUiState(
    val members: List<TeamMember> = emptyList(),
    val projects: List<ProjectChannel> = emptyList(),
    val messages: Map<String, List<ChatMessage>> = emptyMap(),
    /** Pending invitations sent for the user's projects (Team screen). */
    val invitations: List<Invitation> = emptyList(),
    /** Pending invitations sent to the signed-in user (accept / decline). */
    val myInvitations: List<Invitation> = emptyList(),
    val files: List<ProjectFile> = emptyList(),
    /** The signed-in user, or null when nobody is signed in. */
    val user: UserAccount? = null,
    val preferences: UserPreferences = UserPreferences(),
    /** Read state of reminders computed on the device (deadlines, invitations). */
    val readNotificationIds: Set<String> = emptySet(),
    /** Notifications stored in Firestore (assignments, comments, mentions). */
    val remoteNotifications: List<NotificationItem> = emptyList(),
    /** True until the first data for the signed-in user has loaded. */
    val loading: Boolean = false,
)

private data class LocalSettings(val preferences: UserPreferences, val readIds: Set<String>)

private data class Session(
    val uid: String,
    val email: String,
    val displayName: String,
    val profile: User?,
    val memberships: List<ProjectMember>,
)

/** What the workspace listeners depend on; they restart only when this changes. */
private data class WorkspaceKey(val uid: String, val email: String, val projectIds: List<String>)

private data class Workspace(
    val key: WorkspaceKey,
    val projects: List<Project>,
    val memberships: List<ProjectMember>,
    val users: List<User>,
    val invitations: List<InvitationDoc>,
    val myInvitations: List<InvitationDoc>,
    val messages: List<ChatMessageDoc>,
    val files: List<ProjectFileDoc>,
    val notifications: List<Notification>,
)

private data class ProjectSide(
    val projects: List<Project>,
    val memberships: List<ProjectMember>,
    val users: List<User>,
    val invitations: List<InvitationDoc>,
    val myInvitations: List<InvitationDoc>,
)

private data class ContentSide(
    val messages: List<ChatMessageDoc>,
    val files: List<ProjectFileDoc>,
    val notifications: List<Notification>,
)

/**
 * Workspace state backed by Firebase: Authentication for accounts and Cloud Firestore for
 * projects, members, invitations, chat, files and notifications (Milestone 3-A design).
 */
class NexaViewModel(application: Application) : AndroidViewModel(application) {
    private val auth = AuthRepository()
    private val projectRepo = ProjectRepository()
    private val fileRepo = FileRepository()
    private val chatRepo = ChatRepository()
    private val notificationRepo = NotificationRepository()
    private val seeder = DemoSeeder()
    private val settings = application.getSharedPreferences("nexa_settings", 0)
    private val local = MutableStateFlow(LocalSettings(loadPreferences(), loadReadIds()))

    /** Error messages from Firestore and Storage, for the snackbar. */
    val errors: SharedFlow<String> = DataErrors.messages

    private val firebaseUser: StateFlow<FirebaseUser?> =
        auth.authState().stateIn(viewModelScope, SharingStarted.Eagerly, auth.currentUser)

    private val session: Flow<Session?> = firebaseUser.flatMapLatest { user ->
        if (user == null) {
            flowOf(null)
        } else {
            combine(auth.getUser(user.uid), projectRepo.myMemberships(user.uid)) { profile, memberships ->
                Session(user.uid, user.email.orEmpty().lowercase(), user.displayName.orEmpty(), profile, memberships)
            }
        }
    }

    private val workspaceKey: Flow<WorkspaceKey?> = session
        .map { s -> s?.let { WorkspaceKey(it.uid, it.email, it.memberships.map { m -> m.projectId }.distinct().sorted()) } }
        .distinctUntilChanged()

    private val workspace: Flow<Workspace?> = workspaceKey.flatMapLatest { s ->
        if (s == null) {
            flowOf(null)
        } else {
            val ids = s.projectIds
            val people = projectRepo.membersOf(ids).flatMapLatest { memberships ->
                projectRepo.users(memberships.map { it.userId } + s.uid).map { users -> memberships to users }
            }
            val projectSide = combine(
                projectRepo.projects(ids),
                people,
                projectRepo.invitationsFor(ids),
                projectRepo.invitationsTo(s.email),
            ) { projects, (memberships, users), invitations, mine ->
                ProjectSide(projects, memberships, users, invitations, mine)
            }
            val contentSide = combine(
                chatRepo.messagesForProjects(ids),
                fileRepo.filesForProjects(ids),
                notificationRepo.forUser(s.uid),
            ) { messages, files, notifications -> ContentSide(messages, files, notifications) }

            combine(projectSide, contentSide) { p, c ->
                Workspace(s, p.projects, p.memberships, p.users, p.invitations, p.myInvitations, c.messages, c.files, c.notifications)
            }
        }
    }

    val state: StateFlow<NexaUiState> = combine(firebaseUser, session, workspace, local) { user, s, ws, localSettings ->
        when {
            user == null -> NexaUiState(preferences = localSettings.preferences, readNotificationIds = localSettings.readIds)
            s == null || ws == null || s.uid != user.uid || ws.key.uid != user.uid -> NexaUiState(
                user = user.toAccount(),
                preferences = localSettings.preferences,
                readNotificationIds = localSettings.readIds,
                loading = true,
            )
            else -> buildState(s, ws, localSettings)
        }
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        NexaUiState(
            user = auth.currentUser?.toAccount(),
            preferences = local.value.preferences,
            readNotificationIds = local.value.readIds,
            loading = auth.currentUser != null,
        ),
    )

    private val myId: String? get() = firebaseUser.value?.uid
    private val myName: String get() = state.value.user?.name ?: "A teammate"

    // -----------------------------------------------------------------------
    // Account (Firebase Authentication). Callbacks get an error message, or null on success.
    // -----------------------------------------------------------------------

    fun signIn(email: String, password: String, onResult: (String?) -> Unit) {
        if (email.isBlank() || password.isBlank()) return onResult("Enter your email and password.")
        viewModelScope.launch {
            val error = runCatching { auth.signIn(email, password) }.exceptionOrNull()
            onResult(error?.let { AuthRepository.friendlyMessage(it) })
        }
    }

    fun signUp(name: String, email: String, password: String, onResult: (String?) -> Unit) {
        val problem = when {
            name.isBlank() || email.isBlank() || password.isBlank() -> "Complete the required fields."
            !isValidEmail(email) -> "Enter a valid email address."
            !isStrongPassword(password) -> "Use at least 8 characters, including a number and an uppercase letter."
            else -> null
        }
        if (problem != null) return onResult(problem)
        viewModelScope.launch {
            val error = runCatching { auth.signUp(name, email, password) }.exceptionOrNull()
            onResult(error?.let { AuthRepository.friendlyMessage(it) })
        }
    }

    fun sendPasswordReset(email: String, onResult: (String?) -> Unit) {
        if (!isValidEmail(email)) return onResult("Enter your account email.")
        viewModelScope.launch {
            val error = runCatching { auth.sendPasswordReset(email) }.exceptionOrNull()
            // For privacy, an unknown email is reported as success too.
            val code = (error as? FirebaseAuthException)?.errorCode
            onResult(if (error == null || code == "ERROR_USER_NOT_FOUND") null else AuthRepository.friendlyMessage(error))
        }
    }

    fun changePassword(current: String, new: String, onResult: (String?) -> Unit) {
        if (current.isBlank()) return onResult("Enter your current password.")
        if (!isStrongPassword(new)) return onResult("Use at least 8 characters, including a number and an uppercase letter.")
        viewModelScope.launch {
            val error = runCatching { auth.changePassword(current, new) }.exceptionOrNull()
            onResult(error?.let { AuthRepository.friendlyMessage(it) })
        }
    }

    fun updateProfile(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            runCatching { auth.updateProfile(name) }.onFailure { DataErrors.report("Saving your profile", it) }
        }
    }

    fun signOut() = auth.signOut()

    /**
     * Deletes the account. Follows the M3A rules: memberships are removed (CASCADE), but an
     * owner of projects cannot be deleted (RESTRICT), so those projects block deletion.
     */
    fun deleteAccount(password: String, onResult: (String?) -> Unit) {
        val uid = myId ?: return onResult("Sign in first.")
        val owned = state.value.projects.count { it.ownerId == uid }
        if (owned > 0) {
            return onResult("You own $owned project${if (owned == 1) "" else "s"}. Projects need an owner, so this account can't be deleted yet.")
        }
        if (password.isBlank()) return onResult("Enter your password to confirm.")
        val projectIds = state.value.projects.map { it.id }
        viewModelScope.launch {
            val error = runCatching {
                projectIds.forEach { projectRepo.leaveProject(it, uid) }
                auth.deleteAccount(password)
            }.exceptionOrNull()
            onResult(error?.let { AuthRepository.friendlyMessage(it) })
        }
    }

    fun setPreferences(preferences: UserPreferences) {
        local.update { it.copy(preferences = preferences) }
        settings.edit()
            .putBoolean("taskAlerts", preferences.taskAlerts)
            .putBoolean("mentions", preferences.mentions)
            .putBoolean("emailDigest", preferences.emailDigest)
            .apply()
    }

    // -----------------------------------------------------------------------
    // Notifications
    // -----------------------------------------------------------------------

    fun markNotificationsRead(items: Collection<NotificationItem>) {
        val remoteIds = state.value.remoteNotifications.map { it.id }.toSet()
        val (remote, onDevice) = items.partition { it.id in remoteIds }
        notificationRepo.markRead(remote.filter { it.isNew }.map { it.id })
        if (onDevice.isNotEmpty()) {
            local.update { it.copy(readIds = it.readIds + onDevice.map { item -> item.id }) }
            settings.edit().putStringSet("readIds", local.value.readIds).apply()
        }
    }

    // -----------------------------------------------------------------------
    // Projects and team
    // -----------------------------------------------------------------------

    /** Creates or updates a project. Returns null when the name is empty or already used. */
    fun saveProject(id: String?, name: String, description: String, start: LocalDate?, end: LocalDate?): ProjectChannel? {
        val uid = myId ?: return null
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return null
        if (state.value.projects.any { it.id != id && it.name.trim().equals(cleanName, ignoreCase = true) }) return null
        return if (id == null) {
            val project = projectRepo.createProject(uid, cleanName, description, start?.toTimestamp(), end?.toTimestamp())
            ProjectChannel(
                id = project.projectId,
                name = project.name,
                description = project.description.orEmpty(),
                startDate = start?.format(longDate).orEmpty(),
                endDate = end?.format(longDate).orEmpty(),
                ownerId = uid,
                joinCode = project.joinCode,
                myRole = MemberRole.OWNER,
                memberCount = 1,
            )
        } else {
            val existing = state.value.projects.firstOrNull { it.id == id } ?: return null
            projectRepo.updateProject(id, cleanName, description, start?.toTimestamp(), end?.toTimestamp())
            existing.copy(
                name = cleanName,
                description = description.trim(),
                startDate = start?.format(longDate).orEmpty(),
                endDate = end?.format(longDate).orEmpty(),
            )
        }
    }

    fun setArchived(projectId: String, archived: Boolean) = projectRepo.archiveProject(projectId, archived)

    fun leaveProject(projectId: String) {
        val uid = myId ?: return
        projectRepo.leaveProject(projectId, uid)
    }

    /** Callback gets a message to show: "Joined …" or the reason it failed. */
    fun joinByCode(code: String, onResult: (String) -> Unit) {
        val uid = myId ?: return onResult("Sign in first.")
        val clean = code.trim().uppercase()
        if (clean.length < 4) return onResult("Enter the project's join code.")
        if (state.value.projects.any { it.joinCode == clean }) return onResult("You're already in this project.")
        viewModelScope.launch {
            val result = runCatching { projectRepo.joinByCode(clean, uid) }
            onResult(
                result.fold(
                    onSuccess = { name -> if (name == null) "No project uses the code $clean." else "Joined $name" },
                    onFailure = { "Couldn't join: ${it.message}" },
                ),
            )
        }
    }

    fun invite(email: String, role: InviteRole, projectId: String, note: String = ""): Boolean {
        val uid = myId ?: return false
        val address = email.trim().lowercase()
        if (!isValidEmail(address)) return false
        val current = state.value
        val project = current.projects.firstOrNull { it.id == projectId } ?: return false
        val alreadyInvited = current.invitations.any { it.projectId == projectId && it.email.equals(address, ignoreCase = true) }
        val alreadyMember = current.members.any { projectId in it.projectIds && it.email.equals(address, ignoreCase = true) }
        if (alreadyInvited || alreadyMember) return false
        projectRepo.sendInvitation(projectId, project.name, uid, myName, address, role.toRoleValue(), note)
        return true
    }

    fun revoke(invitation: Invitation) = projectRepo.revokeInvitation(invitation.id)

    fun acceptInvitation(invitation: Invitation, onResult: (String?) -> Unit) {
        val uid = myId ?: return onResult("Sign in first.")
        viewModelScope.launch {
            val error = runCatching {
                projectRepo.acceptInvitation(
                    InvitationDoc(invitation.id, invitation.projectId, "", invitation.email, invitation.role.toRoleValue()),
                    uid,
                )
            }.exceptionOrNull()
            onResult(error?.let { "Couldn't accept: ${it.message}" })
        }
    }

    fun declineInvitation(invitation: Invitation) = projectRepo.declineInvitation(invitation.id)

    /** Writes the sample projects and tasks for the signed-in user. */
    fun loadSampleData(onResult: (String?) -> Unit) {
        val uid = myId ?: return onResult("Sign in first.")
        viewModelScope.launch {
            val error = runCatching { seeder.seedDemoData(uid) }.exceptionOrNull()
            onResult(error?.let { "Couldn't add sample projects: ${it.message}" })
        }
    }

    // -----------------------------------------------------------------------
    // Chat and files
    // -----------------------------------------------------------------------

    /** Sends a message; an attachment is uploaded to Storage first and linked by its fileId. */
    fun send(projectId: String, body: String, attachment: Uri?) {
        val uid = myId ?: return
        val text = body.trim()
        if (text.isEmpty() && attachment == null) return
        val author = myName
        val resolver = getApplication<Application>().contentResolver
        viewModelScope.launch {
            var fileId: String? = null
            if (attachment != null) {
                val upload = runCatching { fileRepo.uploadFile(projectId, uid, attachment, resolver) }
                val uploaded = upload.getOrNull()
                if (uploaded == null) {
                    DataErrors.report("Uploading the attachment", upload.exceptionOrNull() ?: IllegalStateException("Upload failed"))
                    return@launch
                }
                fileId = uploaded.fileId
            }
            chatRepo.sendMessage(projectId, uid, text, fileId)

            val teammates = state.value.members.filter { projectId in it.projectIds && it.userId != uid }
            mentionedNames(text, teammates.map { it.name }).forEach { mentioned ->
                teammates.firstOrNull { it.name == mentioned }?.let { member ->
                    notificationRepo.notify(member.userId, projectId, "$author mentioned you", text)
                }
            }
        }
    }

    fun addFile(uri: Uri, projectId: String, onResult: (String?) -> Unit) {
        val uid = myId ?: return onResult("Sign in first.")
        val resolver = getApplication<Application>().contentResolver
        viewModelScope.launch {
            val error = runCatching { fileRepo.uploadFile(projectId, uid, uri, resolver) }.exceptionOrNull()
            onResult(error?.let { "Upload failed: ${it.message}" })
        }
    }

    fun removeFile(file: ProjectFile) {
        viewModelScope.launch {
            runCatching { fileRepo.deleteFile(ProjectFileDoc(file.id, file.projectId, "", file.name, file.uri.orEmpty())) }
                .onFailure { DataErrors.report("Removing the file", it) }
        }
    }

    // -----------------------------------------------------------------------
    // Building the UI state
    // -----------------------------------------------------------------------

    private fun buildState(s: Session, ws: Workspace, localSettings: LocalSettings): NexaUiState {
        val myDisplayName = s.profile?.fullName?.takeIf { it.isNotBlank() }
            ?: s.displayName.ifBlank { s.email.substringBefore("@") }
        val names: Map<String, String> = ws.users.associate { it.userId to it.fullName } + (s.uid to myDisplayName)
        fun nameOf(userId: String?): String = userId?.let { names[it] } ?: "Former member"

        val myRoles = s.memberships.associate { it.projectId to it.role }
        val membersByProject = ws.memberships.groupBy { it.projectId }

        val projects = ws.projects
            .filter { it.projectId in myRoles }
            .map { p ->
                val count = membersByProject[p.projectId].orEmpty().map { it.userId }.distinct().size.coerceAtLeast(1)
                val archived = p.status == ProjectStatus.ARCHIVED
                ProjectChannel(
                    id = p.projectId,
                    name = p.name,
                    description = p.description.orEmpty(),
                    startDate = p.startDate?.toLocalDate()?.format(longDate).orEmpty(),
                    endDate = p.endDate?.toLocalDate()?.format(longDate).orEmpty(),
                    teamName = "$count ${if (count == 1) "member" else "members"}",
                    status = if (archived) "Archived" else "Active",
                    archived = archived,
                    ownerId = p.ownerId,
                    joinCode = p.joinCode,
                    myRole = myRoles[p.projectId].orEmpty(),
                    memberCount = count,
                )
            }
            .sortedBy { it.name.lowercase() }
        val projectNames = projects.associate { it.id to it.name }

        val members = ws.memberships
            .filter { it.projectId in projectNames }
            .groupBy { it.userId }
            .map { (userId, memberships) ->
                val topRole = memberships.map { it.role }.minByOrNull { rolePriority(it) } ?: MemberRole.MEMBER
                val email = ws.users.firstOrNull { it.userId == userId }?.email.orEmpty()
                TeamMember(
                    name = nameOf(userId),
                    role = email,
                    status = if (userId == s.uid) "You · ${roleTitle(topRole)}" else roleTitle(topRole),
                    accent = accentFor(userId),
                    userId = userId,
                    email = email,
                    projectIds = memberships.map { it.projectId }.toSet(),
                )
            }
            .sortedWith(compareBy<TeamMember>({ it.userId != s.uid }, { it.name.lowercase() }))

        val filesById = ws.files.associateBy { it.fileId }
        val messages = ws.messages
            .groupBy { it.projectId }
            .mapValues { (_, list) ->
                list.sortedBy { it.sentAt?.seconds ?: Long.MAX_VALUE }.map { m ->
                    val file = m.attachmentFileId?.let { filesById[it] }
                    ChatMessage(
                        author = nameOf(m.senderId),
                        time = friendlyTime(m.sentAt?.toLocalDateTime()),
                        body = m.body,
                        attachment = file?.fileName ?: m.attachmentFileId?.let { "Attachment" },
                        senderId = m.senderId,
                        attachmentUrl = file?.storageUrl,
                    )
                }
            }

        val invitations = ws.invitations
            .filter { it.status == InvitationStatus.PENDING && it.projectId in projectNames }
            .map { it.toUi(projectNames[it.projectId] ?: it.projectName, nameOf(it.invitedById)) }
        val myInvitations = ws.myInvitations
            .filter { it.status == InvitationStatus.PENDING && it.projectId !in myRoles }
            .map { it.toUi(it.projectName, it.invitedByName.ifBlank { names[it.invitedById] ?: "A teammate" }) }

        val files = ws.files
            .filter { it.projectId in projectNames }
            .sortedByDescending { it.uploadedAt?.seconds ?: 0L }
            .map { f ->
                ProjectFile(
                    id = f.fileId,
                    name = f.fileName,
                    sizeBytes = f.sizeBytes,
                    addedOn = f.uploadedAt?.toLocalDate() ?: LocalDate.now(),
                    addedBy = nameOf(f.uploadedById),
                    project = projectNames[f.projectId].orEmpty(),
                    type = fileTypeFor(f.contentType, f.fileName),
                    uri = f.storageUrl.ifBlank { null },
                    projectId = f.projectId,
                )
            }

        val today = LocalDate.now()
        val remote = ws.notifications
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
            .map { n ->
                val at = n.createdAt?.toLocalDateTime()
                NotificationItem(
                    id = n.notificationId,
                    title = n.title,
                    bodyText = n.body,
                    metadataText = "${projectNames[n.projectId] ?: "NEXA"} · ${friendlyTime(at)} ›",
                    iconType = when {
                        n.title.contains("assigned", ignoreCase = true) -> NotificationIconType.TASK_ASSIGNED
                        n.title.contains("mentioned", ignoreCase = true) ||
                            n.title.contains("comment", ignoreCase = true) -> NotificationIconType.MENTION
                        else -> NotificationIconType.FILE_UPDATED
                    },
                    isNew = !n.isRead,
                    isToday = at?.toLocalDate() == today,
                    route = n.projectId.takeIf { it in projectNames }?.let { AppRoutes.projectDetails(it) },
                )
            }

        return NexaUiState(
            members = members,
            projects = projects,
            messages = messages,
            invitations = invitations,
            myInvitations = myInvitations,
            files = files,
            user = UserAccount(myDisplayName, s.email, roleSummary(s.memberships), s.uid),
            preferences = localSettings.preferences,
            readNotificationIds = localSettings.readIds,
            remoteNotifications = remote,
            loading = false,
        )
    }

    private fun loadPreferences() = UserPreferences(
        taskAlerts = settings.getBoolean("taskAlerts", true),
        mentions = settings.getBoolean("mentions", true),
        emailDigest = settings.getBoolean("emailDigest", false),
    )

    private fun loadReadIds(): Set<String> = settings.getStringSet("readIds", emptySet()).orEmpty().toSet()
}

// ---------------------------------------------------------------------------
// Helpers
// ---------------------------------------------------------------------------

private fun FirebaseUser.toAccount() = UserAccount(
    name = displayName?.takeIf { it.isNotBlank() } ?: email.orEmpty().substringBefore("@"),
    email = email.orEmpty(),
    role = "Student",
    userId = uid,
)

private val timeOnly: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)
private val dayAndTime: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, h:mm a", Locale.ENGLISH)

private fun friendlyTime(at: LocalDateTime?): String = when {
    at == null -> "Just now"
    at.toLocalDate() == LocalDate.now() -> at.format(timeOnly)
    else -> at.format(dayAndTime)
}

private fun rolePriority(role: String) = when (role) {
    MemberRole.OWNER -> 0
    MemberRole.ADMIN -> 1
    MemberRole.MEMBER -> 2
    else -> 3
}

internal fun roleTitle(role: String) = when (role) {
    MemberRole.OWNER -> "Owner"
    MemberRole.ADMIN -> "Admin"
    MemberRole.VIEWER -> "Viewer"
    else -> "Member"
}

private fun roleSummary(memberships: List<ProjectMember>): String {
    val owned = memberships.count { it.role == MemberRole.OWNER }
    return when {
        memberships.isEmpty() -> "Student"
        owned > 0 -> "Owner of $owned project${if (owned == 1) "" else "s"}"
        else -> "Member of ${memberships.size} project${if (memberships.size == 1) "" else "s"}"
    }
}

private val accents = listOf(0xFF5BDBB1, 0xFF5DD5EC, 0xFFFCAB71, 0xFFB79AFF, 0xFF93B6FF, 0xFFFF9AA8)

private fun accentFor(userId: String): Long = accents[Math.floorMod(userId.hashCode(), accents.size)]

private fun InviteRole.toRoleValue() = when (this) {
    InviteRole.Admin -> MemberRole.ADMIN
    InviteRole.Viewer -> MemberRole.VIEWER
    InviteRole.Member -> MemberRole.MEMBER
}

private fun inviteRoleOf(value: String) = when (value) {
    MemberRole.ADMIN -> InviteRole.Admin
    MemberRole.VIEWER -> InviteRole.Viewer
    else -> InviteRole.Member
}

private fun InvitationDoc.toUi(projectName: String, invitedBy: String) = Invitation(
    email = email,
    role = inviteRoleOf(role),
    projectId = projectId,
    note = note.orEmpty(),
    id = invitationId,
    projectName = projectName,
    invitedBy = invitedBy,
)
