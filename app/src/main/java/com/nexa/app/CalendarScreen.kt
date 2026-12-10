package com.nexa.app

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
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.YearMonth

/**
- Event item data model for Calendar events list.
 */
data class CalendarEventItem(
    val id: String,
    val title: String,
    val timeRange: String,
    val projectTitle: String,
    val projectBgColor: Color,
    val projectTextColor: Color,
    val durationText: String,
    val durationBgColor: Color,
    val durationTextColor: Color,
    val iconEmoji: String,
    val accentColor: Color,
)

/**
- Model representing a day cell in the calendar grid.
 */
data class CalendarDayModel(
    val dayNumber: Int,
    val isSelected: Boolean = false,
    val dotColor: Color? = null,
    val epochDay: Long = 0L,
    val isToday: Boolean = false,
)

/**
- UI State for Calendar Screen.
 */
data class CalendarUiState(
    val monthYearString: String = "",
    val selectedViewMode: String = "Month", // "Month", "Week", "Day"
    val selectedDateHeader: String = "",
    val eventsCountText: String = "",
    val daysGrid: List<CalendarDayModel?> = emptyList(),
    val events: List<CalendarEventItem> = emptyList(),
    val taskDueTomorrowText: String = "",
    val hasUnreadNotifications: Boolean = false,
    val selectedTab: Int = 3,
)

private fun dotColorFor(tasks: List<NexaTask>): Color? = when {
    tasks.isEmpty() -> null
    tasks.all { it.status == TaskStatus.Done } -> Color(0xFF00B862)
    tasks.any { it.priority == "High" } -> Color(0xFFFF6B6B)
    tasks.any { it.status == TaskStatus.Progress } -> Color(0xFF00E5FF)
    else -> Color(0xFF6C47FF)
}

private fun NexaTask.toCalendarEvent(): CalendarEventItem {
    val (projectBg, projectFg) = when (status) {
        TaskStatus.Done -> Color(0xFFE5F9F0) to Color(0xFF00B862)
        TaskStatus.Progress -> Color(0xFFE5F7FF) to Color(0xFF0096C7)
        TaskStatus.Todo -> Color(0xFFF1EBFF) to Color(0xFF6C47FF)
    }
    val (priorityBg, priorityFg) = when (priority) {
        "High" -> Color(0xFFFFE8E9) to Color(0xFF9D2616)
        "Low" -> Color(0xFFE4FAEF) to Color(0xFF00693F)
        "" -> Color(0xFFF1F5F9) to Color(0xFF64748B)
        else -> Color(0xFFFFEDD5) to Color(0xFF8A4000)
    }
    return CalendarEventItem(
        id = id,
        title = title,
        timeRange = "${status.title}${if (assignee.isNotBlank()) " · $assignee" else ""}",
        projectTitle = project,
        projectBgColor = projectBg,
        projectTextColor = projectFg,
        durationText = priority.ifBlank { "No priority" },
        durationBgColor = priorityBg,
        durationTextColor = priorityFg,
        iconEmoji = when (status) {
            TaskStatus.Done -> "✅"
            TaskStatus.Progress -> "⏳"
            TaskStatus.Todo -> "📝"
        },
        accentColor = projectFg,
    )
}

/**
- Calendar screen. Days with due tasks get a dot; tapping a day lists its tasks.
 */
