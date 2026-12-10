package com.nexa.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

private enum class ProfileDialog { None, Name, Password, Delete }

/**
 * Profile & Settings. Name and password changes go to Firebase Authentication;
 * notification preferences are stored on the device.
 */
@Composable
fun ProfileSettingsScreen(
    onBack: () -> Unit,
    onResetPassword: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit,
    user: UserAccount = UserAccount("Heba Askar", "heba@nexaapp.io", "Product Designer"),
    preferences: UserPreferences = UserPreferences(),
    projectCount: Int = 0,
    onPreferencesChange: (UserPreferences) -> Unit = {},
    onUpdateName: (String) -> Unit = {},
    onChangePassword: (current: String, new: String, onResult: (String?) -> Unit) -> Unit = { _, _, _ -> },
    onConfirmDelete: (password: String, onResult: (String?) -> Unit) -> Unit = { _, _ -> },
    onOpenTeam: () -> Unit = {},
    onLoadSamples: (() -> Unit)? = null,
) {
    var dialog by rememberSaveable { mutableStateOf(ProfileDialog.None) }

    Column(Modifier.fillMaxSize().background(Sheet)) {
        NexaHeader("Profile & Settings", "Personal preferences for your workspace", onBack)
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            NexaCard {
                Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Avatar(initialsFor(user.name), Color(0xFFECE4FF))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(user.name, fontWeight = FontWeight.Bold)
                        Text(user.email, color = Muted, style = MaterialTheme.typography.bodySmall)
                        Text(user.role, color = Aqua, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            Text("ACCOUNT & SECURITY", color = Muted, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            NexaCard {
                Column(Modifier.padding(vertical = 4.dp)) {
                    SettingsItem(Icons.Default.Person, "Personal information", "Change your display name") { dialog = ProfileDialog.Name }
                    SettingsItem(Icons.Default.Security, "Password & security", "Change your password") { dialog = ProfileDialog.Password }
                    SettingsItem(Icons.Default.Groups, "Workspace", "$projectCount ${if (projectCount == 1) "project" else "projects"} · Team and invitations", onOpenTeam)
                    if (onLoadSamples != null) {
                        SettingsItem(Icons.Default.CloudDownload, "Load sample projects", "Adds 3 demo projects with tasks to your account", onLoadSamples)
                    }
                }
            }
            Text("PREFERENCES", color = Muted, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            NexaCard {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Settings, null, tint = Purple)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Notifications", fontWeight = FontWeight.SemiBold)
                            Text("Choose what shows up in Notifications", color = Muted, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    PreferenceToggle("Task & deadline alerts", preferences.taskAlerts) { onPreferencesChange(preferences.copy(taskAlerts = it)) }
                    PreferenceToggle("Mentions & messages", preferences.mentions) { onPreferencesChange(preferences.copy(mentions = it)) }
                    PreferenceToggle("Email digest", preferences.emailDigest) { onPreferencesChange(preferences.copy(emailDigest = it)) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onSignOut, modifier = Modifier.weight(1f).height(48.dp)) { Text("Sign out", color = Purple) }
                OutlinedButton(
                    onClick = { dialog = ProfileDialog.Delete },
                    modifier = Modifier.weight(1f).height(48.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFBE2345)),
                ) { Text("Delete account") }
            }
            Text("NEXA · Version 1.0 · Privacy & terms", Modifier.fillMaxWidth(), color = Muted, style = MaterialTheme.typography.labelSmall)
        }
    }

    when (dialog) {
        ProfileDialog.Name -> NameDialog(user.name, onDismiss = { dialog = ProfileDialog.None }) {
            onUpdateName(it)
            dialog = ProfileDialog.None
        }
        ProfileDialog.Password -> PasswordDialog(
            onDismiss = { dialog = ProfileDialog.None },
            onForgot = {
                dialog = ProfileDialog.None
                onResetPassword()
            },
            onChangePassword = onChangePassword,
        )
        ProfileDialog.Delete -> DeleteAccountDialog(
            onDismiss = { dialog = ProfileDialog.None },
            onConfirm = { password, onResult ->
                onConfirmDelete(password) { error ->
                    onResult(error)
                    if (error == null) onDeleteAccount()
                }
            },
        )
        ProfileDialog.None -> Unit
    }
}

@Composable
private fun NameDialog(current: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Display name") },
        text = {
            OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, label = { Text("Full name") })
        },
        confirmButton = { TextButton(enabled = name.isNotBlank(), onClick = { onSave(name.trim()) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun PasswordDialog(
    onDismiss: () -> Unit,
    onForgot: () -> Unit,
    onChangePassword: (String, String, (String?) -> Unit) -> Unit,
) {
    var current by remember { mutableStateOf("") }
    var new by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Change password") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (done) {
                    Text("Your password was changed.", color = Aqua)
                } else {
                    PasswordField("Current password", current) { current = it; message = "" }
                    PasswordField("New password", new) { new = it; message = "" }
                    Text("At least 8 characters, including a number and an uppercase letter.", color = Muted, style = MaterialTheme.typography.bodySmall)
                    if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = onForgot, contentPadding = PaddingValues(0.dp)) { Text("Forgot your password?") }
                }
            }
        },
        confirmButton = {
            if (done) {
                TextButton(onClick = onDismiss) { Text("Done") }
            } else {
                TextButton(
                    enabled = !busy && current.isNotBlank() && new.isNotBlank(),
                    onClick = {
                        busy = true
                        onChangePassword(current, new) { error ->
                            busy = false
                            if (error == null) done = true else message = error
                        }
                    },
                ) { Text(if (busy) "Saving…" else "Change") }
            }
        },
        dismissButton = { if (!done) TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun DeleteAccountDialog(onDismiss: () -> Unit, onConfirm: (String, (String?) -> Unit) -> Unit) {
    var password by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Delete your account?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("This removes your NEXA account and your project memberships. It can't be undone.", color = Muted)
                PasswordField("Password", password) { password = it; message = "" }
                if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(
                enabled = !busy && password.isNotBlank(),
                onClick = {
                    busy = true
                    onConfirm(password) { error ->
                        busy = false
                        message = error.orEmpty()
                    }
                },
            ) { Text(if (busy) "Deleting…" else "Delete", color = Color(0xFFBE2345)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun PasswordField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun SettingsItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Surface(onClick = onClick, color = Color.Transparent) {
        Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = Purple)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = Muted, style = MaterialTheme.typography.bodySmall)
            }
            Icon(Icons.Default.ChevronRight, null, tint = Muted)
        }
    }
}

@Composable
private fun PreferenceToggle(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Text(if (checked) "On" else "Off", color = Muted, style = MaterialTheme.typography.labelSmall)
        Switch(checked, onChange, modifier = Modifier.padding(start = 8.dp))
    }
}

@Preview(showBackground = true, widthDp = 393, heightDp = 850)
@Composable
private fun ProfileSettingsPreview() {
    NexaTheme { ProfileSettingsScreen({}, {}, {}, {}) }
}
