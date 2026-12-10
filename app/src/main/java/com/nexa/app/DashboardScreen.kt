package com.nexa.app

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Laptop
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.LocalTime

/**
- Project item model representing items in "My Projects" list.
 */
data class ProjectItem(
    val id: String,
    val title: String,
    val category: String,
    val iconEmoji: String,
    val statusText: String,
    val statusBgColor: Color,
    val statusTextColor: Color,
    val progress: Float, // 0.0 to 1.0
    val accentColor: Color,
)

/**
- UI State data class for Dashboard / Home Screen.
- Fully hoisted for easy ViewModel binding.
 */
data class DashboardUiState(
    val userName: String = "Heba Askar",
    val userRole: String = "Product Designer",
    val greeting: String = "Good morning 👋",
    val dateString: String = LocalDate.now().format(headerDate),
    val hasUnreadNotifications: Boolean = true,
    val activeProjectsCount: Int = 3,
    val myTasksCount: Int = 5,
    val dueSoonCount: Int = 2,
    val projects: List<ProjectItem> = listOf(
        ProjectItem(
            id = "redesign",
            title = "Mobile App Redesign",
            category = "UI/UX Design · Team Project",
            iconEmoji = "📱",
            statusText = "Active",
            statusBgColor = Color(0xFFE5F9F0),
            statusTextColor = Color(0xFF00B862),
            progress = 0.60f,
            accentColor = Color(0xFF6C47FF)
        ),
        ProjectItem(
            id = "website",
            title = "Website Development",
            category = "Frontend · Personal",
            iconEmoji = "💻",
            statusText = "In Progress",
            statusBgColor = Color(0xFFE5F7FF),
            statusTextColor = Color(0xFF0096C7),
            progress = 0.35f,
            accentColor = Color(0xFF00E5FF)
        ),
        ProjectItem(
            id = "research",
            title = "Research Platform",
            category = "Research · Group Project",
            iconEmoji = "🔬",
            statusText = "Near Done",
            statusBgColor = Color(0xFFF1EBFF),
            statusTextColor = Color(0xFF6C47FF),
            progress = 0.80f,
            accentColor = Color(0xFF6C47FF)
        )
    ),
    val dueTodayTasksCount: Int = 2,
    val selectedTab: Int = 0
)

/**
- Maps a workspace project to the card model used on the dashboard.
 */
fun ProjectChannel.toProjectItem(taskCount: Int): ProjectItem {
    val (background, foreground, accent) = when (status) {
        "Completed" -> Triple(Color(0xFFE5F9F0), Color(0xFF00B862), Color(0xFF00B862))
        "Near Done" -> Triple(Color(0xFFF1EBFF), Color(0xFF6C47FF), Color(0xFF6C47FF))
        "In Progress" -> Triple(Color(0xFFE5F7FF), Color(0xFF0096C7), Color(0xFF00BFCB))
        "Archived" -> Triple(Color(0xFFF1F5F9), Color(0xFF64748B), Color(0xFF94A3B8))
        else -> Triple(Color(0xFFE5F9F0), Color(0xFF00B862), Color(0xFF6C47FF))
    }
    return ProjectItem(
        id = id,
        title = name,
        category = "$teamName · $taskCount ${if (taskCount == 1) "task" else "tasks"}",
        iconEmoji = "📁",
        statusText = status,
        statusBgColor = background,
        statusTextColor = foreground,
        progress = progress.coerceIn(0, 100) / 100f,
        accentColor = accent,
    )
}

private fun greetingFor(time: LocalTime): String = when (time.hour) {
    in 5..11 -> "Good morning 👋"
    in 12..16 -> "Good afternoon 👋"
    else -> "Good evening 👋"
}

/**
- Home screen. All numbers and projects come from the workspace data.
 */
