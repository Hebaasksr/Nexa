package com.nexa.app.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.nexa.app.data.model.ChecklistItem
import com.nexa.app.data.model.Collections
import com.nexa.app.data.model.Task
import com.nexa.app.data.model.TaskComment
import com.nexa.app.data.model.toTask
import com.nexa.app.data.model.toTaskComment
import kotlinx.coroutines.flow.Flow

/**
 * Tasks and task comments (M3A section 6, TaskRepository).
 * Writes go to Firestore's local cache first, so the UI updates immediately (also offline).
 */
class TaskRepository(private val db: FirebaseFirestore = FirebaseFirestore.getInstance()) {
    private val tasks get() = db.collection(Collections.TASKS)
    private val comments get() = db.collection(Collections.TASK_COMMENTS)

    fun tasksForProjects(projectIds: Collection<String>): Flow<List<Task>> = perProject(projectIds) { id ->
        tasks.whereEqualTo("projectId", id).observe("tasks") { it.toTask() }
    }

    fun commentsForProjects(projectIds: Collection<String>): Flow<List<TaskComment>> = perProject(projectIds) { id ->
        comments.whereEqualTo("projectId", id).observe("comments") { it.toTaskComment() }
    }

    /** A new document id, so the caller knows the task id before it is saved. */
    fun newTaskId(): String = tasks.document().id

    fun createTask(task: Task) {
        tasks.document(task.taskId).set(task.toMap())
            .addOnFailureListener { DataErrors.report("Creating the task", it) }
    }

    /** Updates the fields the edit form changes. Status, checklist and createdAt are left as they are. */
    fun updateTask(
        taskId: String,
        projectId: String,
        assigneeId: String?,
        title: String,
        description: String?,
        dueDate: Timestamp,
        priority: String,
    ) {
        tasks.document(taskId)
            .update(
                mapOf(
                    "projectId" to projectId,
                    "assigneeId" to assigneeId,
                    "title" to title,
                    "description" to description,
                    "dueDate" to dueDate,
                    "priority" to priority,
                ),
            )
            .addOnFailureListener { DataErrors.report("Saving the task", it) }
    }

    fun setStatus(taskId: String, status: String) {
        tasks.document(taskId).update("status", status)
            .addOnFailureListener { DataErrors.report("Updating the task", it) }
    }

    fun setChecklist(taskId: String, checklist: List<ChecklistItem>) {
        tasks.document(taskId).update("checklist", checklist.map { it.toMap() })
            .addOnFailureListener { DataErrors.report("Updating the checklist", it) }
    }

    /** Deletes the task and its comments in one batch (M3A section 4: CASCADE). */
    suspend fun deleteTask(taskId: String, projectId: String) {
        // Filtering on projectId too lets the security rules check membership for this query.
        val taskComments = runCatching {
            comments.whereEqualTo("projectId", projectId).whereEqualTo("taskId", taskId).get().await().documents
        }.getOrDefault(emptyList())
        val batch = db.batch()
        taskComments.forEach { batch.delete(it.reference) }
        batch.delete(tasks.document(taskId))
        batch.commit().await()
    }

    fun addComment(comment: TaskComment) {
        val ref = comments.document()
        ref.set(comment.copy(commentId = ref.id).toMap())
            .addOnFailureListener { DataErrors.report("Posting the comment", it) }
    }
}
