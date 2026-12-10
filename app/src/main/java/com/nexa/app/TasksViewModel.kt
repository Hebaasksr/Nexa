@file:OptIn(ExperimentalCoroutinesApi::class)

package com.nexa.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nexa.app.data.DataErrors
import com.nexa.app.data.NotificationRepository
import com.nexa.app.data.TaskRepository
import com.nexa.app.data.model.ChecklistItem
import com.nexa.app.data.model.TaskComment
import com.nexa.app.data.model.TaskPriority
import com.nexa.app.data.model.TaskStatusValue
import com.nexa.app.data.toLocalDate
import com.nexa.app.data.toTimestamp
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import com.nexa.app.data.model.Task as TaskDoc

/**
 * Who and what the task screens can refer to. Tasks store ids (projectId, assigneeId);
 * the screens show names, so this directory resolves between the two.
 */
data class TaskDirectory(
    val userId: String = "",
    val userName: String = "",
    val projects: List<ProjectChannel> = emptyList(),
    val members: List<TeamMember> = emptyList(),
)

/**
 * Tasks and comments for every project the signed-in user belongs to (Cloud Firestore).
 * MainActivity keeps [bind] up to date with the user's projects and teammates.
 */
internal class TasksViewModel : ViewModel() {
    private val repo = TaskRepository()
    private val notifications = NotificationRepository()
    private val directory = MutableStateFlow(TaskDirectory())

    fun bind(value: TaskDirectory) {
        directory.value = value
    }

    private val projectIds = directory.map { d -> d.projects.map { it.id }.sorted() }.distinctUntilChanged()

    private val raw = projectIds.flatMapLatest { ids ->
        combine(repo.tasksForProjects(ids), repo.commentsForProjects(ids)) { tasks, comments -> tasks to comments }
    }

