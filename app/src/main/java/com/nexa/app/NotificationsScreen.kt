package com.nexa.app

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * UI state for the Notifications screen.
 */
data class NotificationsUiState(
    val unreadCount: Int = 0,
    val workspaceName: String = "Product workspace",
    val todayNotifications: List<NotificationItem> = emptyList(),
    val earlierNotifications: List<NotificationItem> = emptyList(),
    val selectedTab: Int = 4,
)

/**
 * Notifications screen. The list comes from the workspace data (tasks, chat, invitations);
 * read state is kept by the view model so it survives navigation and restarts.
 */
@Composable
fun NotificationsScreen(
    notifications: List<NotificationItem>,
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onMarkAllAsRead: () -> Unit = {},
    onNotificationClick: (NotificationItem) -> Unit = {},
    onTabSelected: (Int) -> Unit = {},
    onCreateTaskClick: () -> Unit = {},
) {
    val uiState = NotificationsUiState(
        unreadCount = notifications.count { it.isNew },
        todayNotifications = notifications.filter { it.isToday },
        earlierNotifications = notifications.filterNot { it.isToday },
    )

    NotificationsContent(
        uiState = uiState,
        onBackClick = onBackClick,
        onSettingsClick = onSettingsClick,
        onMarkAllAsReadClick = onMarkAllAsRead,
        onNotificationClick = onNotificationClick,
        onTabSelected = onTabSelected,
        onCreateTaskClick = onCreateTaskClick,
        modifier = modifier,
    )
}

/**
 * Stateless Composable UI for Notifications Screen.
 */
@Composable
fun NotificationsContent(
    uiState: NotificationsUiState,
    onBackClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onMarkAllAsReadClick: () -> Unit,
    onNotificationClick: (NotificationItem) -> Unit,
    onTabSelected: (Int) -> Unit,
    onCreateTaskClick: () -> Unit,
    modifier: Modifier = Modifier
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
                // Top Navigation Row (Back Button & Settings Button)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier
                            .size(42.dp)
                            .background(Color(0xFF191C3B), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChevronLeft,
                            contentDescription = "Back",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    TextButton(onClick = onSettingsClick) {
                        Text(
                            text = "Settings",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Title & Subtitle Section
                Text(
                    text = "Notifications",
                    color = Color.White,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "${uiState.unreadCount} unread · ${uiState.workspaceName}",
                    color = TextMuted,
                    fontSize = 14.sp
                )

                Spacer(modifier = Modifier.height(12.dp))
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
                    // Today Header Row & "Mark all as read"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Today",
                            color = Color(0xFF0F172A),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )

                        TextButton(onClick = onMarkAllAsReadClick, enabled = uiState.unreadCount > 0) {
                            Text(
                                text = "Mark all as read",
                                color = PrimaryPurple,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Today Notification Cards List
                    if (uiState.todayNotifications.isEmpty()) {
                        Text(
                            text = "You're all caught up. Deadlines and assignments will show up here.",
                            color = Color(0xFF64748B),
                            fontSize = 14.sp,
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                    uiState.todayNotifications.forEach { item ->
                        NotificationCard(
                            item = item,
                            onClick = { onNotificationClick(item) }
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Earlier Section Header
                    Text(
                        text = "Earlier",
                        color = Color(0xFF0F172A),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Earlier Notification Cards List
                    if (uiState.earlierNotifications.isEmpty()) {
                        Text(
                            text = "No earlier notifications.",
                            color = Color(0xFF64748B),
                            fontSize = 14.sp,
                        )
                    }
                    uiState.earlierNotifications.forEach { item ->
                        NotificationCard(
                            item = item,
                            onClick = { onNotificationClick(item) }
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

/**
 * Notification Item Card Component.
 */
@Composable
fun NotificationCard(
    item: NotificationItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (icon: ImageVector, iconColor: Color) = when (item.iconType) {
        NotificationIconType.TASK_ASSIGNED -> Icons.Default.CheckCircleOutline to PrimaryPurple
        NotificationIconType.MENTION -> Icons.Default.AlternateEmail to PrimaryPurple
        NotificationIconType.DEADLINE -> Icons.Default.AccessTime to PrimaryPurple
        NotificationIconType.FILE_UPDATED -> Icons.AutoMirrored.Filled.InsertDriveFile to PrimaryPurple
        NotificationIconType.INVITATION -> Icons.Default.PersonAdd to AccentCyan
    }

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            // Header Row: Icon, Title & "New" Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier.size(22.dp)
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    Text(
                        text = item.title,
                        color = Color(0xFF0F172A),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // "New" Badge Pill
                if (item.isNew) {
                    Box(
                        modifier = Modifier
                            .background(Color(0xFFF1EBFF), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "New",
                            color = PrimaryPurple,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Body Description Text
            Text(
                text = item.bodyText,
                color = Color(0xFF334155),
                fontSize = 14.sp,
                lineHeight = 20.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Metadata Footer Link (Project & Time)
            Text(
                text = item.metadataText,
                color = Color(0xFF64748B),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun NotificationsScreenPreview() {
    Project_M3Theme {
        NotificationsScreen(
            notifications = listOf(
                NotificationItem("1", "Deadline today", "Develop login functionality is due today.", "Website Development · Today ›", NotificationIconType.DEADLINE, isNew = true),
                NotificationItem("2", "Munirah mentioned you", "@Heba can we review accessibility?", "Mobile App Redesign · 9:35 AM ›", NotificationIconType.MENTION, isToday = false),
            ),
        )
    }
}
