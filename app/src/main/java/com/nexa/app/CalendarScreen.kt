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
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DarkSurface = Color(0xFF191C3B)
private val LightBodyBg = Color(0xFFF7F8FC)
private val SlateDark = Color(0xFF0F172A)
private val SlateTitle = Color(0xFF1E293B)
private val SlateMuted = Color(0xFF64748B)
private val DividerGray = Color(0xFFE2E8F0)
private val InactivePillText = Color(0xFFA8B1D0)
private val SoftPurpleBg = Color(0xFFF1EBFF)
private val ErrorBg = Color(0xFFFEF2F2)
private val ErrorText = Color(0xFFDC2626)

private val DaysOfWeekLabels = listOf("SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT")
private val monthYearFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
private val fullDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH)

enum class CalendarViewMode { MONTH, WEEK, DAY }

data class CalendarEventItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val projectTitle: String,
    val projectBgColor: Color,
    val projectTextColor: Color,
    val badgeText: String,
    val badgeBgColor: Color,
    val badgeTextColor: Color,
    val iconEmoji: String,
    val accentColor: Color
)

data class CalendarDayModel(
    val date: LocalDate,
    val dayNumber: Int,
    val isSelected: Boolean = false,
    val dotColor: Color? = null
)

data class CalendarUiState(
    val monthYearString: String = YearMonth.now().format(monthYearFormatter),
    val selectedViewMode: CalendarViewMode = CalendarViewMode.MONTH,
    val selectedDate: LocalDate = LocalDate.now(),
    val isSelectedToday: Boolean = true,
    val formattedSelectedDate: String = LocalDate.now().format(fullDateFormatter),
    val daysGrid: List<CalendarDayModel?> = emptyList(),
    val events: List<CalendarEventItem> = emptyList(),
    val dueTomorrowCount: Int = 0,
    val firstDueTomorrowTitle: String = "",
    val hasUnreadNotifications: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val selectedTab: Int = 3
)

private fun buildMonthGrid(
    yearMonth: YearMonth,
    selectedDate: LocalDate,
    tasksByDate: Map<LocalDate, List<NexaTask>>
): List<CalendarDayModel?> {
    val firstDayOfMonth = yearMonth.atDay(1)
    val leadingBlanksCount = when (firstDayOfMonth.dayOfWeek) {
        DayOfWeek.SUNDAY -> 0
        DayOfWeek.MONDAY -> 1
        DayOfWeek.TUESDAY -> 2
        DayOfWeek.WEDNESDAY -> 3
        DayOfWeek.THURSDAY -> 4
        DayOfWeek.FRIDAY -> 5
        DayOfWeek.SATURDAY -> 6
    }
    val leadingBlanks = List<CalendarDayModel?>(leadingBlanksCount) { null }
    val days = (1..yearMonth.lengthOfMonth()).map { day ->
        val date = yearMonth.atDay(day)
        val dayTasks = tasksByDate[date].orEmpty()
        val dotColor = when {
            dayTasks.isEmpty() -> null
            dayTasks.all { it.status == TaskStatus.Done } -> Color(0xFF00B862)
            date.isBefore(LocalDate.now()) -> Color(0xFFFF6B6B)
            else -> AccentCyan
        }
        CalendarDayModel(
            date = date,
            dayNumber = day,
            isSelected = date == selectedDate,
            dotColor = dotColor
        )
    }
    return leadingBlanks + days
}

private fun buildWeekGrid(
    selectedDate: LocalDate,
    tasksByDate: Map<LocalDate, List<NexaTask>>
): List<CalendarDayModel?> {
    val daysFromSunday = selectedDate.dayOfWeek.value % 7
    val startOfWeek = selectedDate.minusDays(daysFromSunday.toLong())
    return (0L..6L).map { offset ->
        val date = startOfWeek.plusDays(offset)
        val dayTasks = tasksByDate[date].orEmpty()
        val dotColor = when {
            dayTasks.isEmpty() -> null
            dayTasks.all { it.status == TaskStatus.Done } -> Color(0xFF00B862)
            else -> PrimaryPurple
        }
        CalendarDayModel(
            date = date,
            dayNumber = date.dayOfMonth,
            isSelected = date == selectedDate,
            dotColor = dotColor
        )
    }
}

