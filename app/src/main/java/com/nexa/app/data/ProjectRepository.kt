package com.nexa.app.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.nexa.app.data.model.Collections
import com.nexa.app.data.model.Invitation
import com.nexa.app.data.model.InvitationStatus
import com.nexa.app.data.model.MemberRole
import com.nexa.app.data.model.Project
import com.nexa.app.data.model.ProjectMember
import com.nexa.app.data.model.ProjectStatus
import com.nexa.app.data.model.User
import com.nexa.app.data.model.toInvitation
import com.nexa.app.data.model.toProject
import com.nexa.app.data.model.toProjectMember
import com.nexa.app.data.model.toUser
import com.nexa.app.newJoinCode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Projects, memberships and invitations (M3A section 6, ProjectRepository).
 */
class ProjectRepository(private val db: FirebaseFirestore = FirebaseFirestore.getInstance()) {
    private val projects get() = db.collection(Collections.PROJECTS)
    private val members get() = db.collection(Collections.PROJECT_MEMBERS)
    private val invitations get() = db.collection(Collections.INVITATIONS)
    private val users get() = db.collection(Collections.USERS)

    /** The signed-in user's memberships; their projectIds drive every other query. */
    fun myMemberships(userId: String): Flow<List<ProjectMember>> =
        members.whereEqualTo("userId", userId).observe("your projects") { it.toProjectMember() }

    /** One document listener per project (readable by members). */
    fun projects(projectIds: Collection<String>): Flow<List<Project>> =
        mergeLists(projectIds.distinct().sorted().map { id ->
            projects.document(id).observe("project") { it.toProject() }.map { listOfNotNull(it) }
        })

    fun membersOf(projectIds: Collection<String>): Flow<List<ProjectMember>> = perProject(projectIds) { id ->
        members.whereEqualTo("projectId", id).observe("team members") { it.toProjectMember() }
    }

    /** User profiles (readable by any signed-in user), 30 ids per query. */
    fun users(userIds: Collection<String>): Flow<List<User>> =
        mergeLists(userIds.distinct().sorted().chunked(30).map { chunk ->
            users.whereIn("userId", chunk).observe("profiles") { it.toUser() }
        })

    fun invitationsFor(projectIds: Collection<String>): Flow<List<Invitation>> = perProject(projectIds) { id ->
        invitations.whereEqualTo("projectId", id).observe("invitations") { it.toInvitation() }
    }

    /** Invitations sent to this email address (the invited user can read them). */
    fun invitationsTo(email: String): Flow<List<Invitation>> =
        invitations.whereEqualTo("email", email.trim().lowercase()).observe("your invitations") { it.toInvitation() }

    /** Creates the project and the owner's membership in one batch. */
    fun createProject(
        ownerId: String,
        name: String,
        description: String,
        startDate: Timestamp?,
        endDate: Timestamp?,
    ): Project {
        val ref = projects.document()
        val project = Project(
            projectId = ref.id,
            ownerId = ownerId,
            name = name.trim(),
            description = description.trim().ifEmpty { null },
            startDate = startDate,
            endDate = endDate,
            joinCode = newJoinCode(),
        )
        val membership = ProjectMember(ProjectMember.idFor(ref.id, ownerId), ref.id, ownerId, MemberRole.OWNER)
        db.batch()
            .set(ref, project.toMap())
            .set(members.document(membership.membershipId), membership.toMap())
            .commit()
            .addOnFailureListener { DataErrors.report("Creating the project", it) }
        return project
    }

    fun updateProject(projectId: String, name: String, description: String, startDate: Timestamp?, endDate: Timestamp?) {
        projects.document(projectId)
            .update(
                mapOf(
                    "name" to name.trim(),
                    "description" to description.trim().ifEmpty { null },
                    "startDate" to startDate,
                    "endDate" to endDate,
                ),
            )
            .addOnFailureListener { DataErrors.report("Saving the project", it) }
    }

    fun archiveProject(projectId: String, archived: Boolean) {
        projects.document(projectId)
            .update("status", if (archived) ProjectStatus.ARCHIVED else ProjectStatus.ACTIVE)
            .addOnFailureListener { DataErrors.report("Updating the project", it) }
    }

    /**
     * Finds a project by its join code and adds the user as a member.
     * Returns the project name, or null when no project has this code.
     */
    suspend fun joinByCode(joinCode: String, userId: String): String? {
        val match = projects.whereEqualTo("joinCode", joinCode.trim().uppercase()).limit(1).get().await()
            .documents.firstOrNull()?.toProject() ?: return null
        val membership = ProjectMember(ProjectMember.idFor(match.projectId, userId), match.projectId, userId, MemberRole.MEMBER)
        members.document(membership.membershipId).set(membership.toMap()).await()
        return match.name
    }

    fun leaveProject(projectId: String, userId: String) {
        members.document(ProjectMember.idFor(projectId, userId)).delete()
            .addOnFailureListener { DataErrors.report("Leaving the project", it) }
    }

    fun sendInvitation(
        projectId: String,
        projectName: String,
        invitedById: String,
        invitedByName: String,
        email: String,
        role: String,
        note: String,
    ) {
        val ref = invitations.document()
        val invitation = Invitation(
            invitationId = ref.id,
            projectId = projectId,
            invitedById = invitedById,
            email = email.trim().lowercase(),
            role = role,
            note = note.trim().ifEmpty { null },
            projectName = projectName,
            invitedByName = invitedByName,
        )
        ref.set(invitation.toMap()).addOnFailureListener { DataErrors.report("Sending the invitation", it) }
    }

    /** Marks the invitation accepted and adds the membership with the invited role. */
    suspend fun acceptInvitation(invitation: Invitation, userId: String) {
        val membership = ProjectMember(
            membershipId = ProjectMember.idFor(invitation.projectId, userId),
            projectId = invitation.projectId,
            userId = userId,
            role = invitation.role,
            invitationId = invitation.invitationId,
        )
        db.batch()
            .update(invitations.document(invitation.invitationId), "status", InvitationStatus.ACCEPTED)
            .set(members.document(membership.membershipId), membership.toMap())
            .commit()
            .await()
    }

    fun declineInvitation(invitationId: String) {
        invitations.document(invitationId).update("status", InvitationStatus.DECLINED)
            .addOnFailureListener { DataErrors.report("Declining the invitation", it) }
    }

    fun revokeInvitation(invitationId: String) {
        invitations.document(invitationId).delete()
            .addOnFailureListener { DataErrors.report("Revoking the invitation", it) }
    }
}