@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    userName: String = "Heba Askar",
    userRole: String = "Product Designer",
    projects: List<ProjectItem> = DashboardUiState().projects,
    activeProjectsCount: Int = projects.size,
    openTasksCount: Int = 5,
    dueSoonCount: Int = 2,
    dueTodayCount: Int = 2,
    hasUnreadNotifications: Boolean = true,
    onNavigateToProjectDetails: (String) -> Unit = {},
    onNavigateToViewAllProjects: () -> Unit = {},
    onNavigateToCreateTask: () -> Unit = {},
    onNavigateToNotifications: () -> Unit = {},
    onNavigateToMessages: () -> Unit = {},
    onNavigateToReviewTasks: () -> Unit = {},
    onTabSelected: (Int) -> Unit = {},
    onOpenSearch: () -> Unit = {},
) {
    val uiState = DashboardUiState(
        userName = userName,
        userRole = userRole,
        greeting = greetingFor(LocalTime.now()),
        hasUnreadNotifications = hasUnreadNotifications,
        activeProjectsCount = activeProjectsCount,
        myTasksCount = openTasksCount,
        dueSoonCount = dueSoonCount,
        projects = projects,
        dueTodayTasksCount = dueTodayCount,
        selectedTab = 0,
    )

    HomeContent(
        uiState = uiState,
        onTabSelected = onTabSelected,
        onProjectClick = onNavigateToProjectDetails,
        onViewAllProjectsClick = onNavigateToViewAllProjects,
        onCreateTaskClick = onNavigateToCreateTask,
        onNotificationsClick = onNavigateToNotifications,
        onMessagesClick = onNavigateToMessages,
        onReviewTasksClick = onNavigateToReviewTasks,
        onOpenSearch = onOpenSearch,
        modifier = modifier,
    )
}

/**
- Stateless Composable UI for Dashboard / Home Screen.
 */