private fun NexaTask.toCalendarEventItem(
    doneLabel: String,
    openLabel: String,
    generalProjectLabel: String
): CalendarEventItem {
    val isDone = status == TaskStatus.Done
    val projectLabel = project.ifBlank { generalProjectLabel }
    return CalendarEventItem(
        id = id,
        title = title,
        subtitle = due.format(fullDateFormatter),
        projectTitle = projectLabel,
        projectBgColor = if (isDone) Color(0xFFE5F9F0) else SoftPurpleBg,
        projectTextColor = if (isDone) Color(0xFF00B862) else PrimaryPurple,
        badgeText = if (isDone) doneLabel else openLabel,
        badgeBgColor = if (isDone) Color(0xFFE5F9F0) else Color(0xFFE5F7FF),
        badgeTextColor = if (isDone) Color(0xFF00B862) else Color(0xFF0096C7),
        iconEmoji = if (isDone) "✅" else "📌",
        accentColor = if (isDone) Color(0xFF00B862) else PrimaryPurple
    )
}

@Composable
fun CalendarRoute(
    tasks: List<NexaTask> = emptyList(),
    hasUnreadNotifications: Boolean = false,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onTaskClick: (String) -> Unit = {},
    onCreateTaskClick: () -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    onReviewTasksClick: () -> Unit = {},
    onTabSelected: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val today = remember { LocalDate.now() }
    var selectedViewModeName by rememberSaveable { mutableStateOf(CalendarViewMode.MONTH.name) }
    var selectedEpochDay by rememberSaveable { mutableLongStateOf(today.toEpochDay()) }
    var displayedYear by rememberSaveable { mutableIntStateOf(today.year) }
    var displayedMonth by rememberSaveable { mutableIntStateOf(today.monthValue) }
    var currentTab by rememberSaveable { mutableIntStateOf(3) }

    val selectedViewMode = CalendarViewMode.valueOf(selectedViewModeName)
    val selectedDate = LocalDate.ofEpochDay(selectedEpochDay)
    val displayedYearMonth = YearMonth.of(displayedYear, displayedMonth)

    val tasksByDate = remember(tasks) { tasks.groupBy { it.due } }

    val daysGrid = remember(displayedYearMonth, selectedDate, selectedViewMode, tasksByDate) {
        when (selectedViewMode) {
            CalendarViewMode.MONTH -> buildMonthGrid(displayedYearMonth, selectedDate, tasksByDate)
            CalendarViewMode.WEEK -> buildWeekGrid(selectedDate, tasksByDate)
            CalendarViewMode.DAY -> emptyList()
        }
    }

    val doneLabel = stringResource(R.string.calendar_status_done)
    val openLabel = stringResource(R.string.calendar_status_open)
    val generalProjectLabel = stringResource(R.string.calendar_general_project)

    val dayEvents = remember(tasksByDate, selectedDate, doneLabel, openLabel, generalProjectLabel) {
        tasksByDate[selectedDate].orEmpty().map {
            it.toCalendarEventItem(doneLabel, openLabel, generalProjectLabel)
        }
    }

    val tomorrowTasks = remember(tasks, today) {
        val tomorrow = today.plusDays(1)
        tasks.filter { it.status != TaskStatus.Done && it.due == tomorrow }
    }

    val uiState = CalendarUiState(
        monthYearString = displayedYearMonth.format(monthYearFormatter),
        selectedViewMode = selectedViewMode,
        selectedDate = selectedDate,
        isSelectedToday = selectedDate == today,
        formattedSelectedDate = selectedDate.format(fullDateFormatter),
        daysGrid = daysGrid,
        events = dayEvents,
        dueTomorrowCount = tomorrowTasks.size,
        firstDueTomorrowTitle = tomorrowTasks.firstOrNull()?.title.orEmpty(),
        hasUnreadNotifications = hasUnreadNotifications,
        isLoading = isLoading,
        errorMessage = errorMessage,
        selectedTab = currentTab
    )

    CalendarContent(
        uiState = uiState,
        onViewModeSelected = { selectedViewModeName = it.name },
        onDaySelected = { date ->
            selectedEpochDay = date.toEpochDay()
            displayedYear = date.year
            displayedMonth = date.monthValue
        },
        onPreviousMonthClick = {
            val prev = displayedYearMonth.minusMonths(1)
            displayedYear = prev.year
            displayedMonth = prev.monthValue
        },
        onNextMonthClick = {
            val next = displayedYearMonth.plusMonths(1)
            displayedYear = next.year
            displayedMonth = next.monthValue
        },
        onEventClick = onTaskClick,
        onReviewTasksClick = onReviewTasksClick,
        onNotificationsClick = onNotificationsClick,
        onTabSelected = { tab ->
            currentTab = tab
            onTabSelected(tab)
        },
        onCreateTaskClick = onCreateTaskClick,
        modifier = modifier
    )
}