@Composable
fun CalendarScreen(
    tasks: List<NexaTask>,
    modifier: Modifier = Modifier,
    hasUnreadNotifications: Boolean = false,
    onTaskClick: (String) -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    onReviewTasksClick: () -> Unit = {},
    onTabSelected: (Int) -> Unit = {},
    onCreateTaskClick: () -> Unit = {},
) {
    val today = LocalDate.now()
    var selectedViewMode by rememberSaveable { mutableStateOf("Month") }
    var selectedEpochDay by rememberSaveable { mutableLongStateOf(today.toEpochDay()) }
    val selected = LocalDate.ofEpochDay(selectedEpochDay)

    val tasksByDay = remember(tasks) { tasks.groupBy { it.due } }

    fun cell(date: LocalDate) = CalendarDayModel(
        dayNumber = date.dayOfMonth,
        isSelected = date == selected,
        dotColor = dotColorFor(tasksByDay[date].orEmpty()),
        epochDay = date.toEpochDay(),
        isToday = date == today,
    )

    val grid: List<CalendarDayModel?> = when (selectedViewMode) {
        "Week" -> weekOf(selected).map { cell(it) }
        "Day" -> emptyList()
        else -> monthGrid(YearMonth.from(selected)).map { date -> date?.let { cell(it) } }
    }

    val dayTasks = tasksByDay[selected].orEmpty()
    val tomorrowTasks = tasksByDay[today.plusDays(1)].orEmpty().filter { it.status != TaskStatus.Done }

    val uiState = CalendarUiState(
        monthYearString = when (selectedViewMode) {
            "Week" -> weekOf(selected).let { "${it.first().format(shortDate)} – ${it.last().format(shortDate)}, ${it.last().year}" }
            else -> selected.format(monthYear)
        },
        selectedViewMode = selectedViewMode,
        selectedDateHeader = if (selected == today) "Today, ${selected.format(taskDate)}" else selected.format(headerDate),
        eventsCountText = when (dayTasks.size) {
            0 -> "No tasks"
            1 -> "1 task"
            else -> "${dayTasks.size} tasks"
        },
        daysGrid = grid,
        events = dayTasks.map { it.toCalendarEvent() },
        taskDueTomorrowText = when (tomorrowTasks.size) {
            0 -> "No tasks due tomorrow"
            1 -> "1 task due tomorrow — ${tomorrowTasks.first().title}"
            else -> "${tomorrowTasks.size} tasks due tomorrow"
        },
        hasUnreadNotifications = hasUnreadNotifications,
    )

    CalendarContent(
        uiState = uiState,
        onViewModeSelected = { selectedViewMode = it },
        onDaySelected = { selectedEpochDay = it },
        onPrevious = {
            selectedEpochDay = when (selectedViewMode) {
                "Week" -> selected.minusWeeks(1)
                "Day" -> selected.minusDays(1)
                else -> selected.minusMonths(1)
            }.toEpochDay()
        },
        onNext = {
            selectedEpochDay = when (selectedViewMode) {
                "Week" -> selected.plusWeeks(1)
                "Day" -> selected.plusDays(1)
                else -> selected.plusMonths(1)
            }.toEpochDay()
        },
        onToday = { selectedEpochDay = today.toEpochDay() },
        onEventClick = onTaskClick,
        onNotificationsClick = onNotificationsClick,
        onBannerClick = onReviewTasksClick,
        onTabSelected = onTabSelected,
        onCreateTaskClick = onCreateTaskClick,
        modifier = modifier,
    )
}

/**
- Stateless Composable UI for Calendar Screen.
 */