@Composable
fun HomeContent(
    uiState: DashboardUiState,
    onTabSelected: (Int) -> Unit,
    onProjectClick: (String) -> Unit,
    onViewAllProjectsClick: () -> Unit,
    onCreateTaskClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onMessagesClick: () -> Unit,
    onReviewTasksClick: () -> Unit,
    onOpenSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
            // Dark Header Section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DarkBackground)
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                // Top Bar: Logo & Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Actual Image Logo from res/drawable
                    Image(
                        painter = painterResource(id = R.drawable.nexa_logo),
                        contentDescription = "NEXA Logo",
                        modifier = Modifier.height(42.dp)
                    )

                    // Notification & Message Icons
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        // Notification Bell with Badge Dot
                        Box {
                            IconButton(
                                onClick = onNotificationsClick,
                                modifier = Modifier
                                    .size(42.dp)
                                    .background(Color(0xFF191C3B), CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = "Notifications",
                                    tint = Color(0xFFFFD54F),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            // Red Badge Dot (only when there are unread notifications)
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

                        // Chat Bubble Button
                        IconButton(
                            onClick = onMessagesClick,
                            modifier = Modifier
                                .size(42.dp)
                                .background(Color(0xFF191C3B), CircleShape)
                        ) {
                            Canvas(modifier = Modifier.size(18.dp)) {
                                val w = size.width
                                val h = size.height
                                drawRoundRect(
                                    color = Color.LightGray,
                                    topLeft = Offset(0f, 0f),
                                    size = Size(w, h * 0.82f),
                                    cornerRadius = CornerRadius(w * 0.35f, h * 0.35f),
                                    style = Stroke(width = 1.6.dp.toPx())
                                )
                                // 3 dots inside chat bubble
                                drawCircle(color = Color.LightGray, radius = 1.2.dp.toPx(), center = Offset(w * 0.30f, h * 0.41f))
                                drawCircle(color = Color.LightGray, radius = 1.2.dp.toPx(), center = Offset(w * 0.50f, h * 0.41f))
                                drawCircle(color = Color.LightGray, radius = 1.2.dp.toPx(), center = Offset(w * 0.70f, h * 0.41f))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Profile Greeting & Date Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // User Avatar Image Container
                        ProfileAvatarImage()

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            Text(
                                text = uiState.greeting,
                                color = Color.LightGray,
                                fontSize = 13.sp
                            )
                            Text(
                                text = uiState.userName,
                                color = Color.White,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = uiState.userRole,
                                color = TextMuted,
                                fontSize = 13.sp
                            )
                        }
                    }

                    // Date Capsule Badge
                    Box(
                        modifier = Modifier
                            .background(Color(0xFF191C3B), RoundedCornerShape(16.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = uiState.dateString,
                            color = Color(0xFFA8B1D0),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }

            // White Main Body Container (Scrollable)
            Surface(
                color = Color(0xFFF7F8FC),
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 24.dp)
                ) {
                    // Search Bar Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = onOpenSearch,
                            shape = RoundedCornerShape(24.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, Color(0xFFF0F2F8)),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    tint = Color(0xFF8F9BB3),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Search projects, tasks or files...",
                                    color = Color(0xFF8F9BB3),
                                    fontSize = 14.sp,
                                    maxLines = 1
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        // Grid Category Button
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(PrimaryPurple)
                                .clickable(onClick = onViewAllProjectsClick)
                        ) {
                            Icon(
                                imageVector = Icons.Default.GridView,
                                contentDescription = "Grid View",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Metrics Summary Cards Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MetricCard(
                            count = uiState.activeProjectsCount.toString(),
                            label = "Active Projects",
                            countColor = PrimaryPurple,
                            topAccentColor = PrimaryPurple,
                            modifier = Modifier.weight(1f)
                        )
                        MetricCard(
                            count = uiState.myTasksCount.toString(),
                            label = "My Tasks",
                            countColor = AccentCyan,
                            topAccentColor = AccentCyan,
                            modifier = Modifier.weight(1f)
                        )
                        MetricCard(
                            count = uiState.dueSoonCount.toString(),
                            label = "Due Soon",
                            countColor = Color(0xFFE07A5F),
                            topAccentColor = Color(0xFFE07A5F),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(28.dp))

                    // "My Projects" Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "My Projects",
                            color = Color(0xFF1E293B),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )

                        TextButton(onClick = onViewAllProjectsClick) {
                            Text(
                                text = "View all ›",
                                color = PrimaryPurple,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Project Cards List
                    if (uiState.projects.isEmpty()) {
                        Text(
                            text = "No active projects yet. Tap New to create your first project.",
                            color = Color(0xFF64748B),
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                    }
                    uiState.projects.forEach { project ->
                        ProjectCard(
                            project = project,
                            onClick = { onProjectClick(project.id) }
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Due Tasks Today Alert Banner
                    Card(
                        onClick = onReviewTasksClick,
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = PrimaryPurple),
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
                                Text(
                                    text = "⚡",
                                    fontSize = 16.sp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = when (uiState.dueTodayTasksCount) {
                                        0 -> "Nothing due today — tap to see your tasks"
                                        1 -> "1 task due today — tap to review"
                                        else -> "${uiState.dueTodayTasksCount} tasks due today — tap to review"
                                    },
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "Review Tasks",
                                tint = Color.White,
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

/**
- Metric Card Component for top dashboard summary.
 */
@Composable
fun MetricCard(
    count: String,
    label: String,
    countColor: Color,
    topAccentColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier.height(100.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Top Colored Border Line
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(topAccentColor)
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = count,
                    color = countColor,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = label,
                    color = Color(0xFF64748B),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

/**
- Project Item Card Component.
 */
@Composable
fun ProjectCard(
    project: ProjectItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth()
        ) {
            // Left Accent Bar Line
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
                        // Project Icon Badge
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(42.dp)
                                .background(project.statusBgColor, RoundedCornerShape(12.dp))
                        ) {
                            val iconVector = when (project.title) {
                                "Mobile App Redesign" -> Icons.Outlined.Smartphone
                                "Website Development" -> Icons.Outlined.Laptop
                                "Research Platform" -> Icons.Outlined.Science
                                else -> null
                            }
                            if (iconVector != null) {
                                Icon(
                                    imageVector = iconVector,
                                    contentDescription = project.title,
                                    tint = Color(0xFF1E293B),
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Text(
                                    text = project.iconEmoji,
                                    fontSize = 20.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            Text(
                                text = project.title,
                                color = Color(0xFF0F172A),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = project.category,
                                color = Color(0xFF64748B),
                                fontSize = 12.sp
                            )
                        }
                    }

                    // Status Pill Badge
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

                // Progress Bar & Percentage Text
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    LinearProgressIndicator(
                        progress = { project.progress },
                        color = project.accentColor,
                        trackColor = Color(0xFFE2E8F0),
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Text(
                        text = "${(project.progress * 100).toInt()}%",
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
fun ProfileAvatarImage(
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(54.dp)
            .border(2.dp, AccentCyan, CircleShape)
            .padding(2.dp)
            .clip(CircleShape)
            .background(Color(0xFF191C3B))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Background fill
            drawCircle(color = Color(0xFF262A56))

            // Dark Jacket / Blazer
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

            // Inner White Top V-neck
            drawPath(
                path = Path().apply {
                    moveTo(w * 0.42f, h * 0.64f)
                    lineTo(w * 0.50f, h * 0.82f)
                    lineTo(w * 0.58f, h * 0.64f)
                    close()
                },
                color = Color.White
            )

            // Neck
            drawRect(
                color = Color(0xFFDCA988),
                topLeft = Offset(w * 0.44f, h * 0.48f),
                size = Size(w * 0.12f, h * 0.18f)
            )

            // Back Hair Base
            drawCircle(
                color = Color(0xFF1C1412),
                radius = w * 0.34f,
                center = Offset(w * 0.50f, h * 0.36f)
            )

            // Face (Skin tone)
            drawOval(
                color = Color(0xFFE8B695),
                topLeft = Offset(w * 0.32f, h * 0.22f),
                size = Size(w * 0.36f, h * 0.38f)
            )

            // Curly Hair Details
            drawCircle(
                color = Color(0xFF1C1412),
                radius = w * 0.12f,
                center = Offset(w * 0.26f, h * 0.30f)
            )
            drawCircle(
                color = Color(0xFF1C1412),
                radius = w * 0.12f,
                center = Offset(w * 0.74f, h * 0.30f)
            )
            drawCircle(
                color = Color(0xFF1C1412),
                radius = w * 0.13f,
                center = Offset(w * 0.30f, h * 0.42f)
            )
            drawCircle(
                color = Color(0xFF1C1412),
                radius = w * 0.13f,
                center = Offset(w * 0.70f, h * 0.42f)
            )
            drawOval(
                color = Color(0xFF1C1412),
                topLeft = Offset(w * 0.30f, h * 0.14f),
                size = Size(w * 0.40f, h * 0.16f)
            )

            // Eyes
            drawCircle(
                color = Color(0xFF1C1412),
                radius = w * 0.025f,
                center = Offset(w * 0.42f, h * 0.38f)
            )
            drawCircle(
                color = Color(0xFF1C1412),
                radius = w * 0.025f,
                center = Offset(w * 0.58f, h * 0.38f)
            )

            // Smile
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

/**
- Bottom Navigation Bar matching NEXA Design System.
 */
@Composable
fun NexaBottomNavigationBar(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    onCreateTaskClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.White,
        tonalElevation = 8.dp,
        shadowElevation = 12.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Tab 0: Home
            BottomNavItem(
                icon = Icons.Outlined.Home,
                label = "Home",
                isSelected = selectedTab == 0,
                onClick = { onTabSelected(0) }
            )

            // Tab 1: Tasks
            BottomNavItem(
                icon = Icons.Outlined.Check,
                label = "Tasks",
                isSelected = selectedTab == 1,
                onClick = { onTabSelected(1) }
            )

            // Center Action: New (+)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onCreateTaskClick() }
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(52.dp)
                        .background(PrimaryPurple, RoundedCornerShape(18.dp))
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "New",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "New",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Tab 3: Calendar
            BottomNavItem(
                icon = Icons.Outlined.CropSquare,
                label = "Calendar",
                isSelected = selectedTab == 3,
                onClick = { onTabSelected(3) }
            )

            // Tab 4: More
            BottomNavItem(
                icon = Icons.Outlined.Menu,
                label = "More",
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
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (isSelected) Color(0xFFF1EBFF) else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isSelected) PrimaryPurple else Color(0xFF94A3B8),
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                color = if (isSelected) PrimaryPurple else Color(0xFF94A3B8),
                fontSize = 11.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun HomeScreenPreview() {
    Project_M3Theme {
        HomeScreen()
    }
}