@Composable
fun CalendarScreen(
    tasks: List<NexaTask> = emptyList(),
    hasUnreadNotifications: Boolean = false,
    onTaskClick: (String) -> Unit = {},
    onCreateTaskClick: () -> Unit = {},
    onNotificationsClick: () -> Unit = {},
    onReviewTasksClick: () -> Unit = {},
    onTabSelected: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    CalendarRoute(
        tasks = tasks,
        hasUnreadNotifications = hasUnreadNotifications,
        onTaskClick = onTaskClick,
        onCreateTaskClick = onCreateTaskClick,
        onNotificationsClick = onNotificationsClick,
        onReviewTasksClick = onReviewTasksClick,
        onTabSelected = onTabSelected,
        modifier = modifier
    )
}

@Composable
fun CalendarContent(
    uiState: CalendarUiState,
    onViewModeSelected: (CalendarViewMode) -> Unit,
    onDaySelected: (LocalDate) -> Unit,
    onPreviousMonthClick: () -> Unit,
    onNextMonthClick: () -> Unit,
    onEventClick: (String) -> Unit,
    onReviewTasksClick: () -> Unit,
    onNotificationsClick: () -> Unit,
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
            CalendarHeader(
                monthYearString = uiState.monthYearString,
                selectedViewMode = uiState.selectedViewMode,
                hasUnreadNotifications = uiState.hasUnreadNotifications,
                onViewModeSelected = onViewModeSelected,
                onPreviousMonthClick = onPreviousMonthClick,
                onNextMonthClick = onNextMonthClick,
                onNotificationsClick = onNotificationsClick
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

                    if (uiState.selectedViewMode != CalendarViewMode.DAY) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            DaysOfWeekLabels.forEach { dayName ->
                                Text(
                                    text = dayName,
                                    color = SlateMuted,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        val rowsCount = (uiState.daysGrid.size + 6) / 7
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            for (rowIndex in 0 until rowsCount) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceAround
                                ) {
                                    for (colIndex in 0 until 7) {
                                        val dayModel = uiState.daysGrid.getOrNull(rowIndex * 7 + colIndex)
                                        Box(
                                            modifier = Modifier.weight(1f),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (dayModel != null) {
                                                CalendarDayCell(
                                                    dayModel = dayModel,
                                                    onDayClick = { onDaySelected(dayModel.date) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))
                        HorizontalDivider(color = DividerGray)
                        Spacer(modifier = Modifier.height(20.dp))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (uiState.isSelectedToday) {
                                stringResource(R.string.calendar_today_prefix, uiState.formattedSelectedDate)
                            } else {
                                uiState.formattedSelectedDate
                            },
                            color = SlateDark,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = when (uiState.events.size) {
                                0 -> stringResource(R.string.calendar_events_none)
                                1 -> stringResource(R.string.calendar_events_one)
                                else -> stringResource(R.string.calendar_events_many, uiState.events.size)
                            },
                            color = PrimaryPurple,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    when {
                        uiState.isLoading -> {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp)
                            ) {
                                CircularProgressIndicator(color = PrimaryPurple)
                            }
                        }

                        uiState.events.isEmpty() -> {
                            CalendarEmptyCard()
                            Spacer(modifier = Modifier.height(14.dp))
                        }

                        else -> {
                            uiState.events.forEach { event ->
                                EventCard(
                                    event = event,
                                    onClick = { onEventClick(event.id) }
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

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
                                Text(text = "⚡", fontSize = 16.sp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = when (uiState.dueTomorrowCount) {
                                        0 -> stringResource(R.string.calendar_due_tomorrow_none)
                                        1 -> stringResource(
                                            R.string.calendar_due_tomorrow_one,
                                            uiState.firstDueTomorrowTitle
                                        )
                                        else -> stringResource(
                                            R.string.calendar_due_tomorrow_many,
                                            uiState.dueTomorrowCount
                                        )
                                    },
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = stringResource(R.string.cd_review_tasks),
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

@Composable
private fun CalendarEmptyCard() {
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
                .padding(horizontal = 24.dp, vertical = 28.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .background(SoftPurpleBg, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Outlined.CalendarToday,
                    contentDescription = stringResource(R.string.cd_empty_calendar),
                    tint = PrimaryPurple,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.calendar_empty_title),
                color = SlateDark,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.calendar_empty_desc),
                color = SlateMuted,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun CalendarHeader(
    monthYearString: String,
    selectedViewMode: CalendarViewMode,
    hasUnreadNotifications: Boolean,
    onViewModeSelected: (CalendarViewMode) -> Unit,
    onPreviousMonthClick: () -> Unit,
    onNextMonthClick: () -> Unit,
    onNotificationsClick: () -> Unit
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
            Image(
                painter = painterResource(id = R.drawable.nexa_logo),
                contentDescription = stringResource(R.string.cd_nexa_logo),
                modifier = Modifier.height(42.dp)
            )

            Box {
                IconButton(
                    onClick = onNotificationsClick,
                    modifier = Modifier
                        .size(42.dp)
                        .background(DarkSurface, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = stringResource(R.string.cd_notifications),
                        tint = Color(0xFFFFD54F),
                        modifier = Modifier.size(20.dp)
                    )
                }
                if (hasUnreadNotifications) {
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

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = stringResource(R.string.calendar_title),
                    color = Color.White,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = monthYearString,
                    color = TextMuted,
                    fontSize = 14.sp
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = onPreviousMonthClick,
                    modifier = Modifier
                        .size(36.dp)
                        .background(DarkSurface, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronLeft,
                        contentDescription = stringResource(R.string.cd_previous_month),
                        tint = Color.LightGray,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = onNextMonthClick,
                    modifier = Modifier
                        .size(36.dp)
                        .background(DarkSurface, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = stringResource(R.string.cd_next_month),
                        tint = Color.LightGray,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ViewModePill(
                label = stringResource(R.string.calendar_mode_month),
                isSelected = selectedViewMode == CalendarViewMode.MONTH,
                onClick = { onViewModeSelected(CalendarViewMode.MONTH) }
            )
            ViewModePill(
                label = stringResource(R.string.calendar_mode_week),
                isSelected = selectedViewMode == CalendarViewMode.WEEK,
                onClick = { onViewModeSelected(CalendarViewMode.WEEK) }
            )
            ViewModePill(
                label = stringResource(R.string.calendar_mode_day),
                isSelected = selectedViewMode == CalendarViewMode.DAY,
                onClick = { onViewModeSelected(CalendarViewMode.DAY) }
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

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
            .background(if (isSelected) PrimaryPurple else DarkSurface)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            color = if (isSelected) Color.White else InactivePillText,
            fontSize = 13.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
fun CalendarDayCell(
    dayModel: CalendarDayModel,
    onDayClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onDayClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(38.dp)
                .background(
                    color = if (dayModel.isSelected) PrimaryPurple else Color.Transparent,
                    shape = CircleShape
                )
        ) {
            Text(
                text = dayModel.dayNumber.toString(),
                color = if (dayModel.isSelected) Color.White else SlateTitle,
                fontSize = 15.sp,
                fontWeight = if (dayModel.isSelected) FontWeight.Bold else FontWeight.Medium
            )
        }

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
        Row(modifier = Modifier.fillMaxWidth()) {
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
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .background(event.projectBgColor, RoundedCornerShape(14.dp))
                    ) {
                        Text(text = event.iconEmoji, fontSize = 20.sp)
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = event.title,
                            color = SlateDark,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = event.subtitle,
                            color = SlateMuted,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))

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

                Box(
                    modifier = Modifier
                        .background(event.badgeBgColor, RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = event.badgeText,
                        color = event.badgeTextColor,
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
        CalendarRoute()
    }
}