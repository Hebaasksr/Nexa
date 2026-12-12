package com.nexa.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CropSquare
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Laptop
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DueSoonOrange = Color(0xFFE07A5F)

private val dashboardDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.ENGLISH)

@Composable
private fun currentGreeting(time: LocalTime = LocalTime.now()): String = when (time.hour) {
    in 5..11 -> stringResource(R.string.dashboard_greeting_morning)
    in 12..16 -> stringResource(R.string.dashboard_greeting_afternoon)
    else -> stringResource(R.string.dashboard_greeting_evening)
}

data class ProjectItem(
    val id: String,
    val title: String,
    val teamName: String,
    val taskCount: Int,
    val icon: ImageVector,
    val statusText: String,
    val statusBgColor: Color,
    val statusTextColor: Color,
    val progress: Float,
    val accentColor: Color
)

fun ProjectChannel.toProjectItem(taskCount: Int): ProjectItem {
    val (background, foreground, accent) = when (status) {
        "Completed" -> Triple(Color(0xFFE5F9F0), Color(0xFF00B862), Color(0xFF00B862))
        "Near Done" -> Triple(Color(0xFFECE4FF), Purple, Purple)
        "In Progress" -> Triple(Color(0xFFE5F7FF), Aqua, AccentCyan)
        "Archived" -> Triple(Sheet, Muted, Muted)
        else -> Triple(Color(0xFFE5F9F0), Color(0xFF00B862), Purple)
    }
    val icon = when {
        name.contains("Mobile", ignoreCase = true) || name.contains("App", ignoreCase = true) ->
            Icons.Outlined.Smartphone
        name.contains("Web", ignoreCase = true) -> Icons.Outlined.Laptop
        name.contains("Research", ignoreCase = true) -> Icons.Outlined.Science
        else -> Icons.Outlined.Folder
    }
    return ProjectItem(
        id = id,
        title = name,
        teamName = teamName,
        taskCount = taskCount,
        icon = icon,
        statusText = status,
        statusBgColor = background,
        statusTextColor = foreground,
        progress = progress.coerceIn(0, 100) / 100f,
        accentColor = accent
    )
}

data class DashboardUiState(
    val userName: String = "",
    val userRole: String = "",
    val greeting: String = "",
    val dateString: String = LocalDate.now().format(dashboardDateFormatter),
    val hasUnreadNotifications: Boolean = false,
    val activeProjectsCount: Int = 0,
    val myTasksCount: Int = 0,
    val dueSoonCount: Int = 0,
    val projects: List<ProjectItem> = emptyList(),
    val dueTodayTasksCount: Int = 0,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val selectedTab: Int = 0
)

@Composable
fun HomeRoute(
    modifier: Modifier = Modifier,
    userName: String = "",
    userRole: String = "",
    projects: List<ProjectItem> = emptyList(),
    activeProjectsCount: Int = projects.size,
    openTasksCount: Int = 0,
    dueSoonCount: Int = 0,
    dueTodayCount: Int = 0,
    hasUnreadNotifications: Boolean = false,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    selectedTab: Int = 0,
    onNavigateToProjectDetails: (String) -> Unit = {},
    onNavigateToViewAllProjects: () -> Unit = {},
    onNavigateToCreateTask: () -> Unit = {},
    onNavigateToNotifications: () -> Unit = {},
    onNavigateToMessages: () -> Unit = {},
    onNavigateToReviewTasks: () -> Unit = {},
    onTabSelected: (Int) -> Unit = {},
    onOpenSearch: (() -> Unit)? = null
) {
    val uiState = DashboardUiState(
        userName = userName,
        userRole = userRole,
        greeting = currentGreeting(),
        hasUnreadNotifications = hasUnreadNotifications,
        activeProjectsCount = activeProjectsCount,
        myTasksCount = openTasksCount,
        dueSoonCount = dueSoonCount,
        projects = projects,
        dueTodayTasksCount = dueTodayCount,
        isLoading = isLoading,
        errorMessage = errorMessage,
        selectedTab = selectedTab
    )

    HomeScreen(
        uiState = uiState,
        onTabSelected = onTabSelected,
        onProjectClick = onNavigateToProjectDetails,
        onViewAllProjectsClick = onNavigateToViewAllProjects,
        onCreateTaskClick = onNavigateToCreateTask,
        onNotificationsClick = onNavigateToNotifications,
        onMessagesClick = onNavigateToMessages,
        onReviewTasksClick = onNavigateToReviewTasks,
        modifier = modifier,
        onOpenSearch = onOpenSearch
    )
}

