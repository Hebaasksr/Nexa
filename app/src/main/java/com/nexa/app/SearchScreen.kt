package com.nexa.app

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

/**
 * Task result item model for search screen.
 */
data class SearchTaskResult(
    val id: String,
    val titlePrefix: String,
    val highlightedWord: String,
    val titleSuffix: String,
    val projectAndAssignee: String,
    val statusText: String,
    val statusBgColor: Color,
    val statusTextColor: Color,
    val dueDateText: String,
    val dueDateBgColor: Color,
    val dueDateTextColor: Color,
)

/**
 * File result item model for search screen.
 */
data class SearchFileResult(
    val id: String,
    val fileName: String,
    val metadataAndMatch: String,
)

/**
 * Project result item model for search screen.
 */
data class SearchProjectResult(
    val id: String,
    val name: String,
    val meta: String,
)

/**
 * UI State for Search Screen.
 */
data class SearchUiState(
    val searchQuery: String = "",
    val selectedCategory: String = "All", // "All", "Projects", "Tasks", "Files"
    val resultsCountText: String = "",
    val tasksCount: Int = 0,
    val taskResults: List<SearchTaskResult> = emptyList(),
    val filesCount: Int = 0,
    val fileResults: List<SearchFileResult> = emptyList(),
    val projectsCount: Int = 0,
    val projectResults: List<SearchProjectResult> = emptyList(),
    val projectsEmptyText: String = "",
    val selectedTab: Int = 0
)

private fun NexaTask.toSearchResult(query: String, today: LocalDate): SearchTaskResult {
    val (prefix, match, suffix) = highlightParts(title, query)
    val (statusBg, statusFg) = when (status) {
        TaskStatus.Done -> Color(0xFFE5F9F0) to Color(0xFF00B862)
        TaskStatus.Progress -> Color(0xFFE5F7FF) to Color(0xFF0096C7)
        TaskStatus.Todo -> Color(0xFFF1F5F9) to Color(0xFF64748B)
    }
    val (dueBg, dueFg) = when {
        status == TaskStatus.Done -> Color(0xFFF1F5F9) to Color(0xFF64748B)
        due.isBefore(today) -> Color(0xFFFFE8E9) to Color(0xFF9D2616)
        due == today -> Color(0xFFFFF3E0) to Color(0xFFE65100)
        else -> Color(0xFFF1F5F9) to Color(0xFF64748B)
    }
    return SearchTaskResult(
        id = id,
        titlePrefix = prefix,
        highlightedWord = match,
        titleSuffix = suffix,
        projectAndAssignee = "$project · ${assignee.ifBlank { "Unassigned" }}",
        statusText = status.title,
        statusBgColor = statusBg,
        statusTextColor = statusFg,
        dueDateText = if (due == today) "Due today" else "Due ${due.format(shortDate)}",
        dueDateBgColor = dueBg,
        dueDateTextColor = dueFg,
    )
}

/**
 * Search screen. Searches task titles, descriptions and assignees, project names and file names.
 */
@Composable
fun SearchScreen(
    tasks: List<NexaTask>,
    projects: List<ProjectChannel>,
    files: List<ProjectFile>,
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {},
    onCancelClick: () -> Unit = {},
    onNavigateToTaskDetails: (String) -> Unit = {},
    onNavigateToProject: (String) -> Unit = {},
    onNavigateToFileDetails: (String) -> Unit = {},
    onTabSelected: (Int) -> Unit = {},
    onCreateTaskClick: () -> Unit = {}
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf("All") }
    val today = LocalDate.now()
    val query = searchQuery.trim()

    val taskHits = tasks.filter { matches(query, it.title, it.description, it.assignee, it.project, it.category) }
    val projectHits = projects.filter { matches(query, it.name, it.description, it.teamName) }
    val fileHits = files.filter { matches(query, it.name, it.project, it.addedBy) }
    val shown = when (selectedCategory) {
        "Tasks" -> taskHits.size
        "Projects" -> projectHits.size
        "Files" -> fileHits.size
        else -> taskHits.size + projectHits.size + fileHits.size
    }

    val uiState = SearchUiState(
        searchQuery = searchQuery,
        selectedCategory = selectedCategory,
        resultsCountText = if (query.isBlank()) "Type to search tasks, projects and files"
        else "$shown ${if (shown == 1) "result" else "results"} for “$query”",
        tasksCount = taskHits.size,
        taskResults = taskHits.map { it.toSearchResult(query, today) },
        filesCount = fileHits.size,
        fileResults = fileHits.map {
            SearchFileResult(
                id = it.id,
                fileName = it.name,
                metadataAndMatch = "${it.project.ifBlank { "Workspace" }} · ${formatFileSize(it.sizeBytes)} · ${it.addedOn.format(shortDate)} · ${it.addedBy}",
            )
        },
        projectsCount = projectHits.size,
        projectResults = projectHits.map {
            SearchProjectResult(it.id, it.name, "${it.teamName} · ${it.status} · ${it.progress}%")
        },
        projectsEmptyText = if (query.isBlank()) "" else "No project names match “$query”. Try another name or choose another category.",
    )

    SearchContent(
        uiState = uiState,
        onSearchQueryChange = { searchQuery = it },
        onClearQueryClick = { searchQuery = "" },
        onCategorySelected = { selectedCategory = it },
        onBackClick = onBackClick,
        onCancelClick = onCancelClick,
        onTaskClick = onNavigateToTaskDetails,
        onProjectClick = onNavigateToProject,
        onFileClick = onNavigateToFileDetails,
        onTabSelected = onTabSelected,
        onCreateTaskClick = onCreateTaskClick,
        modifier = modifier
    )
}