    val tasks: StateFlow<List<NexaTask>> = combine(raw, directory) { (docs, comments), d ->
        val projectNames = d.projects.associate { it.id to it.name }
        val names = d.members.associate { it.userId to it.name } + (d.userId to d.userName)
        val commentsByTask = comments.groupBy { it.taskId }
        docs.filter { it.projectId in projectNames }
            .sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
            .map { doc ->
                NexaTask(
                    id = doc.taskId,
                    project = projectNames[doc.projectId].orEmpty(),
                    title = doc.title,
                    description = doc.description.orEmpty(),
                    assignee = doc.assigneeId?.let { names[it] ?: "Former member" }.orEmpty(),
                    due = doc.dueDate?.toLocalDate() ?: doc.createdAt?.toLocalDate() ?: LocalDate.now(),
                    priority = priorityTitle(doc.priority),
                    category = doc.category,
                    status = statusOf(doc.status),
                    checklist = doc.checklist.map { TaskCheck(it.title, it.checked) },
                    comments = commentsByTask[doc.taskId].orEmpty()
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                        .map { "${names[it.authorId] ?: "Former member"}: ${it.content}" },
                    projectId = doc.projectId,
                    assigneeId = doc.assigneeId,
                )
            }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /**
     * Creates (id == null) or updates a task from the form. Returns false when the form does not
     * match a project or date. The write goes to the local cache first, so it shows up at once.
     */
    fun save(id: String?, fields: TaskFields): Boolean {
        val d = directory.value
        val due = runCatching { LocalDate.parse(fields.due) }.getOrNull() ?: return false
        if (fields.title.isBlank()) return false
        val project = d.projects.firstOrNull { it.name.trim().equals(fields.project.trim(), ignoreCase = true) } ?: return false
        val assigneeId = assigneeIdFor(fields.assignee, project.id, d)
        val title = fields.title.trim()
        val description = fields.description.trim().ifEmpty { null }
        val priority = priorityValue(fields.priority)

        if (id == null) {
            repo.createTask(
                TaskDoc(
                    taskId = repo.newTaskId(),
                    projectId = project.id,
                    assigneeId = assigneeId,
                    title = title,
                    description = description,
                    dueDate = due.toTimestamp(),
                    priority = priority,
                    status = TaskStatusValue.TODO,
                ),
            )
            notifyAssignee(assigneeId, project.id, title, due, d)
        } else {
            val existing = tasks.value.firstOrNull { it.id == id } ?: return false
            repo.updateTask(id, project.id, assigneeId, title, description, due.toTimestamp(), priority)
            if (assigneeId != existing.assigneeId) notifyAssignee(assigneeId, project.id, title, due, d)
        }
        return true
    }

    fun delete(id: String) {
        val task = tasks.value.firstOrNull { it.id == id } ?: return
        viewModelScope.launch {
            runCatching { repo.deleteTask(id, task.projectId) }.onFailure { DataErrors.report("Deleting the task", it) }
        }
    }

    fun toggleDone(id: String) {
        val task = tasks.value.firstOrNull { it.id == id } ?: return
        setStatus(id, if (task.status == TaskStatus.Done) TaskStatus.Todo else TaskStatus.Done)
    }

    fun setStatus(id: String, status: TaskStatus) {
        repo.setStatus(id, statusValue(status))
    }

    fun toggleCheck(id: String, index: Int) = editChecklist(id) { list ->
        list.mapIndexed { i, check -> if (i == index) check.copy(checked = !check.checked) else check }
    }

    fun addCheck(id: String, title: String) {
        val clean = title.trim()
        if (clean.isNotEmpty()) editChecklist(id) { it + TaskCheck(clean) }
    }

    fun removeCheck(id: String, index: Int) = editChecklist(id) { list -> list.filterIndexed { i, _ -> i != index } }

    fun comment(id: String, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val d = directory.value
        val task = tasks.value.firstOrNull { it.id == id } ?: return
        repo.addComment(TaskComment(commentId = "", taskId = id, authorId = d.userId, content = clean, projectId = task.projectId))
        val assignee = task.assigneeId
        if (assignee != null && assignee != d.userId) {
            notifications.notify(assignee, task.projectId, "New comment on your task", "${d.userName} on “${task.title}”: ${clean.take(120)}")
        }
    }

    private fun editChecklist(id: String, change: (List<TaskCheck>) -> List<TaskCheck>) {
        val task = tasks.value.firstOrNull { it.id == id } ?: return
        repo.setChecklist(id, change(task.checklist).map { ChecklistItem(it.title, it.checked) })
    }

    private fun notifyAssignee(assigneeId: String?, projectId: String, title: String, due: LocalDate, d: TaskDirectory) {
        if (assigneeId == null || assigneeId == d.userId) return
        notifications.notify(assigneeId, projectId, "Task assigned to you", "${d.userName} assigned you “$title” · due ${due.format(shortDate)}")
    }

    /** Prefers a teammate in the task's project when two people share a name. */
    private fun assigneeIdFor(name: String, projectId: String, d: TaskDirectory): String? {
        val clean = name.trim()
        if (clean.isEmpty()) return null
        if (clean.equals(d.userName.trim(), ignoreCase = true)) return d.userId
        val matches = d.members.filter { it.name.trim().equals(clean, ignoreCase = true) }
        return (matches.firstOrNull { projectId in it.projectIds } ?: matches.firstOrNull())?.userId
    }
}

private fun statusOf(value: String) = when (value) {
    TaskStatusValue.DONE -> TaskStatus.Done
    TaskStatusValue.IN_PROGRESS -> TaskStatus.Progress
    else -> TaskStatus.Todo
}

private fun statusValue(status: TaskStatus) = when (status) {
    TaskStatus.Done -> TaskStatusValue.DONE
    TaskStatus.Progress -> TaskStatusValue.IN_PROGRESS
    TaskStatus.Todo -> TaskStatusValue.TODO
}

private fun priorityTitle(value: String) = when (value) {
    TaskPriority.HIGH -> "High"
    TaskPriority.LOW -> "Low"
    else -> "Medium"
}

/** The form allows "None"; the M3A schema defaults priority to MEDIUM. */
private fun priorityValue(title: String) = when (title.trim().lowercase()) {
    "high" -> TaskPriority.HIGH
    "low" -> TaskPriority.LOW
    else -> TaskPriority.MEDIUM
}

/** Sample tasks for Android Studio previews (not used at runtime). */
internal fun demoTasks(today: LocalDate = LocalDate.now()): List<NexaTask> = listOf(
    NexaTask("design", "Mobile App Redesign", "Design system components", "Build reusable UI components.",
        "Munirah Albuainain", today.minusDays(20), "High", "UI/UX Design", TaskStatus.Done),
    NexaTask("login", "Website Development", "Develop login functionality",
        "Build the website sign-in flow with email validation, secure session handling and helpful error messages.",
        "Ghaida AlQarni", today, "Medium", "Frontend", TaskStatus.Progress,
        listOf(TaskCheck("Email and password fields validated", true),
            TaskCheck("Session persists after refresh"), TaskCheck("Keyboard and error-state testing")),
        listOf("Ghaida AlQarni: Validation is ready. I’m checking session expiry before today’s review.")),
    NexaTask("api", "Website Development", "API integration", "Connect the app to the project API.",
        "Heba Askar", today, "Medium", "Backend", TaskStatus.Progress),
    NexaTask("testing", "Research Platform", "User testing", "Run usability sessions and capture feedback.",
        "Jawaher Hazazi", today.plusDays(5), "Low", "Research"),
    NexaTask("presentation", "Mobile App Redesign", "Final presentation", "Prepare the final presentation.",
        "", today.plusDays(11), "High", "UI/UX Design"),
)