@Composable
fun HomeScreen(
    uiState: DashboardUiState,
    onTabSelected: (Int) -> Unit,
    onProjectClick: (String) -> Unit,
    onViewAllProjectsClick: () -> Unit,
    onCreateTaskClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onMessagesClick: () -> Unit,
    onReviewTasksClick: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenSearch: (() -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme

    Scaffold(
        containerColor = DarkBackground,
        bottomBar = {
            NexaBottomNavigationBar(
                selectedTab = uiState.selectedTab,
                onTabSelected = onTabSelected,
                onCreateTaskClick = onCreateTaskClick
            )
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            DashboardHeader(
                uiState = uiState,
                onNotificationsClick = onNotificationsClick,
                onMessagesClick = onMessagesClick
            )

            Surface(
                color = colors.background,
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 24.dp)
                ) {
                    if (!uiState.errorMessage.isNullOrBlank()) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = colors.errorContainer),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ErrorOutline,
                                    contentDescription = stringResource(R.string.cd_error_icon),
                                    tint = colors.error,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = uiState.errorMessage,
                                    color = colors.error,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = { onOpenSearch?.invoke() },
                            enabled = onOpenSearch != null,
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp),
                            shape = RoundedCornerShape(28.dp),
                            color = colors.surface,
                            shadowElevation = 2.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = stringResource(id = R.string.cd_search),
                                    tint = colors.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = stringResource(id = R.string.dashboard_search_placeholder),
                                    color = colors.onSurfaceVariant,
                                    fontSize = 14.sp,
                                    maxLines = 1
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.primary)
                                .clickable { onViewAllProjectsClick() }
                        ) {
                            Icon(
                                imageVector = Icons.Default.GridView,
                                contentDescription = stringResource(R.string.cd_grid_view),
                                tint = colors.onPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MetricCard(
                            count = uiState.activeProjectsCount.toString(),
                            label = stringResource(R.string.dashboard_metric_active_projects),
                            accentColor = colors.primary,
                            modifier = Modifier.weight(1f)
                        )
                        MetricCard(
                            count = uiState.myTasksCount.toString(),
                            label = stringResource(R.string.dashboard_metric_my_tasks),
                            accentColor = AccentCyan,
                            modifier = Modifier.weight(1f)
                        )
                        MetricCard(
                            count = uiState.dueSoonCount.toString(),
                            label = stringResource(R.string.dashboard_metric_due_soon),
                            accentColor = DueSoonOrange,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(28.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.dashboard_my_projects),
                            color = colors.onBackground,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )

                        TextButton(onClick = onViewAllProjectsClick) {
                            Text(
                                text = stringResource(R.string.dashboard_view_all),
                                color = colors.primary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    when {
                        uiState.isLoading -> {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp)
                            ) {
                                CircularProgressIndicator(color = colors.primary)
                            }
                        }

                        uiState.projects.isEmpty() -> {
                            DashboardEmptyProjectsCard(
                                onActionClick = onViewAllProjectsClick
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                        }

                        else -> {
                            uiState.projects.forEach { project ->
                                ProjectCard(
                                    project = project,
                                    onClick = { onProjectClick(project.id) }
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Card(
                        onClick = onReviewTasksClick,
                        shape = CardShape,
                        colors = CardDefaults.cardColors(containerColor = colors.primary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(text = "⚡", fontSize = 16.sp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = when (uiState.dueTodayTasksCount) {
                                        0 -> stringResource(R.string.dashboard_due_none)
                                        1 -> stringResource(R.string.dashboard_due_one)
                                        else -> stringResource(
                                            R.string.dashboard_due_many,
                                            uiState.dueTodayTasksCount
                                        )
                                    },
                                    color = colors.onPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = colors.onPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun DashboardEmptyProjectsCard(
    onActionClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Card(
        shape = CardShape,
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .background(colors.primaryContainer, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Outlined.FolderOpen,
                    contentDescription = stringResource(R.string.cd_empty_projects),
                    tint = colors.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.dashboard_empty_projects_title),
                color = colors.onSurface,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.dashboard_empty_projects_desc),
                color = colors.onSurfaceVariant,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(12.dp))
            TextButton(onClick = onActionClick) {
                Text(
                    text = stringResource(R.string.dashboard_browse_projects),
                    color = colors.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun DashboardHeader(
    uiState: DashboardUiState,
    onNotificationsClick: () -> Unit,
    onMessagesClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val messagesDescription = stringResource(R.string.cd_messages)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(DarkBackground)
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = R.drawable.nexa_logo),
                contentDescription = stringResource(R.string.cd_nexa_logo),
                modifier = Modifier.height(42.dp)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box {
                    IconButton(
                        onClick = onNotificationsClick,
                        modifier = Modifier
                            .size(42.dp)
                            .background(SurfaceDark, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = stringResource(R.string.cd_notifications),
                            tint = Color(0xFFFFD54F),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    if (uiState.hasUnreadNotifications) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(Color(0xFFFF5252), CircleShape)
                                .border(1.5.dp, DarkBackground, CircleShape)
                                .align(Alignment.TopEnd)
                        )
                    }
                }

                IconButton(
                    onClick = onMessagesClick,
                    modifier = Modifier
                        .size(42.dp)
                        .background(SurfaceDark, CircleShape)
                        .semantics { contentDescription = messagesDescription }
                ) {
                    Canvas(modifier = Modifier.size(18.dp)) {
                        val w = size.width
                        val h = size.height
                        drawRoundRect(
                            color = HeaderMuted,
                            topLeft = Offset.Zero,
                            size = Size(w, h * 0.82f),
                            cornerRadius = CornerRadius(w * 0.35f, h * 0.35f),
                            style = Stroke(width = 1.6.dp.toPx())
                        )
                        val dotRadius = 1.2.dp.toPx()
                        listOf(0.30f, 0.50f, 0.70f).forEach { xRatio ->
                            drawCircle(
                                color = HeaderMuted,
                                radius = dotRadius,
                                center = Offset(w * xRatio, h * 0.41f)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProfileAvatarImage()
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(text = uiState.greeting, color = HeaderMuted, fontSize = 13.sp)
                    Text(
                        text = uiState.userName,
                        color = colors.onPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(text = uiState.userRole, color = TextMutedLabel, fontSize = 13.sp)
                }
            }

            Box(
                modifier = Modifier
                    .background(SurfaceDark, RoundedCornerShape(16.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = uiState.dateString,
                    color = HeaderMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
fun MetricCard(
    count: String,
    label: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier.height(100.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(accentColor)
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = count,
                    color = accentColor,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = label,
                    color = colors.onSurfaceVariant,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun ProjectCard(
    project: ProjectItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val tasksLabel = pluralStringResource(
        id = R.plurals.dashboard_project_tasks,
        count = project.taskCount,
        project.taskCount
    )

    Card(
        onClick = onClick,
        shape = CardShape,
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(96.dp)
                    .background(project.accentColor)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(42.dp)
                                .background(project.statusBgColor, RoundedCornerShape(12.dp))
                        ) {
                            Icon(
                                imageVector = project.icon,
                                contentDescription = null,
                                tint = colors.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            Text(
                                text = project.title,
                                color = colors.onSurface,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(
                                    R.string.dashboard_project_subtitle,
                                    project.teamName,
                                    tasksLabel
                                ),
                                color = colors.onSurfaceVariant,
                                fontSize = 12.sp
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .background(project.statusBgColor, RoundedCornerShape(14.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(project.statusTextColor, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = project.statusText,
                                color = project.statusTextColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    LinearProgressIndicator(
                        progress = { project.progress },
                        color = project.accentColor,
                        trackColor = colors.outline,
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(
                            R.string.dashboard_progress_percent,
                            (project.progress * 100).toInt()
                        ),
                        color = project.accentColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun ProfileAvatarImage(modifier: Modifier = Modifier) {
    val avatarDescription = stringResource(R.string.cd_profile_avatar)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(54.dp)
            .border(2.dp, AccentCyan, CircleShape)
            .padding(2.dp)
            .clip(CircleShape)
            .background(SurfaceDark)
            .semantics { contentDescription = avatarDescription }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val hairColor = Color(0xFF1C1412)

            drawCircle(color = Color(0xFF262A56))

            drawPath(
                path = Path().apply {
                    moveTo(w * 0.10f, h)
                    lineTo(w * 0.26f, h * 0.64f)
                    lineTo(w * 0.74f, h * 0.64f)
                    lineTo(w * 0.90f, h)
                    close()
                },
                color = Color(0xFF121528)
            )

            drawPath(
                path = Path().apply {
                    moveTo(w * 0.42f, h * 0.64f)
                    lineTo(w * 0.50f, h * 0.82f)
                    lineTo(w * 0.58f, h * 0.64f)
                    close()
                },
                color = Color.White
            )

            drawRect(
                color = Color(0xFFDCA988),
                topLeft = Offset(w * 0.44f, h * 0.48f),
                size = Size(w * 0.12f, h * 0.18f)
            )

            drawCircle(color = hairColor, radius = w * 0.34f, center = Offset(w * 0.50f, h * 0.36f))
            drawOval(
                color = Color(0xFFE8B695),
                topLeft = Offset(w * 0.32f, h * 0.22f),
                size = Size(w * 0.36f, h * 0.38f)
            )

            drawCircle(color = hairColor, radius = w * 0.12f, center = Offset(w * 0.26f, h * 0.30f))
            drawCircle(color = hairColor, radius = w * 0.12f, center = Offset(w * 0.74f, h * 0.30f))
            drawCircle(color = hairColor, radius = w * 0.13f, center = Offset(w * 0.30f, h * 0.42f))
            drawCircle(color = hairColor, radius = w * 0.13f, center = Offset(w * 0.70f, h * 0.42f))
            drawOval(
                color = hairColor,
                topLeft = Offset(w * 0.30f, h * 0.14f),
                size = Size(w * 0.40f, h * 0.16f)
            )

            drawCircle(color = hairColor, radius = w * 0.025f, center = Offset(w * 0.42f, h * 0.38f))
            drawCircle(color = hairColor, radius = w * 0.025f, center = Offset(w * 0.58f, h * 0.38f))

            drawArc(
                color = Color(0xFF8C4C3E),
                startAngle = 20f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(w * 0.43f, h * 0.44f),
                size = Size(w * 0.14f, h * 0.09f),
                style = Stroke(width = 2.dp.toPx())
            )
        }
    }
}

@Composable
fun NexaBottomNavigationBar(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    onCreateTaskClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        color = colors.surface,
        tonalElevation = 8.dp,
        shadowElevation = 12.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomNavItem(
                icon = Icons.Outlined.Home,
                label = stringResource(R.string.nav_home),
                isSelected = selectedTab == 0,
                onClick = { onTabSelected(0) }
            )
            BottomNavItem(
                icon = Icons.Outlined.Check,
                label = stringResource(R.string.nav_tasks),
                isSelected = selectedTab == 1,
                onClick = { onTabSelected(1) }
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.primary)
                    .clickable(onClick = onCreateTaskClick)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = colors.onPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = stringResource(R.string.nav_new),
                        color = colors.onPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            BottomNavItem(
                icon = Icons.Outlined.CropSquare,
                label = stringResource(R.string.nav_calendar),
                isSelected = selectedTab == 3,
                onClick = { onTabSelected(3) }
            )
            BottomNavItem(
                icon = Icons.Outlined.Menu,
                label = stringResource(R.string.nav_more),
                isSelected = selectedTab == 4,
                onClick = { onTabSelected(4) }
            )
        }
    }
}

@Composable
fun BottomNavItem(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val itemColor = if (isSelected) colors.primary else colors.onSurfaceVariant

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (isSelected) colors.primaryContainer else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = itemColor,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                color = itemColor,
                fontSize = 11.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun HomeScreenPreview() {
    NexaTheme {
        HomeRoute()
    }
}