/**
 * Stateless Composable UI for Search Screen.
 */
@Composable
fun SearchContent(
    uiState: SearchUiState,
    onSearchQueryChange: (String) -> Unit,
    onClearQueryClick: () -> Unit,
    onCategorySelected: (String) -> Unit,
    onBackClick: () -> Unit,
    onCancelClick: () -> Unit,
    onTaskClick: (String) -> Unit,
    onProjectClick: (String) -> Unit,
    onFileClick: (String) -> Unit,
    onTabSelected: (Int) -> Unit,
    onCreateTaskClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }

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
                // Top Header Row (Back Button & Cancel)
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

                    TextButton(onClick = onCancelClick) {
                        Text(
                            text = "Cancel",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Title & Workspace Subtitle
                Text(
                    text = "Search",
                    color = Color.White,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Search across your Product workspace",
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
                    // Global Search Label
                    Text(
                        text = "Global search",
                        color = Color(0xFF1E293B),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    // Global Search Text Input Box
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchQueryChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester),
                        placeholder = { Text("Search tasks, projects or files", color = Color(0xFF8F9BB3)) },
                        trailingIcon = {
                            if (uiState.searchQuery.isNotEmpty()) {
                                IconButton(onClick = onClearQueryClick) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Clear search",
                                        tint = Color(0xFF64748B),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedBorderColor = Color(0xFFCBD5E1),
                            unfocusedBorderColor = Color(0xFFE2E8F0),
                            focusedTextColor = Color(0xFF0F172A),
                            unfocusedTextColor = Color(0xFF0F172A)
                        )
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    // Category Filter Pills Container (All / Projects / Tasks / Files)
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(24.dp),
                        shadowElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            listOf("All", "Projects", "Tasks", "Files").forEach { category ->
                                val isSelected = uiState.selectedCategory == category
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(if (isSelected) PrimaryPurple else Color.Transparent)
                                        .clickable { onCategorySelected(category) }
                                        .padding(vertical = 10.dp)
                                ) {
                                    Text(
                                        text = category,
                                        color = if (isSelected) Color.White else Color(0xFF64748B),
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Results Summary Subtitle
                    if (uiState.resultsCountText.isNotEmpty()) {
                        Text(
                            text = uiState.resultsCountText,
                            color = Color(0xFF64748B),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )

                        Spacer(modifier = Modifier.height(20.dp))
                    }

                    // Tasks Section Header & Results
                    if (uiState.searchQuery.isNotBlank() && (uiState.selectedCategory == "All" || uiState.selectedCategory == "Tasks")) {
                        Text(
                            text = "Tasks · ${uiState.tasksCount}",
                            color = Color(0xFF0F172A),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        uiState.taskResults.forEach { task ->
                            TaskResultCard(
                                task = task,
                                onClick = { onTaskClick(task.id) }
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                        }
                    }

                    // Files Section Header & Results
                    if (uiState.searchQuery.isNotBlank() && (uiState.selectedCategory == "All" || uiState.selectedCategory == "Files")) {
                        Text(
                            text = "Files · ${uiState.filesCount}",
                            color = Color(0xFF0F172A),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        uiState.fileResults.forEach { file ->
                            FileResultCard(
                                file = file,
                                onClick = { onFileClick(file.id) }
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                        }
                    }

                    // Projects Section Header & Results
                    if (uiState.searchQuery.isNotBlank() && (uiState.selectedCategory == "All" || uiState.selectedCategory == "Projects")) {
                        Text(
                            text = "Projects · ${uiState.projectsCount}",
                            color = Color(0xFF0F172A),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        if (uiState.projectResults.isEmpty()) {
                            Text(
                                text = uiState.projectsEmptyText,
                                color = Color(0xFF64748B),
                                fontSize = 14.sp,
                                lineHeight = 20.sp
                            )
                        }

                        uiState.projectResults.forEach { project ->
                            Card(
                                onClick = { onProjectClick(project.id) },
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(18.dp)) {
                                    Text(
                                        text = project.name,
                                        color = Color(0xFF0F172A),
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(text = project.meta, color = Color(0xFF64748B), fontSize = 13.sp)
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                        }

                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }
            }
        }
    }
}

/**
 * Task Search Result Card Component.
 */
@Composable
fun TaskResultCard(
    task: SearchTaskResult,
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            // Task Title with highlighted search term
            val annotatedTitle = buildAnnotatedString {
                append(task.titlePrefix)
                withStyle(style = SpanStyle(color = PrimaryPurple, fontWeight = FontWeight.Bold)) {
                    append(task.highlightedWord)
                }
                append(task.titleSuffix)
            }

            Text(
                text = annotatedTitle,
                color = Color(0xFF0F172A),
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = task.projectAndAssignee,
                color = Color(0xFF64748B),
                fontSize = 13.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Badges Row (Status Badge & Due Date Badge)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Status Badge
                Box(
                    modifier = Modifier
                        .background(task.statusBgColor, RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = task.statusText,
                        color = task.statusTextColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Due Date Badge
                Box(
                    modifier = Modifier
                        .background(task.dueDateBgColor, RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = task.dueDateText,
                        color = task.dueDateTextColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Action Link (View task details ›)
            Text(
                text = "View task details ›",
                color = PrimaryPurple,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * File Search Result Card Component.
 */
@Composable
fun FileResultCard(
    file: SearchFileResult,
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Text(
                text = file.fileName,
                color = Color(0xFF0F172A),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = file.metadataAndMatch,
                color = Color(0xFF64748B),
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun SearchScreenPreview() {
    Project_M3Theme {
        SearchScreen(tasks = demoTasks(), projects = emptyList(), files = emptyList())
    }
}
