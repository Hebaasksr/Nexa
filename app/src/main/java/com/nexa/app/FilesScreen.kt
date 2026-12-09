package com.nexa.app

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Files screen. Lists workspace files (or one project's files), lets the user
 * add files from the device, open them and remove them.
 */
@Composable
fun FilesScreen(
    files: List<ProjectFile>,
    onBack: () -> Unit,
    onTabSelected: (Int) -> Unit,
    onNew: () -> Unit,
    projects: List<ProjectChannel> = emptyList(),
    /** When set, only this project's files are shown and uploads go to it. */
    projectId: String = "",
    onUpload: (uri: Uri, projectId: String, onResult: (String?) -> Unit) -> Unit = { _, _, _ -> },
    onOpen: (ProjectFile) -> Unit = {},
    onDelete: (ProjectFile) -> Unit = {},
) {
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("All") }
    var newestFirst by rememberSaveable { mutableStateOf(true) }
    var pendingDelete by remember { mutableStateOf<ProjectFile?>(null) }
    var uploadTarget by rememberSaveable { mutableStateOf(projectId) }
    var choosingProject by rememberSaveable { mutableStateOf(false) }
    var uploading by remember { mutableStateOf(false) }
    var uploadMessage by remember { mutableStateOf("") }

    val projectName = projects.firstOrNull { it.id == projectId }?.name.orEmpty()
    val uploadable = projects.filter { !it.archived && it.myRole != "VIEWER" }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && uploadTarget.isNotBlank()) {
            uploading = true
            uploadMessage = ""
            onUpload(uri, uploadTarget) { error ->
                uploading = false
                uploadMessage = error ?: "File uploaded"
            }
        }
    }

    fun startUpload() {
        when {
            projectId.isNotBlank() -> {
                uploadTarget = projectId
                picker.launch(arrayOf("*/*"))
            }
            uploadable.size == 1 -> {
                uploadTarget = uploadable.first().id
                picker.launch(arrayOf("*/*"))
            }
            uploadable.isEmpty() -> uploadMessage = "Join or create a project before adding files."
            else -> choosingProject = true
        }
    }

    val scoped = if (projectId.isBlank()) files else files.filter { it.projectId == projectId }
    val groups = FileType.entries.map { type -> type to scoped.filter { it.type == type } }.filter { it.second.isNotEmpty() }
    val visible = scoped
        .filter { filter == "All" || it.type.title == filter }
        .filter { query.isBlank() || it.name.contains(query.trim(), ignoreCase = true) }
        .let { list -> if (newestFirst) list.sortedByDescending { it.addedOn } else list.sortedBy { it.name.lowercase() } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .statusBarsPadding()
            .imePadding()
    ) {
        // Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(DarkBackground)
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(42.dp)
                        .background(Color(0xFF191C3B), CircleShape),
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronLeft,
                        contentDescription = "Back",
                        tint = Color.White,
                    )
                }

                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "NEXA",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 3.sp,
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(2.dp)
                            .background(Color(0xFF00D5E8))
                    )
                }

                IconButton(
                    onClick = { startUpload() },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(42.dp)
                        .background(Color(0xFF191C3B), CircleShape),
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudUpload,
                        contentDescription = "Add a file",
                        tint = Color.White,
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = if (projectName.isBlank()) "Files" else "Project Files",
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
            )

            Text(
                text = "${projectName.ifBlank { "All projects" }} · ${scoped.size} ${if (scoped.size == 1) "file" else "files"} · " +
                    formatFileSize(scoped.sumOf { it.sizeBytes }),
                color = TextMuted,
                fontSize = 14.sp,
            )
        }

        // Main content card
        Surface(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            color = Color(0xFFF7F8FC),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search files…") },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null, tint = Muted)
                    },
                    trailingIcon = {
                        IconButton(onClick = { newestFirst = !newestFirst }) {
                            Icon(
                                Icons.AutoMirrored.Filled.Sort,
                                contentDescription = if (newestFirst) "Sort by name" else "Sort by newest",
                                tint = Purple,
                            )
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(28.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = Panel,
                        focusedContainerColor = Panel,
                    ),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    (listOf("All") + FileType.entries.map { it.title }).forEach { option ->
                        FilterChip(
                            selected = filter == option,
                            onClick = { filter = option },
                            label = { Text(option) },
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (filter == "All" && query.isBlank() && groups.isNotEmpty()) {
                        item {
                            Text("Folders", fontWeight = FontWeight.Bold)
                        }
                        items(groups, key = { "folder-" + it.first.name }) { (type, list) ->
                            FileRow(
                                badge = "📁",
                                badgeColor = Color(0xFFFFF0E6),
                                title = type.title,
                                meta = "${list.size} ${if (list.size == 1) "file" else "files"} · ${formatFileSize(list.sumOf { it.sizeBytes })}",
                                onClick = { filter = type.title },
                            )
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                if (newestFirst) "Recent files" else "Files A–Z",
                                modifier = Modifier.weight(1f),
                                fontWeight = FontWeight.Bold,
                            )
                            TextButton(onClick = { startUpload() }, enabled = !uploading) {
                                Text(if (uploading) "Uploading…" else "+ Add file", color = Purple, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (uploadMessage.isNotBlank()) {
                        item {
                            Text(
                                uploadMessage,
                                color = if (uploadMessage == "File uploaded") Aqua else MaterialTheme.colorScheme.error,
                            )
                        }
                    }

                    if (visible.isEmpty()) {
                        item {
                            Text(
                                if (scoped.isEmpty()) "No files yet. Tap “Add file” to upload one from your device."
                                else "No files match this filter.",
                                color = Muted,
                            )
                        }
                    }

                    items(visible, key = { it.id }) { file ->
                        FileRow(
                            badge = file.type.label,
                            badgeColor = Color(0xFFECE4FF),
                            title = file.name,
                            meta = "${formatFileSize(file.sizeBytes)} · ${file.addedOn.format(shortDate)} · ${file.addedBy}" +
                                if (projectName.isBlank() && file.project.isNotBlank()) " · ${file.project}" else "",
                            onClick = { onOpen(file) },
                            onDelete = { pendingDelete = file },
                        )
                    }
                }
            }
        }

        NexaBottomNavigationBar(
            selectedTab = 4,
            onTabSelected = onTabSelected,
            onCreateTaskClick = onNew,
        )
    }

    if (choosingProject) {
        AlertDialog(
            onDismissRequest = { choosingProject = false },
            title = { Text("Add the file to which project?") },
            text = {
                Column {
                    uploadable.forEach { project ->
                        TextButton(
                            onClick = {
                                choosingProject = false
                                uploadTarget = project.id
                                picker.launch(arrayOf("*/*"))
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(project.name, modifier = Modifier.fillMaxWidth()) }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { choosingProject = false }) { Text("Cancel") } },
        )
    }

    pendingDelete?.let { file ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Remove this file?") },
            text = { Text("“${file.name}” will be removed from the project for everyone. The copy on your device is not affected.") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(file)
                    pendingDelete = null
                }) { Text("Remove", color = Color(0xFFC9003D)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun FileRow(
    badge: String,
    badgeColor: Color,
    title: String,
    meta: String,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    Surface(
        onClick = onClick,
        shape = CardShape,
        color = Panel,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(color = badgeColor, shape = CircleShape) {
                Text(
                    text = badge,
                    modifier = Modifier.padding(10.dp),
                    color = Purple,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    meta,
                    color = Muted,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Remove $title", tint = Muted)
                }
            } else {
                Text("›", color = Muted, style = MaterialTheme.typography.titleLarge)
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 393, heightDp = 850)
@Composable
private fun FilesScreenPreview() {
    NexaTheme {
        FilesScreen(
            files = emptyList(),
            onBack = {},
            onTabSelected = {},
            onNew = {},
        )
    }
}
