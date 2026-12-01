package com.nexa.app

import android.util.Patterns
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
internal fun InviteMemberScreen(
    memberCount: Int,
    projects: List<ProjectChannel>,
    onBack: () -> Unit,
    onInvite: (String, InviteRole, String, String) -> Boolean,
) {
    var email by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var role by rememberSaveable { mutableStateOf(InviteRole.Member) }
    var projectId by rememberSaveable { mutableStateOf(projects.firstOrNull()?.id) }
    var emailError by rememberSaveable { mutableStateOf(false) }
    var inviteError by rememberSaveable { mutableStateOf(false) }
    val project = projects.firstOrNull { it.id == projectId } ?: projects.firstOrNull()

    Column(Modifier.fillMaxSize().navigationBarsPadding().imePadding()) {
        NexaHeader("Invite a member", "Product team · $memberCount current members", onBack)
        Column(
            Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Invite a collaborator by email and choose their access.", color = Muted)
            NexaCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    OutlinedTextField(
                        value = email,
                        onValueChange = {
                            email = it
                            emailError = false
                            inviteError = false
                        },
                        label = { Text("Email address *") },
                        placeholder = { Text("collaborator@example.com") },
                        shape = CardShape,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        isError = emailError,
                        supportingText = if (emailError) {
                            { Text("Enter a valid email address.") }
                        } else null,
                    )
                    InviteDropdown("Role *", role, InviteRole.entries, { it.title }) {
                        role = it
                    }
                    InviteDropdown("Project access *", project, projects, { it.name }) {
                        projectId = it.id
                        inviteError = false
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Invitation note (optional)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = CardShape,
                        maxLines = 4,
                    )
                }
            }
            NexaCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${role.title} permissions", style = MaterialTheme.typography.titleMedium)
                    Text(role.permissions, color = Muted)
                }
            }
            Surface(color = Teal.copy(alpha = 0.12f), shape = CardShape) {
                Text("Access is limited to the selected project.", Modifier.fillMaxWidth().padding(14.dp), color = Aqua)
            }
            if (project == null) Text("Create a project before inviting members.", color = Muted)
            if (inviteError) {
                Text("An invitation for this email is already pending in this project.", color = MaterialTheme.colorScheme.error)
            }
            Button(
                onClick = {
                    val address = email.trim()
                    emailError = !Patterns.EMAIL_ADDRESS.matcher(address).matches()
                    if (!emailError && project != null) {
                        if (onInvite(address, role, project.id, note.trim())) onBack() else inviteError = true
                    }
                },
                enabled = project != null,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Send invitation") }
            OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                Text("Cancel")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> InviteDropdown(
    label: String,
    selected: T?,
    options: List<T>,
    optionLabel: (T) -> String,
    onSelected: (T) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val enabled = options.isNotEmpty()
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it && enabled },
    ) {
        OutlinedTextField(
            value = selected?.let(optionLabel).orEmpty(),
            onValueChange = {},
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled),
            readOnly = true,
            shape = CardShape,
            enabled = enabled,
            singleLine = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(optionLabel(option)) },
                    onClick = {
                        onSelected(option)
                        expanded = false
                    },
                )
            }
        }
    }
}
