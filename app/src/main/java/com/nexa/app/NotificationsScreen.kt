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
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val DarkSurface = Color(0xFF191C3B)
private val LightBodyBg = Color(0xFFF7F8FC)
private val SlateDark = Color(0xFF0F172A)
private val SlateBody = Color(0xFF334155)
private val SlateMuted = Color(0xFF64748B)
private val SoftPurpleBg = Color(0xFFF1EBFF)
private val ErrorBg = Color(0xFFFEF2F2)
private val ErrorText = Color(0xFFDC2626)

data class NotificationsUiState(
    val unreadCount: Int = 0,
    val workspaceName: String = "Product workspace",
    val todayNotifications: List<NotificationItem> = emptyList(),
    val earlierNotifications: List<NotificationItem> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val selectedTab: Int = 4
)

@Composable
fun NotificationsRoute(
    notifications: List<NotificationItem> = emptyList(),
    workspaceName: String = "Product workspace",
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onBackClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onMarkAllAsRead: () -> Unit = {},
    onNotificationClick: (NotificationItem) -> Unit = {},
    onTabSelected: (Int) -> Unit = {},
    onCreateTaskClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var currentTab by rememberSaveable { mutableIntStateOf(4) }

    val (unreadItems, readItems) = notifications.partition { it.isNew }

    val uiState = NotificationsUiState(
        unreadCount = unreadItems.size,
        workspaceName = workspaceName,
        todayNotifications = unreadItems,
        earlierNotifications = readItems,
        isLoading = isLoading,
        errorMessage = errorMessage,
        selectedTab = currentTab
    )

    NotificationsContent(
        uiState = uiState,
        onBackClick = onBackClick,
        onSettingsClick = onSettingsClick,
        onMarkAllAsReadClick = onMarkAllAsRead,
        onNotificationClick = onNotificationClick,
        onTabSelected = { tab ->
            currentTab = tab
            onTabSelected(tab)
        },
        onCreateTaskClick = onCreateTaskClick,
        modifier = modifier
    )
}

@Composable
fun NotificationsScreen(
    notifications: List<NotificationItem> = emptyList(),
    onCreateTaskClick: () -> Unit = {},
    onBackClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onMarkAllAsRead: () -> Unit = {},
    onNotificationClick: (NotificationItem) -> Unit = {},
    onTabSelected: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    NotificationsRoute(
        notifications = notifications,
        onBackClick = onBackClick,
        onSettingsClick = onSettingsClick,
        onMarkAllAsRead = onMarkAllAsRead,
        onNotificationClick = onNotificationClick,
        onTabSelected = onTabSelected,
        onCreateTaskClick = onCreateTaskClick,
        modifier = modifier
    )
}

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
            NotificationsHeader(
                unreadCount = uiState.unreadCount,
                workspaceName = uiState.workspaceName,
                onBackClick = onBackClick,
                onSettingsClick = onSettingsClick
            )

            Surface(
                color = LightBodyBg,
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
                            colors = CardDefaults.cardColors(containerColor = ErrorBg),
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
                                    tint = ErrorText,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = uiState.errorMessage,
                                    color = ErrorText,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    when {
                        uiState.isLoading -> {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp)
                            ) {
                                CircularProgressIndicator(color = PrimaryPurple)
                            }
                        }

                        uiState.todayNotifications.isEmpty() && uiState.earlierNotifications.isEmpty() -> {
                            NotificationsEmptyCard()
                        }

                        else -> {
                            if (uiState.todayNotifications.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.notifications_today),
                                        color = SlateDark,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold
                                    )

                                    if (uiState.unreadCount > 0) {
                                        TextButton(onClick = onMarkAllAsReadClick) {
                                            Text(
                                                text = stringResource(R.string.notifications_mark_all_read),
                                                color = PrimaryPurple,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                uiState.todayNotifications.forEach { item ->
                                    NotificationCard(
                                        item = item,
                                        onClick = { onNotificationClick(item) }
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                            }

                            if (uiState.earlierNotifications.isNotEmpty()) {
                                Text(
                                    text = stringResource(R.string.notifications_earlier),
                                    color = SlateDark,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                Spacer(modifier = Modifier.height(14.dp))

                                uiState.earlierNotifications.forEach { item ->
                                    NotificationCard(
                                        item = item,
                                        onClick = { onNotificationClick(item) }
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun NotificationsEmptyCard() {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(52.dp)
                    .background(SoftPurpleBg, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Outlined.NotificationsNone,
                    contentDescription = stringResource(R.string.cd_empty_notifications),
                    tint = PrimaryPurple,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.notifications_empty_title),
                color = SlateDark,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.notifications_empty_desc),
                color = SlateMuted,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun NotificationsHeader(
    unreadCount: Int,
    workspaceName: String,
    onBackClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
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
            IconButton(
                onClick = onBackClick,
                modifier = Modifier
                    .size(42.dp)
                    .background(DarkSurface, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.ChevronLeft,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }

            TextButton(onClick = onSettingsClick) {
                Text(
                    text = stringResource(R.string.notifications_settings),
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = stringResource(R.string.notifications_title),
            color = Color.White,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = stringResource(R.string.notifications_unread_summary, unreadCount, workspaceName),
            color = TextMuted,
            fontSize = 14.sp
        )

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
fun NotificationCard(
    item: NotificationItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val icon: ImageVector = when (item.iconType) {
        NotificationIconType.TASK_ASSIGNED -> Icons.Default.CheckCircleOutline
        NotificationIconType.MENTION -> Icons.Default.AlternateEmail
        NotificationIconType.DEADLINE -> Icons.Default.AccessTime
        NotificationIconType.FILE_UPDATED -> Icons.AutoMirrored.Filled.InsertDriveFile
        NotificationIconType.INVITATION -> Icons.Outlined.NotificationsNone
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
                        contentDescription = item.title,
                        tint = PrimaryPurple,
                        modifier = Modifier.size(22.dp)
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    Text(
                        text = item.title,
                        color = SlateDark,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (item.isNew) {
                    Box(
                        modifier = Modifier
                            .background(SoftPurpleBg, RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.notifications_badge_new),
                            color = PrimaryPurple,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = item.bodyText,
                color = SlateBody,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = item.metadataText,
                color = SlateMuted,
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
        NotificationsRoute()
    }
}