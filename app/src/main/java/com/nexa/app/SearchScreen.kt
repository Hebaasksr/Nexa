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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DarkSurface = Color(0xFF191C3B)
private val LightBodyBg = Color(0xFFF7F8FC)
private val SlateTitle = Color(0xFF1E293B)
private val SlateDark = Color(0xFF0F172A)
private val SlateMuted = Color(0xFF64748B)
private val BorderFocused = Color(0xFFCBD5E1)
private val BorderUnfocused = Color(0xFFE2E8F0)
private val SoftPurpleBg = Color(0xFFF1EBFF)
private val ErrorBg = Color(0xFFFEF2F2)
private val ErrorText = Color(0xFFDC2626)

private val searchDueFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)

enum class SearchCategory { ALL, PROJECTS, TASKS, FILES }

data class SearchTaskResult(
    val id: String,
    val title: String,
    val projectName: String,
    val statusText: String,
    val statusBgColor: Color,
    val statusTextColor: Color,
    val dueDateText: String,
    val dueDateBgColor: Color,
    val dueDateTextColor: Color
)

data class SearchProjectResult(
    val id: String,
    val name: String,
    val teamName: String,
    val statusText: String
)

data class SearchFileResult(
    val id: String,
    val fileName: String,
    val hasDownloadLink: Boolean
)

data class SearchUiState(
    val searchQuery: String = "",
    val selectedCategory: SearchCategory = SearchCategory.ALL,
    val taskResults: List<SearchTaskResult> = emptyList(),
    val projectResults: List<SearchProjectResult> = emptyList(),
    val fileResults: List<SearchFileResult> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val selectedTab: Int = 0
) {
    val totalMatches: Int
        get() = when (selectedCategory) {
            SearchCategory.ALL -> taskResults.size + projectResults.size + fileResults.size
            SearchCategory.TASKS -> taskResults.size
            SearchCategory.PROJECTS -> projectResults.size
            SearchCategory.FILES -> fileResults.size
        }
}

private fun buildHighlightedText(
    text: String,
    query: String,
    highlightColor: Color
): AnnotatedString = buildAnnotatedString {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) {
        append(text)
        return@buildAnnotatedString
    }
    val startIndex = text.indexOf(trimmed, ignoreCase = true)
    if (startIndex < 0) {
        append(text)
    } else {
        append(text.substring(0, startIndex))
        withStyle(SpanStyle(color = highlightColor, fontWeight = FontWeight.Bold)) {
            append(text.substring(startIndex, startIndex + trimmed.length))
        }
        append(text.substring(startIndex + trimmed.length))
    }
}

@Composable
fun SearchRoute(
    tasks: List<NexaTask> = emptyList(),
    projects: List<ProjectChannel> = emptyList(),
    files: List<ProjectFile> = emptyList(),
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onCreateTaskClick: () -> Unit = {},
    onBackClick: () -> Unit = {},
    onCancelClick: () -> Unit = {},
    onNavigateToTaskDetails: (String) -> Unit = {},
    onNavigateToProject: (String) -> Unit = {},
    onNavigateToFileDetails: (String) -> Unit = {},
    onTabSelected: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategoryName by rememberSaveable { mutableStateOf(SearchCategory.ALL.name) }
    var currentTab by rememberSaveable { mutableIntStateOf(0) }

    val selectedCategory = SearchCategory.valueOf(selectedCategoryName)
    val trimmedQuery = searchQuery.trim()

    val doneLabel = stringResource(R.string.calendar_status_done)
    val openLabel = stringResource(R.string.calendar_status_open)
    val generalProjectLabel = stringResource(R.string.calendar_general_project)

    val filteredTasks = remember(tasks, trimmedQuery, doneLabel, openLabel, generalProjectLabel) {
        if (trimmedQuery.isEmpty()) {
            emptyList()
        } else {
            tasks.filter {
                it.title.contains(trimmedQuery, ignoreCase = true) ||
                        it.project.contains(trimmedQuery, ignoreCase = true)
            }.map { task ->
                val isDone = task.status == TaskStatus.Done
                SearchTaskResult(
                    id = task.id,
                    title = task.title,
                    projectName = task.project.ifBlank { generalProjectLabel },
                    statusText = if (isDone) doneLabel else openLabel,
                    statusBgColor = if (isDone) Color(0xFFE5F9F0) else Color(0xFFE5F7FF),
                    statusTextColor = if (isDone) Color(0xFF00B862) else Color(0xFF0096C7),
                    dueDateText = task.due.format(searchDueFormatter),
                    dueDateBgColor = Color(0xFFFFF3E0),
                    dueDateTextColor = Color(0xFFE65100)
                )
            }
        }
    }

    val filteredProjects = remember(projects, trimmedQuery) {
        if (trimmedQuery.isEmpty()) {
            emptyList()
        } else {
            projects.filter {
                it.name.contains(trimmedQuery, ignoreCase = true) ||
                        it.teamName.contains(trimmedQuery, ignoreCase = true)
            }.map { project ->
                SearchProjectResult(
                    id = project.id,
                    name = project.name,
                    teamName = project.teamName,
                    statusText = project.status
                )
            }
        }
    }

    val filteredFiles = remember(files, trimmedQuery) {
        if (trimmedQuery.isEmpty()) {
            emptyList()
        } else {
            files.filter {
                it.name.contains(trimmedQuery, ignoreCase = true)
            }.map { file ->
                SearchFileResult(
                    id = file.id,
                    fileName = file.name,
                    hasDownloadLink = !file.uri.isNullOrBlank()
                )
            }
        }
    }

    val uiState = SearchUiState(
        searchQuery = searchQuery,
        selectedCategory = selectedCategory,
        taskResults = filteredTasks,
        projectResults = filteredProjects,
        fileResults = filteredFiles,
        isLoading = isLoading,
        errorMessage = errorMessage,
        selectedTab = currentTab
    )

    SearchContent(
        uiState = uiState,
        onSearchQueryChange = { searchQuery = it },
        onClearQueryClick = { searchQuery = "" },
        onCategorySelected = { selectedCategoryName = it.name },
        onBackClick = onBackClick,
        onCancelClick = onCancelClick,
        onTaskClick = onNavigateToTaskDetails,
        onProjectClick = onNavigateToProject,
        onFileClick = onNavigateToFileDetails,
        onTabSelected = { tab ->
            currentTab = tab
            onTabSelected(tab)
        },
        onCreateTaskClick = onCreateTaskClick,
        modifier = modifier
    )
}

