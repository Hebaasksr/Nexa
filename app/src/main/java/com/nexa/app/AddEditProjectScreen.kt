package com.nexa.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeParseException

data class ProjectFields(
    val name: String,
    val description: String,
    val startDate: LocalDate?,
    val endDate: LocalDate?,
)

/** Reads the "Oct 01, 2026" dates shown on project cards back into dates. */
internal fun parseProjectDate(text: String): LocalDate? = try {
    if (text.isBlank()) null else LocalDate.parse(text.trim(), longDate)
} catch (e: DateTimeParseException) {
    null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditProjectScreen(
    project: ProjectChannel?,
    onSave: (ProjectFields) -> Boolean,
    onBack: () -> Unit,
    onTabSelected: (Int) -> Unit = {},
    onNew: () -> Unit = {},
) {
    val today = LocalDate.now()
    var name by rememberSaveable(project?.id) { mutableStateOf(project?.name.orEmpty()) }
    var description by rememberSaveable(project?.id) { mutableStateOf(project?.description.orEmpty()) }
    var start by rememberSaveable(project?.id) {
        mutableStateOf((project?.let { parseProjectDate(it.startDate) } ?: today).toString())
    }
    var end by rememberSaveable(project?.id) {
        mutableStateOf((project?.let { parseProjectDate(it.endDate) } ?: today.plusWeeks(6)).toString())
    }
    var submitted by rememberSaveable { mutableStateOf(false) }
    var failed by rememberSaveable { mutableStateOf(false) }
    var picking by rememberSaveable { mutableStateOf<String?>(null) } // "start" or "end"
    val editing = project != null
    val startDate = runCatching { LocalDate.parse(start) }.getOrNull()
    val endDate = runCatching { LocalDate.parse(end) }.getOrNull()
    val datesInOrder = startDate == null || endDate == null || !endDate.isBefore(startDate)

    Column(Modifier.fillMaxSize().background(Sheet)) {
        NexaHeader(
            if (editing) "Edit project" else "New project",
            if (editing) "Update project details" else "You'll be the project owner",
            onBack = onBack,
            action = { TextButton(onClick = onBack) { Text("Cancel", color = Color.White) } },
        )
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Required fields are marked with *", color = Muted, style = MaterialTheme.typography.bodySmall)
            ProjectTextField("Project name *", name, "Project name", { name = it; failed = false }, submitted && name.isBlank())
            ProjectTextField("Description", description, "Add a short project description", { description = it }, lines = 2)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DateField("Start date *", startDate, Modifier.weight(1f)) { picking = "start" }
                DateField("End date *", endDate, Modifier.weight(1f), error = !datesInOrder) { picking = "end" }
            }
            if (!datesInOrder) {
                Text("The end date must be on or after the start date.", color = MaterialTheme.colorScheme.error)
            }
            NexaCard {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (editing && project != null) {
                        Text("Join code", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                        Text(project.joinCode.ifBlank { "—" }, color = Purple, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                        Text("${project.memberCount} ${if (project.memberCount == 1) "member" else "members"} · Share the code so classmates can join.", color = Muted, style = MaterialTheme.typography.bodySmall)
                    } else {
                        Text("Team", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                        Text("After creating the project you get a join code to share, or you can invite teammates by email from the Team screen.", color = Muted, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (failed) Text("Could not save the project. The name may already be used by another of your projects.", color = MaterialTheme.colorScheme.error)
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    submitted = true
                    if (name.isNotBlank() && startDate != null && endDate != null && datesInOrder) {
                        failed = !onSave(ProjectFields(name, description, startDate, endDate))
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Purple),
                shape = RoundedCornerShape(16.dp),
            ) { Text(if (editing) "Save changes" else "Create project", fontWeight = FontWeight.Bold) }
            OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(16.dp)) {
                Text("Cancel", color = Purple, fontWeight = FontWeight.Bold)
            }
        }
    }

    picking?.let { which ->
        val initial = if (which == "start") startDate else endDate
        val selection = rememberDatePickerState(
            initialSelectedDateMillis = (initial ?: today).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { picking = null },
            confirmButton = {
                TextButton(
                    enabled = selection.selectedDateMillis != null,
                    onClick = {
                        selection.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis).atOffset(ZoneOffset.UTC).toLocalDate().toString()
                            if (which == "start") start = picked else end = picked
                        }
                        picking = null
                    },
                ) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { picking = null }) { Text("Cancel") } },
        ) {
            DatePicker(selection, showModeToggle = false)
        }
    }
}

@Composable
private fun DateField(
    label: String,
    date: LocalDate?,
    modifier: Modifier = Modifier,
    error: Boolean = false,
    onClick: () -> Unit,
) {
    Column(modifier) {
        Text(label, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelMedium)
        Spacer(Modifier.height(4.dp))
        Surface(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
            shape = CardShape,
            color = Panel,
            border = BorderStroke(1.dp, if (error) MaterialTheme.colorScheme.error else Outline),
        ) {
            Row(
                Modifier.heightIn(min = 52.dp).padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    date?.format(longDate) ?: "Select date",
                    Modifier.weight(1f),
                    color = if (date == null) Muted else Navy,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Icon(Icons.Default.CalendarToday, contentDescription = null, tint = Muted, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun ProjectTextField(
    label: String,
    value: String,
    placeholder: String,
    onChange: (String) -> Unit,
    error: Boolean = false,
    modifier: Modifier = Modifier,
    lines: Int = 1,
) {
    Column(modifier) {
        Text(label, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelMedium)
        Spacer(Modifier.height(4.dp))
        OutlinedTextField(
            value, onChange, modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(placeholder) }, minLines = lines, singleLine = lines == 1,
            isError = error, shape = CardShape,
            colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = Panel, focusedContainerColor = Panel),
        )
    }
}

@Preview(name = "New Project", showBackground = true, widthDp = 393, heightDp = 850)
@Composable
private fun NewProjectPreview() {
    NexaTheme { AddEditProjectScreen(null, { true }, {}) }
}

@Preview(name = "Edit Project", showBackground = true, widthDp = 393, heightDp = 850)
@Composable
private fun EditProjectPreview() {
    NexaTheme {
        AddEditProjectScreen(
            ProjectChannel("redesign", "Mobile App Redesign", "Redesign the mobile application.", "Aug 20, 2026", "Oct 15, 2026", joinCode = "K7Q2MX", memberCount = 5),
            { true }, {},
        )
    }
}