@Composable
fun CalendarContent(
    uiState: CalendarUiState,
    onViewModeSelected: (String) -> Unit,
    onDaySelected: (Long) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit,
    onEventClick: (String) -> Unit,
    onNotificationsClick: () -> Unit,
    onBannerClick: () -> Unit,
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
                // Top Header Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Actual Image Logo from res/drawable
                    Image(
                        painter = painterResource(id = R.drawable.nexa_logo),
                        contentDescription = "NEXA Logo",
                        modifier = Modifier.height(42.dp) // عدلي الارتفاع حسب الحجم المطلوب
                    )

                    // Notification Bell Button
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
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Title & Month Navigation Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Calendar",
                            color = Color.White,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = uiState.monthYearString,
                            color = TextMuted,
                            fontSize = 14.sp
                        )
                    }

                    // Month Navigation Arrows (< >)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = onToday) {
                            Text(text = "Today", color = AccentCyan, fontWeight = FontWeight.Bold)
                        }

                        IconButton(
                            onClick = onPrevious,
                            modifier = Modifier
                                .size(36.dp)
                                .background(Color(0xFF191C3B), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ChevronLeft,
                                contentDescription = "Previous",
                                tint = Color.LightGray,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        IconButton(
                            onClick = onNext,
                            modifier = Modifier
                                .size(36.dp)
                                .background(Color(0xFF191C3B), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "Next",
                                tint = Color.LightGray,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Segmented View Selector Pills (Month / Week / Day)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ViewModePill(
                        label = "Month",
                        isSelected = uiState.selectedViewMode == "Month",
                        onClick = { onViewModeSelected("Month") }
                    )
                    ViewModePill(
                        label = "Week",
                        isSelected = uiState.selectedViewMode == "Week",
                        onClick = { onViewModeSelected("Week") }
                    )
                    ViewModePill(
                        label = "Day",
                        isSelected = uiState.selectedViewMode == "Day",
                        onClick = { onViewModeSelected("Day") }
                    )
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
                    // Days of Week Header (hidden in Day view)
                    val daysOfWeek = listOf("SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT")
                    if (uiState.daysGrid.isNotEmpty()) Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        daysOfWeek.forEach { dayName ->
                            Text(
                                text = dayName,
                                color = Color(0xFF64748B),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Calendar Days Grid (5 rows x 7 columns)
                    val daysGrid = uiState.daysGrid
                    val rowsCount = (daysGrid.size + 6) / 7

                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        for (rowIndex in 0 until rowsCount) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceAround
                            ) {
                                for (colIndex in 0 until 7) {
                                    val index = rowIndex * 7 + colIndex
                                    val dayModel = daysGrid.getOrNull(index)

                                    Box(
                                        modifier = Modifier.weight(1f),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (dayModel != null) {
                                            CalendarDayCell(
                                                dayModel = dayModel,
                                                onDayClick = { onDaySelected(dayModel.epochDay) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (uiState.daysGrid.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(20.dp))
                        HorizontalDivider(color = Color(0xFFE2E8F0))
                        Spacer(modifier = Modifier.height(20.dp))
                    }

                    // Events Header for Selected Date
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = uiState.selectedDateHeader,
                            color = Color(0xFF0F172A),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = uiState.eventsCountText,
                            color = PrimaryPurple,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Events Cards List
                    if (uiState.events.isEmpty()) {
                        Text(
                            text = "No tasks are due on this day.",
                            color = Color(0xFF64748B),
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                    }
                    uiState.events.forEach { event ->
                        EventCard(
                            event = event,
                            onClick = { onEventClick(event.id) }
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Task Due Tomorrow Alert Banner
                    Card(
                        onClick = onBannerClick,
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
                                    text = uiState.taskDueTomorrowText,
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "Review Task",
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
- View Selector Segmented Pill (Month / Week / Day).
 */
@Composable
fun ViewModePill(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (isSelected) PrimaryPurple else Color(0xFF191C3B))
            .clickable { onClick() }
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            color = if (isSelected) Color.White else Color(0xFFA8B1D0),
            fontSize = 13.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

/**
- Calendar Day Grid Cell Component.
 */
@Composable
fun CalendarDayCell(
    dayModel: CalendarDayModel,
    onDayClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onDayClick() }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(38.dp)
                .background(
                    color = if (dayModel.isSelected) PrimaryPurple else Color.Transparent,
                    shape = CircleShape
                )
                .border(
                    width = if (dayModel.isToday && !dayModel.isSelected) 1.5.dp else 0.dp,
                    color = if (dayModel.isToday && !dayModel.isSelected) PrimaryPurple else Color.Transparent,
                    shape = CircleShape
                )
        ) {
            Text(
                text = dayModel.dayNumber.toString(),
                color = if (dayModel.isSelected) Color.White else Color(0xFF1E293B),
                fontSize = 15.sp,
                fontWeight = if (dayModel.isSelected) FontWeight.Bold else FontWeight.Medium
            )
        }

        // Dot Indicator under day number
        if (dayModel.dotColor != null) {
            Spacer(modifier = Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .background(dayModel.dotColor, CircleShape)
            )
        } else {
            Spacer(modifier = Modifier.height(7.dp))
        }
    }
}

/**
- Event Card Component for selected date events.
 */
@Composable
fun EventCard(
    event: CalendarEventItem,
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
            // Left Accent Stripe Line
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(90.dp)
                    .background(event.accentColor)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    // Event Emoji Icon Badge
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .background(event.projectBgColor, RoundedCornerShape(14.dp))
                    ) {
                        Text(
                            text = event.iconEmoji,
                            fontSize = 20.sp
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = event.title,
                            color = Color(0xFF0F172A),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = event.timeRange,
                            color = Color(0xFF64748B),
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        // Project Tag Badge
                        Box(
                            modifier = Modifier
                                .background(event.projectBgColor, RoundedCornerShape(10.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(event.projectTextColor, CircleShape)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = event.projectTitle,
                                    color = event.projectTextColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Duration Badge (30 min / 60 min)
                Box(
                    modifier = Modifier
                        .background(event.durationBgColor, RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = event.durationText,
                        color = event.durationTextColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun CalendarScreenPreview() {
    Project_M3Theme {
        CalendarScreen(tasks = demoTasks())
    }
}