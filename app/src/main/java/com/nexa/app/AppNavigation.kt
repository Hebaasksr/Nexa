package com.nexa.app

import androidx.navigation.NavController
import androidx.navigation.NavOptionsBuilder

private fun NavController.navigateToTopLevel(route: String) {
    if (currentDestination?.route == route) return
    navigate(route) {
        popUpTo(AppRoutes.HOME) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

fun NavController.navigateToHomeTab() = navigateToTopLevel(AppRoutes.HOME)
fun NavController.navigateToTaskList() = navigateToTopLevel(AppRoutes.TASKS)
fun NavController.navigateToCalendar() = navigateToTopLevel(AppRoutes.CALENDAR)
fun NavController.navigateToMore() = navigateToTopLevel(AppRoutes.MORE)

fun NavController.navigateToNewTask(projectName: String? = null) = navigate(AppRoutes.newTask(projectName))
fun NavController.navigateToNewTask(builder: NavOptionsBuilder.() -> Unit) = navigate(AppRoutes.newTask(), builder)
fun NavController.navigateToTaskDetails(taskId: String) = navigate(AppRoutes.taskDetails(taskId))
fun NavController.navigateToEditTask(taskId: String) = navigate(AppRoutes.editTask(taskId))

fun NavController.navigateToSearch() = navigate(AppRoutes.SEARCH)
fun NavController.navigateToNotifications() = navigate(AppRoutes.NOTIFICATIONS)
fun NavController.navigateToProjects() = navigate(AppRoutes.PROJECTS)
fun NavController.navigateToNewProject() = navigate(AppRoutes.PROJECT_NEW)
fun NavController.navigateToNewProject(builder: NavOptionsBuilder.() -> Unit) = navigate(AppRoutes.PROJECT_NEW, builder)
fun NavController.navigateToProjectDetails(projectId: String) = navigate(AppRoutes.projectDetails(projectId))
fun NavController.navigateToProjectDetails(
    projectId: String,
    builder: NavOptionsBuilder.() -> Unit,
) = navigate(AppRoutes.projectDetails(projectId), builder)
fun NavController.navigateToEditProject(projectId: String) = navigate(AppRoutes.editProject(projectId))
fun NavController.navigateToProjectTasks(projectId: String) = navigate(AppRoutes.projectTasks(projectId))
fun NavController.navigateToProjectFiles(projectId: String) = navigate(AppRoutes.projectFiles(projectId))
fun NavController.navigateToFiles() = navigate(AppRoutes.FILES)
fun NavController.navigateToProfileSettings() = navigate(AppRoutes.PROFILE_SETTINGS)
fun NavController.navigateToTeam() = navigate(AppRoutes.TEAM)
fun NavController.navigateToInviteMember() = navigate(AppRoutes.INVITE_MEMBER)
fun NavController.navigateToChats() = navigate(AppRoutes.CHATS)
fun NavController.navigateToProjectChat(projectId: String) = navigate(AppRoutes.projectChat(projectId))

/** After sign-in: open Home and remove the sign-in screens from the back stack. */
fun NavController.openHomeAfterSignIn() = navigate(AppRoutes.HOME) {
    popUpTo(graph.id) { inclusive = true }
    launchSingleTop = true
}

/** After sign-out or account deletion: show Sign In with nothing behind it. */
fun NavController.openSignIn() = navigate(AppRoutes.LOGIN) {
    popUpTo(graph.id) { inclusive = true }
    launchSingleTop = true
}