@Composable
fun SearchScreen(
    tasks: List<NexaTask> = emptyList(),
    projects: List<ProjectChannel> = emptyList(),
    files: List<ProjectFile> = emptyList(),
    onCreateTaskClick: () -> Unit = {},
    onBackClick: () -> Unit = {},
    onCancelClick: () -> Unit = {},
    onNavigateToTaskDetails: (String) -> Unit = {},
    onNavigateToProject: (String) -> Unit = {},
    onNavigateToFileDetails: (String) -> Unit = {},
    onTabSelected: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    SearchRoute(
        tasks = tasks,
        projects = projects,
        files = files,
        onCreateTaskClick = onCreateTaskClick,
        onBackClick = onBackClick,
        onCancelClick = onCancelClick,
        onNavigateToTaskDetails = onNavigateToTaskDetails,
        onNavigateToProject = onNavigateToProject,
        onNavigateToFileDetails = onNavigateToFileDetails,
        onTabSelected = onTabSelected,
        modifier = modifier
    )
}

@Composable
fun SearchContent(
    uiState: SearchUiState,
    onSearchQueryChange: (String) -> Unit,
    onClearQueryClick: () -> Unit,
    onCategorySelected: (SearchCategory) -> Unit,
    onBackClick: () -> Unit,
    onCancelClick: () -> Unit,
    onTaskClick: (String) -> Unit,
    onProjectClick: (String) -> Unit,
    onFileClick: (String) -> Unit,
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
            SearchHeader(
                onBackClick = onBackClick,
                onCancelClick = onCancelClick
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

                    Text(
                        text = stringResource(R.string.search_global_label),
                        color = SlateTitle,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.search_placeholder),
                                color = SlateMuted,
                                fontSize = 14.sp
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        trailingIcon = {
                            if (uiState.searchQuery.isNotEmpty()) {
                                IconButton(onClick = onClearQueryClick) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = stringResource(R.string.cd_clear_search),
                                        tint = SlateMuted,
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
                            focusedBorderColor = BorderFocused,
                            unfocusedBorderColor = BorderUnfocused,
                            focusedTextColor = SlateDark,
                            unfocusedTextColor = SlateDark
                        )
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    SearchCategoryTabs(
                        selectedCategory = uiState.selectedCategory,
                        onCategorySelected = onCategorySelected
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    when {
                        uiState.isLoading -> {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 40.dp)
                            ) {
                                CircularProgressIndicator(color = PrimaryPurple)
                            }
                        }

                        uiState.searchQuery.isBlank() -> {
                            SearchEmptyCard(
                                title = stringResource(R.string.search_empty_prompt_title),
                                description = stringResource(R.string.search_empty_prompt_desc)
                            )
                        }

                        uiState.totalMatches == 0 -> {
                            SearchEmptyCard(
                                title = stringResource(R.string.search_no_results_title),
                                description = stringResource(
                                    R.string.search_no_results_desc,
                                    uiState.searchQuery.trim()
                                )
                            )
                        }

                        else -> {
                            Text(
                                text = if (uiState.totalMatches == 1) {
                                    stringResource(R.string.search_results_one, uiState.searchQuery.trim())
                                } else {
                                    stringResource(
                                        R.string.search_results_many,
                                        uiState.totalMatches,
                                        uiState.searchQuery.trim()
                                    )
                                },
                                color = SlateMuted,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(20.dp))

                            if (uiState.selectedCategory == SearchCategory.ALL ||
                                uiState.selectedCategory == SearchCategory.TASKS
                            ) {
                                SectionHeading(
                                    title = stringResource(R.string.search_section_tasks, uiState.taskResults.size)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                uiState.taskResults.forEach { task ->
                                    TaskResultCard(
                                        task = task,
                                        query = uiState.searchQuery,
                                        onClick = { onTaskClick(task.id) }
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                }
                            }

                            if (uiState.selectedCategory == SearchCategory.ALL ||
                                uiState.selectedCategory == SearchCategory.FILES
                            ) {
                                SectionHeading(
                                    title = stringResource(R.string.search_section_files, uiState.fileResults.size)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                uiState.fileResults.forEach { file ->
                                    FileResultCard(
                                        file = file,
                                        query = uiState.searchQuery,
                                        onClick = { onFileClick(file.id) }
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                }
                            }

                            if (uiState.selectedCategory == SearchCategory.ALL ||
                                uiState.selectedCategory == SearchCategory.PROJECTS
                            ) {
                                SectionHeading(
                                    title = stringResource(
                                        R.string.search_section_projects,
                                        uiState.projectResults.size
                                    )
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                if (uiState.projectResults.isEmpty()) {
                                    Text(
                                        text = stringResource(
                                            R.string.search_projects_empty,
                                            uiState.searchQuery.trim()
                                        ),
                                        color = SlateMuted,
                                        fontSize = 14.sp,
                                        lineHeight = 20.sp
                                    )
                                    Spacer(modifier = Modifier.height(24.dp))
                                } else {
                                    uiState.projectResults.forEach { project ->
                                        ProjectResultCard(
                                            project = project,
                                            query = uiState.searchQuery,
                                            onClick = { onProjectClick(project.id) }
                                        )
                                        Spacer(modifier = Modifier.height(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchEmptyCard(
    title: String,
    description: String
) {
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
                    imageVector = Icons.Outlined.Search,
                    contentDescription = stringResource(R.string.cd_empty_search),
                    tint = PrimaryPurple,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                color = SlateDark,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = description,
                color = SlateMuted,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun SearchHeader(
    onBackClick: () -> Unit,
    onCancelClick: () -> Unit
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

            TextButton(onClick = onCancelClick) {
                Text(
                    text = stringResource(R.string.search_cancel),
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = stringResource(R.string.search_title),
            color = Color.White,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = stringResource(R.string.search_subtitle),
            color = TextMuted,
            fontSize = 14.sp
        )

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun SearchCategoryTabs(
    selectedCategory: SearchCategory,
    onCategorySelected: (SearchCategory) -> Unit
) {
    val categories = listOf(
        SearchCategory.ALL to stringResource(R.string.search_category_all),
        SearchCategory.PROJECTS to stringResource(R.string.search_category_projects),
        SearchCategory.TASKS to stringResource(R.string.search_category_tasks),
        SearchCategory.FILES to stringResource(R.string.search_category_files)
    )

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
            categories.forEach { (category, label) ->
                val isSelected = selectedCategory == category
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
                        text = label,
                        color = if (isSelected) Color.White else SlateMuted,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeading(title: String) {
    Text(
        text = title,
        color = SlateDark,
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold
    )
}

@Composable
fun TaskResultCard(
    task: SearchTaskResult,
    query: String,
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
                text = buildHighlightedText(task.title, query, PrimaryPurple),
                color = SlateDark,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = task.projectName,
                color = SlateMuted,
                fontSize = 13.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ResultBadge(
                    text = task.statusText,
                    bgColor = task.statusBgColor,
                    textColor = task.statusTextColor
                )
                ResultBadge(
                    text = stringResource(R.string.search_due_prefix, task.dueDateText),
                    bgColor = task.dueDateBgColor,
                    textColor = task.dueDateTextColor
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = stringResource(R.string.search_view_task_details),
                color = PrimaryPurple,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun ProjectResultCard(
    project: SearchProjectResult,
    query: String,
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
                text = buildHighlightedText(project.name, query, PrimaryPurple),
                color = SlateDark,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = project.teamName,
                color = SlateMuted,
                fontSize = 13.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            ResultBadge(
                text = project.statusText,
                bgColor = SoftPurpleBg,
                textColor = PrimaryPurple
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(R.string.search_view_project_details),
                color = PrimaryPurple,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ResultBadge(
    text: String,
    bgColor: Color,
    textColor: Color
) {
    Box(
        modifier = Modifier
            .background(bgColor, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun FileResultCard(
    file: SearchFileResult,
    query: String,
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
                text = buildHighlightedText(file.fileName, query, PrimaryPurple),
                color = SlateDark,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = stringResource(
                    if (file.hasDownloadLink) R.string.search_file_tap_open
                    else R.string.search_file_no_link
                ),
                color = SlateMuted,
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
        SearchRoute()
    }
}