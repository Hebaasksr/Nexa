package com.nexa.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.nexa.app.data.model.MemberRole
import kotlinx.coroutines.launch
import java.time.LocalDate

class MainActivity : ComponentActivity() {

    private val viewModel: NexaViewModel by viewModels()
    private val tasksViewModel: TasksViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(0xFF08091A.toInt()),
            navigationBarStyle = SystemBarStyle.light(
                0xFFF5F3FA.toInt(),
                0xFF08091A.toInt(),
            ),
        )

        setContent {
            NexaTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    NexaApp(viewModel, tasksViewModel)
                }
            }
        }
    }
}

private val authRoutes = setOf(AppRoutes.LOGIN, AppRoutes.SIGNUP, AppRoutes.RESET_PASSWORD)

@Composable
private fun NexaApp(
    viewModel: NexaViewModel,
    tasksViewModel: TasksViewModel,
) {
    val nav = rememberNavController()
    val state by viewModel.state.collectAsState()
    val tasks by tasksViewModel.tasks.collectAsState()
    val context = LocalContext.current

    var newItemSheet by rememberSaveable { mutableStateOf(false) }
    var deletingTaskId by rememberSaveable { mutableStateOf<String?>(null) }

    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    fun toast(message: String) {
        scope.launch { snackbar.showSnackbar(message) }
    }

    val user = state.user
    val signedIn = user != null
    // Chosen once: a returning user (Firebase keeps the session) starts on Home.
    val startDestination = remember { if (signedIn) AppRoutes.HOME else AppRoutes.LOGIN }

    // Tasks store ids; give the tasks view model the names to resolve them.
    LaunchedEffect(user, state.projects, state.members) {
        tasksViewModel.bind(TaskDirectory(user?.userId.orEmpty(), user?.name.orEmpty(), state.projects, state.members))
    }

    // Sign-in, sign-out and account deletion all come through the Firebase auth state.
    LaunchedEffect(signedIn) {
        val route = nav.currentDestination?.route ?: return@LaunchedEffect
        if (signedIn && route in authRoutes) nav.openHomeAfterSignIn()
        if (!signedIn && route !in authRoutes) nav.openSignIn()
    }

    // Firestore / Storage errors (for example PERMISSION_DENIED before the rules are deployed).
    LaunchedEffect(Unit) {
        viewModel.errors.collect { snackbar.showSnackbar(it) }
    }

    val today = LocalDate.now()
    val projects = remember(state.projects, tasks) { state.projects.map { it.withStats(tasks) } }
    val activeProjects = projects.filter { !it.archived }
    val activeProjectNames = activeProjects.map { it.name }
    val assignees = state.members.map { it.name }
    val userName = user?.name.orEmpty()

    val notifications = remember(tasks, state.remoteNotifications, state.myInvitations, state.readNotificationIds, state.preferences, userName, today) {
        val prefs = state.preferences
        val remote = state.remoteNotifications.filter {
            when (it.iconType) {
                NotificationIconType.MENTION -> prefs.mentions
                NotificationIconType.TASK_ASSIGNED -> prefs.taskAlerts
                else -> true
            }
        }
        invitationNotifications(state.myInvitations, state.readNotificationIds, AppRoutes.PROJECTS) +
            deadlineNotifications(tasks, userName, state.readNotificationIds, today, { AppRoutes.taskDetails(it) }, prefs) +
            remote
    }
    val hasUnread = notifications.any { it.isNew }

    val onNew: () -> Unit = {
        newItemSheet = true
    }

    val onTabSelected: (Int) -> Unit = { tab ->
        when (tab) {
            0 -> nav.navigateToHomeTab()
            1 -> nav.navigateToTaskList()
            3 -> nav.navigateToCalendar()
            4 -> nav.navigateToMore()
        }
    }

    val openUrl: (String) -> Unit = { url ->
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
            .onFailure { toast("No app on this phone can open this file.") }
    }
    val openFile: (ProjectFile) -> Unit = { file ->
        val url = file.uri
        if (url == null) toast("This file has no download link yet.") else openUrl(url)
    }

    fun canManage(project: ProjectChannel) = project.myRole == MemberRole.OWNER || project.myRole == MemberRole.ADMIN

    Box(Modifier.fillMaxSize()) {
        NavHost(
            navController = nav,
            startDestination = startDestination,
        ) {
            // ---------------------------------------------------------------
            // Account
            // ---------------------------------------------------------------
            composable(AppRoutes.LOGIN) {
                AuthFlowScreen(AuthMode.Login, viewModel::signIn, viewModel::signUp, viewModel::sendPasswordReset)
            }

            composable(AppRoutes.SIGNUP) {
                AuthFlowScreen(AuthMode.SignUp, viewModel::signIn, viewModel::signUp, viewModel::sendPasswordReset)
            }

            composable(AppRoutes.RESET_PASSWORD) {
                AuthFlowScreen(AuthMode.ResetPassword, viewModel::signIn, viewModel::signUp, viewModel::sendPasswordReset)
            }

            // ---------------------------------------------------------------
            // Home
            // ---------------------------------------------------------------
            composable(AppRoutes.HOME) {
                HomeScreen(
                    userName = userName,
                    userRole = user?.role.orEmpty(),
                    projects = activeProjects.map { it.toProjectItem(tasksForProject(it, tasks).size) },
                    activeProjectsCount = activeProjects.size,
                    openTasksCount = tasks.count { it.status != TaskStatus.Done },
                    dueSoonCount = tasks.count {
                        it.status != TaskStatus.Done && !it.due.isBefore(today) && !it.due.isAfter(today.plusDays(3))
                    },
                    dueTodayCount = tasks.count { it.status != TaskStatus.Done && it.due == today },
                    hasUnreadNotifications = hasUnread,
                    onNavigateToProjectDetails = { projectId ->
                        nav.navigateToProjectDetails(projectId)
                    },
                    onNavigateToViewAllProjects = {
                        nav.navigateToProjects()
                    },
                    onNavigateToCreateTask = onNew,
                    onNavigateToNotifications = {
                        nav.navigateToNotifications()
                    },
                    onNavigateToMessages = {
                        nav.navigateToChats()
                    },
                    onNavigateToReviewTasks = {
                        nav.navigateToTaskList()
                    },
                    onTabSelected = onTabSelected,
                    onOpenSearch = {
                        nav.navigateToSearch()
                    },
                )
            }

            // ---------------------------------------------------------------
            // Tasks
            // ---------------------------------------------------------------
            composable(AppRoutes.TASKS) {
                MyTasksScreen(
                    tasks = tasks,
                    onAdd = {
                        nav.navigateToNewTask()
                    },
                    onDetails = { taskId ->
                        nav.navigateToTaskDetails(taskId)
                    },
                    onEdit = { taskId ->
                        nav.navigateToEditTask(taskId)
                    },
                    onDelete = { taskId ->
                        deletingTaskId = taskId
                    },
                    onToggle = tasksViewModel::toggleDone,
                    onTabSelected = onTabSelected,
                    onNew = onNew,
                    onNotifications = {
                        nav.navigateToNotifications()
                    },
                    onMessages = {
                        nav.navigateToChats()
                    },
                    onBack = {
                        nav.popBackStack()
                    },
                )
            }

            composable(AppRoutes.PROJECT_TASKS) { entry ->
                val projectId = entry.arguments?.getString(AppRoutes.PROJECT_ID_ARGUMENT)
                val project = projects.firstOrNull { it.id == projectId }

                if (project == null) {
                    MissingScreen(state.loading, "This project is no longer available.") { nav.popBackStack() }
                } else {
                    MyTasksScreen(
                        tasks = tasksForProject(project, tasks),
                        title = project.name,
                        onAdd = {
                            nav.navigateToNewTask(project.name)
                        },
                        onDetails = { taskId ->
                            nav.navigateToTaskDetails(taskId)
                        },
                        onEdit = { taskId ->
                            nav.navigateToEditTask(taskId)
                        },
                        onDelete = { taskId ->
                            deletingTaskId = taskId
                        },
                        onToggle = tasksViewModel::toggleDone,
                        onTabSelected = onTabSelected,
                        onNew = onNew,
                        onNotifications = {
                            nav.navigateToNotifications()
                        },
                        onMessages = {
                            nav.navigateToProjectChat(project.id)
                        },
                        onBack = {
                            nav.popBackStack()
                        },
                    )
                }
            }

            composable(
                route = AppRoutes.TASK_NEW,
                arguments = listOf(
                    navArgument(AppRoutes.PROJECT_NAME_ARGUMENT) {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                ),
            ) { entry ->
                val initialProject = entry.arguments?.getString(AppRoutes.PROJECT_NAME_ARGUMENT).orEmpty()
                AddEditTaskScreen(
                    task = null,
                    projects = activeProjectNames,
                    assignees = assignees,
                    initialProject = initialProject,
                    onSave = { fields ->
                        tasksViewModel.save(null, fields).also { saved ->
                            if (saved) {
                                if (initialProject.isNotBlank()) nav.popBackStack() else nav.navigateToTaskList()
                                toast("Task created")
                            }
                        }
                    },
                    onBack = {
                        nav.popBackStack()
                    },
                    onTabSelected = onTabSelected,
                    onNew = onNew,
                )
            }

            composable(AppRoutes.TASK_EDIT) { entry ->
                val taskId = entry.arguments?.getString(AppRoutes.TASK_ID_ARGUMENT)
                val task = tasks.firstOrNull { it.id == taskId }

                if (task == null) {
                    MissingScreen(state.loading, "This task is no longer available.") { nav.popBackStack() }
                } else {
                    AddEditTaskScreen(
                        task = task,
                        projects = (activeProjectNames + task.project).distinct().filter { it.isNotBlank() },
                        assignees = assignees,
                        onSave = { fields ->
                            tasksViewModel.save(task.id, fields).also { saved ->
                                if (saved) {
                                    nav.popBackStack()
                                    toast("Changes saved")
                                }
                            }
                        },
                        onBack = {
                            nav.popBackStack()
                        },
                        onTabSelected = onTabSelected,
                        onNew = onNew,
                    )
                }
            }

            composable(AppRoutes.TASK_DETAILS) { entry ->
                val taskId = entry.arguments?.getString(AppRoutes.TASK_ID_ARGUMENT)
                val task = tasks.firstOrNull { it.id == taskId }

                if (task == null) {
                    MissingScreen(state.loading, "This task is no longer available.") { nav.popBackStack() }
                } else {
                    TaskDetailsScreen(
                        task = task,
                        onBack = {
                            nav.popBackStack()
                        },
                        onEdit = {
                            nav.navigateToEditTask(task.id)
                        },
                        onDelete = {
                            deletingTaskId = task.id
                        },
                        onToggleStatus = {
                            tasksViewModel.toggleDone(task.id)
                        },
                        onToggleCheck = { index ->
                            tasksViewModel.toggleCheck(task.id, index)
                        },
                        onComment = { comment ->
                            tasksViewModel.comment(task.id, comment)
                        },
                        member = state.members.firstOrNull {
                            it.userId == task.assigneeId
                        },
                        onTabSelected = onTabSelected,
                        onNew = onNew,
                        onSetStatus = { status ->
                            tasksViewModel.setStatus(task.id, status)
                        },
                        onAddCheck = { title ->
                            tasksViewModel.addCheck(task.id, title)
                        },
                        onRemoveCheck = { index ->
                            tasksViewModel.removeCheck(task.id, index)
                        },
                    )
                }
            }

            // ---------------------------------------------------------------
            // Calendar, search, notifications
            // ---------------------------------------------------------------
            composable(AppRoutes.CALENDAR) {
                CalendarScreen(
                    tasks = tasks,
                    hasUnreadNotifications = hasUnread,
                    onTaskClick = { taskId ->
                        nav.navigateToTaskDetails(taskId)
                    },
                    onCreateTaskClick = onNew,
                    onNotificationsClick = {
                        nav.navigateToNotifications()
                    },
                    onReviewTasksClick = {
                        nav.navigateToTaskList()
                    },
                    onTabSelected = onTabSelected,
                )
            }

            composable(AppRoutes.SEARCH) {
                SearchScreen(
                    tasks = tasks,
                    projects = projects,
                    files = state.files,
                    onCreateTaskClick = onNew,
                    onBackClick = {
                        nav.popBackStack()
                    },
                    onCancelClick = {
                        nav.popBackStack()
                    },
                    onNavigateToTaskDetails = { taskId ->
                        nav.navigateToTaskDetails(taskId)
                    },
                    onNavigateToProject = { projectId ->
                        nav.navigateToProjectDetails(projectId)
                    },
                    onNavigateToFileDetails = { fileId ->
                        state.files.firstOrNull { it.id == fileId }?.let(openFile)
                    },
                    onTabSelected = onTabSelected,
                )
            }

            composable(AppRoutes.NOTIFICATIONS) {
                NotificationsScreen(
                    notifications = notifications,
                    onCreateTaskClick = onNew,
                    onBackClick = {
                        nav.popBackStack()
                    },
                    onSettingsClick = {
                        nav.navigateToProfileSettings()
                    },
                    onMarkAllAsRead = {
                        viewModel.markNotificationsRead(notifications.filter { it.isNew })
                    },
                    onNotificationClick = { item ->
                        viewModel.markNotificationsRead(listOf(item))
                        item.route?.let { nav.navigate(it) }
                    },
                    onTabSelected = onTabSelected,
                )
            }

            // ---------------------------------------------------------------
            // Projects
            // ---------------------------------------------------------------
            composable(AppRoutes.PROJECTS) {
                ProjectsScreen(
                    projects = projects,
                    onOpenProject = { projectId ->
                        nav.navigateToProjectDetails(projectId)
                    },
                    onAddProject = {
                        nav.navigateToNewProject()
                    },
                    onTabSelected = onTabSelected,
                    onNew = onNew,
                    onBack = {
                        nav.popBackStack()
                    },
                    invitations = state.myInvitations,
                    onAcceptInvitation = { invitation ->
                        viewModel.acceptInvitation(invitation) { error ->
                            toast(error ?: "You joined ${invitation.projectName}")
                        }
                    },
                    onDeclineInvitation = viewModel::declineInvitation,
                    onJoinWithCode = { code, onResult ->
                        viewModel.joinByCode(code, onResult)
                    },
                    onLoadSamples = {
                        viewModel.loadSampleData { error -> toast(error ?: "Sample projects added") }
                    },
                )
            }

            composable(AppRoutes.PROJECT_NEW) {
                AddEditProjectScreen(
                    project = null,
                    onSave = { fields ->
                        val saved = viewModel.saveProject(null, fields.name, fields.description, fields.startDate, fields.endDate)

                        if (saved != null) {
                            nav.navigateToProjectDetails(saved.id) {
                                popUpTo(AppRoutes.PROJECT_NEW) {
                                    inclusive = true
                                }
                            }
                            toast("Project created · join code ${saved.joinCode}")
                        }

                        saved != null
                    },
                    onBack = {
                        nav.popBackStack()
                    },
                    onTabSelected = onTabSelected,
                    onNew = onNew,
                )
            }

            composable(AppRoutes.PROJECT_EDIT) { entry ->
                val projectId = entry.arguments?.getString(AppRoutes.PROJECT_ID_ARGUMENT)
                val project = projects.firstOrNull { it.id == projectId }

                if (project == null) {
                    MissingScreen(state.loading, "This project is no longer available.") { nav.popBackStack() }
                } else {
                    AddEditProjectScreen(
                        project = project,
                        onSave = { fields ->
                            val saved = viewModel.saveProject(project.id, fields.name, fields.description, fields.startDate, fields.endDate)

                            if (saved != null) {
                                nav.popBackStack()
                            }

                            saved != null
                        },
                        onBack = {
                            nav.popBackStack()
                        },
                        onTabSelected = onTabSelected,
                        onNew = onNew,
                    )
                }
            }

            composable(AppRoutes.PROJECT_DETAILS) { entry ->
                val projectId = entry.arguments?.getString(AppRoutes.PROJECT_ID_ARGUMENT)
                val project = projects.firstOrNull { it.id == projectId }

                if (project == null) {
                    MissingScreen(true, "Loading project…") { nav.popBackStack() }
                } else {
                    ProjectDetailsScreen(
                        project = project,
                        onBack = {
                            nav.popBackStack()
                        },
                        onEdit = {
                            nav.navigateToEditProject(project.id)
                        },
                        onOpenTasks = {
                            nav.navigateToProjectTasks(project.id)
                        },
                        onOpenFiles = {
                            nav.navigateToProjectFiles(project.id)
                        },
                        onOpenTeam = {
                            nav.navigateToTeam()
                        },
                        onTabSelected = onTabSelected,
                        onNew = onNew,
                        tasks = tasksForProject(project, tasks),
                        canManage = canManage(project),
                        isOwner = project.myRole == MemberRole.OWNER,
                        onOpenChat = {
                            nav.navigateToProjectChat(project.id)
                        },
                        onAddTask = {
                            nav.navigateToNewTask(project.name)
                        },
                        onArchiveToggle = {
                            viewModel.setArchived(project.id, !project.archived)
                        },
                        onLeave = {
                            viewModel.leaveProject(project.id)
                            nav.popBackStack()
                            toast("You left ${project.name}")
                        },
                    )
                }
            }

            // ---------------------------------------------------------------
            // Files
            // ---------------------------------------------------------------
            composable(AppRoutes.FILES) {
                FilesScreen(
                    files = state.files,
                    onBack = {
                        nav.popBackStack()
                    },
                    onTabSelected = onTabSelected,
                    onNew = onNew,
                    projects = projects,
                    onUpload = { uri, projectId, onResult ->
                        viewModel.addFile(uri, projectId, onResult)
                    },
                    onOpen = openFile,
                    onDelete = viewModel::removeFile,
                )
            }

            composable(AppRoutes.PROJECT_FILES) { entry ->
                val projectId = entry.arguments?.getString(AppRoutes.PROJECT_ID_ARGUMENT).orEmpty()
                FilesScreen(
                    files = state.files,
                    onBack = {
                        nav.popBackStack()
                    },
                    onTabSelected = onTabSelected,
                    onNew = onNew,
                    projects = projects,
                    projectId = projectId,
                    onUpload = { uri, target, onResult ->
                        viewModel.addFile(uri, target, onResult)
                    },
                    onOpen = openFile,
                    onDelete = viewModel::removeFile,
                )
            }

            // ---------------------------------------------------------------
            // More, profile, team, chat
            // ---------------------------------------------------------------
            composable(AppRoutes.MORE) {
                MoreScreen(
                    onProjects = {
                        nav.navigateToProjects()
                    },
                    onTeam = {
                        nav.navigateToTeam()
                    },
                    onFiles = {
                        nav.navigateToFiles()
                    },
                    onMessages = {
                        nav.navigateToChats()
                    },
                    onNotifications = {
                        nav.navigateToNotifications()
                    },
                    onProfile = {
                        nav.navigateToProfileSettings()
                    },
                    onTabSelected = onTabSelected,
                    onNew = onNew,
                    user = user ?: UserAccount("", ""),
                    projectCount = projects.size,
                    memberCount = state.members.size,
                    fileCount = state.files.size,
                    unreadCount = notifications.count { it.isNew },
                )
            }

            composable(AppRoutes.PROFILE_SETTINGS) {
                ProfileSettingsScreen(
                    onBack = {
                        nav.popBackStack()
                    },
                    onResetPassword = {
                        val email = user?.email.orEmpty()
                        viewModel.sendPasswordReset(email) { error ->
                            toast(error ?: "We sent a password reset link to $email")
                        }
                    },
                    // Signing out or deleting the account clears the Firebase user;
                    // the auth-state effect above then opens Sign In.
                    onSignOut = {
                        viewModel.signOut()
                    },
                    onDeleteAccount = {},
                    user = user ?: UserAccount("", ""),
                    preferences = state.preferences,
                    projectCount = projects.size,
                    onPreferencesChange = viewModel::setPreferences,
                    onUpdateName = viewModel::updateProfile,
                    onChangePassword = { current, new, onResult ->
                        viewModel.changePassword(current, new, onResult)
                    },
                    onConfirmDelete = { password, onResult ->
                        viewModel.deleteAccount(password, onResult)
                    },
                    onOpenTeam = {
                        nav.navigateToTeam()
                    },
                    onLoadSamples = {
                        viewModel.loadSampleData { error -> toast(error ?: "Sample projects added") }
                    },
                )
            }

            composable(AppRoutes.TEAM) {
                TeamScreen(
                    members = state.members,
                    invitations = state.invitations,
                    projects = projects,
                    onInvite = {
                        nav.navigateToInviteMember()
                    },
                    onChats = {
                        nav.navigateToChats()
                    },
                    onProjectChat = { project ->
                        nav.navigateToProjectChat(project.id)
                    },
                    onRevoke = viewModel::revoke,
                    onTabSelected = onTabSelected,
                    onNew = onNew,
                    onNotifications = {
                        nav.navigateToNotifications()
                    },
                    onBack = {
                        nav.popBackStack()
                    },
                )
            }

            composable(AppRoutes.INVITE_MEMBER) {
                InviteMemberScreen(
                    memberCount = state.members.size,
                    projects = activeProjects.filter { it.myRole != MemberRole.VIEWER },
                    onBack = {
                        nav.popBackStack()
                    },
                    onInvite = { email, role, projectId, note ->
                        viewModel.invite(email, role, projectId, note).also { sent ->
                            if (sent) toast("Invitation sent to ${email.trim()}")
                        }
                    },
                )
            }

            composable(AppRoutes.CHATS) {
                ChatListScreen(
                    projects = projects,
                    messages = state.messages,
                    onBack = {
                        nav.popBackStack()
                    },
                    onProjectClick = { project ->
                        nav.navigateToProjectChat(project.id)
                    },
                    currentUserId = user?.userId.orEmpty(),
                )
            }

            composable(AppRoutes.PROJECT_CHAT) { entry ->
                val projectId = entry.arguments?.getString(AppRoutes.PROJECT_ID_ARGUMENT)
                val project = projects.firstOrNull { it.id == projectId }

                if (project == null) {
                    MissingScreen(state.loading, "This project is no longer available.") { nav.popBackStack() }
                } else {
                    ProjectChatScreen(
                        project = project,
                        messages = state.messages[project.id].orEmpty(),
                        memberCount = project.memberCount,
                        onBack = {
                            nav.popBackStack()
                        },
                        onMembers = {
                            nav.navigateToTeam()
                        },
                        onSend = { body, attachment ->
                            viewModel.send(project.id, body, attachment)
                        },
                        currentUserId = user?.userId.orEmpty(),
                        onOpenAttachment = openUrl,
                        canPost = project.myRole != MemberRole.VIEWER,
                    )
                }
            }
        }

        if (signedIn && state.loading) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .statusBarsPadding(),
            )
        }

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 78.dp),
        )
    }

    if (newItemSheet) {
        NewItemSheet(
            onDismiss = {
                newItemSheet = false
            },
            onTask = {
                newItemSheet = false
                nav.navigateToNewTask {
                    launchSingleTop = true
                }
            },
            onProject = {
                newItemSheet = false
                nav.navigateToNewProject {
                    launchSingleTop = true
                }
            },
        )
    }

    tasks.firstOrNull { it.id == deletingTaskId }?.let { task ->
        DeleteTaskDialog(
            task = task,
            onDismiss = {
                deletingTaskId = null
            },
            onConfirm = {
                deletingTaskId = null

                if (nav.currentDestination?.route == AppRoutes.TASK_DETAILS) {
                    nav.popBackStack()
                }

                tasksViewModel.delete(task.id)
            },
        )
    }
}

/** Shown when a route's project or task isn't loaded (yet) or was removed by a teammate. */
@Composable
private fun MissingScreen(loading: Boolean, message: String, onBack: () -> Unit) {
    NexaWorkspacePage(
        title = if (loading) "Loading…" else "Not available",
        subtitle = message,
        onBack = onBack,
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (loading) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            } else {
                Text(message, color = Muted)
            }
        }
    }
}
