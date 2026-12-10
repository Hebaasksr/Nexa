package com.nexa.app.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.nexa.app.data.model.ChatMessage
import com.nexa.app.data.model.ChecklistItem
import com.nexa.app.data.model.Collections
import com.nexa.app.data.model.MemberRole
import com.nexa.app.data.model.Project
import com.nexa.app.data.model.ProjectMember
import com.nexa.app.data.model.Task
import com.nexa.app.data.model.TaskPriority
import com.nexa.app.data.model.TaskStatusValue
import com.nexa.app.newJoinCode
import java.time.LocalDate

/**
 * Writes sample projects and tasks for the signed-in user (M3A section 6, seedDemoData()).
 * Used from "Load sample projects" so a new account has something to explore.
 */
class DemoSeeder(private val db: FirebaseFirestore = FirebaseFirestore.getInstance()) {

    private fun day(offset: Long): Timestamp = LocalDate.now().plusDays(offset).toTimestamp()

    suspend fun seedDemoData(userId: String) {
        val batch = db.batch()
        val projectsRef = db.collection(Collections.PROJECTS)
        val tasksRef = db.collection(Collections.TASKS)

        fun project(name: String, description: String, start: Long, end: Long): Project {
            val ref = projectsRef.document()
            val project = Project(ref.id, userId, name, description, day(start), day(end), newJoinCode())
            batch.set(ref, project.toMap())
            val membership = ProjectMember(ProjectMember.idFor(ref.id, userId), ref.id, userId, MemberRole.OWNER)
            batch.set(db.collection(Collections.PROJECT_MEMBERS).document(membership.membershipId), membership.toMap())
            return project
        }

        fun task(
            project: Project,
            title: String,
            description: String,
            due: Long,
            priority: String,
            status: String,
            category: String,
            assignToMe: Boolean = true,
            checklist: List<ChecklistItem> = emptyList(),
        ) {
            val ref = tasksRef.document()
            batch.set(
                ref,
                Task(
                    taskId = ref.id,
                    projectId = project.projectId,
                    assigneeId = if (assignToMe) userId else null,
                    title = title,
                    description = description,
                    dueDate = day(due),
                    priority = priority,
                    status = status,
                    category = category,
                    checklist = checklist,
                ).toMap(),
            )
        }

        val redesign = project("Mobile App Redesign", "Redesign the mobile application with a focus on user experience, accessibility, and modern UI design principles.", -30, 40)
        val website = project("Website Development", "Build a responsive website for the product team.", -10, 50)
        val research = project("Research Platform", "Plan and deliver the product research platform.", -40, 20)

        task(redesign, "Design system components", "Build reusable UI components.", -20, TaskPriority.HIGH, TaskStatusValue.DONE, "UI/UX Design")
        task(redesign, "Prototype handoff", "Share the accessible prototype with developers.", 1, TaskPriority.HIGH, TaskStatusValue.IN_PROGRESS, "UI/UX Design",
            checklist = listOf(ChecklistItem("Contrast checked", true), ChecklistItem("Focus order reviewed")))
        task(redesign, "Final presentation", "Prepare the final presentation.", 11, TaskPriority.HIGH, TaskStatusValue.TODO, "UI/UX Design", assignToMe = false)
        task(website, "Develop login functionality", "Build the sign-in flow with email validation, secure session handling and helpful error messages.", 0, TaskPriority.MEDIUM, TaskStatusValue.IN_PROGRESS, "Frontend",
            checklist = listOf(ChecklistItem("Email and password fields validated", true), ChecklistItem("Session persists after refresh"), ChecklistItem("Keyboard and error-state testing")))
        task(website, "API integration", "Connect the app to the project API.", 0, TaskPriority.MEDIUM, TaskStatusValue.TODO, "Backend")
        task(research, "Interview synthesis", "Summarise interview findings into themes.", -3, TaskPriority.MEDIUM, TaskStatusValue.DONE, "Research")
        task(research, "User testing", "Run usability sessions and capture feedback.", 5, TaskPriority.LOW, TaskStatusValue.IN_PROGRESS, "Research")

        val messageRef = db.collection(Collections.CHAT_MESSAGES).document()
        batch.set(
            messageRef,
            ChatMessage(messageRef.id, redesign.projectId, userId, null, "Welcome to the project chat! Share updates and files here.").toMap(),
        )

        batch.commit().await()
    }
}
