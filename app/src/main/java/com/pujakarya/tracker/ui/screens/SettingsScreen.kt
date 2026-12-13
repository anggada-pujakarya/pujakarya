package com.pujakarya.tracker.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.pujakarya.tracker.BuildConfig
import com.pujakarya.tracker.data.User
import com.pujakarya.tracker.ui.UpdateState
import com.pujakarya.tracker.ui.components.Field
import com.pujakarya.tracker.ui.components.SectionLabel

/** Backend URL editor, also reachable from the sign-in screen before anyone is signed in. */
@Composable
fun ConnectionSection(backendUrl: String, onSave: (String) -> Unit, onReset: () -> Unit, onTest: () -> Unit) {
    var url by rememberSaveable(backendUrl) { mutableStateOf(backendUrl) }
    SectionLabel("Connection")
    Hint("The PUJAKARYA backend (Google Apps Script) URL, ending in /exec. Release builds already include it, so most people never need to change this.")
    Field("Backend URL", url, { url = it }, keyboard = KeyboardType.Uri, placeholder = "https://script.google.com/macros/s/…/exec")
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Button(onClick = { onSave(url) }, modifier = Modifier.weight(1f)) { Text("Save") }
        OutlinedButton(onClick = onTest, modifier = Modifier.weight(1f)) { Text("Test") }
    }
    if (BuildConfig.DEFAULT_BACKEND_URL.isNotBlank()) TextButton(onClick = onReset) { Text("Use the built-in URL") }
}

@Composable
fun ConnectionScreen(backendUrl: String, onBack: () -> Unit, onSave: (String) -> Unit, onReset: () -> Unit, onTest: () -> Unit) {
    FormPage("Connection", onBack) { ConnectionSection(backendUrl, onSave, onReset, onTest) }
}

@Composable
fun SettingsScreen(
    user: User,
    backendUrl: String,
    update: UpdateState,
    onBack: () -> Unit,
    onChangePassword: () -> Unit,
    onOpenTeam: () -> Unit,
    onSaveBackend: (String) -> Unit,
    onResetBackend: () -> Unit,
    onTestBackend: () -> Unit,
    onCheckUpdate: () -> Unit,
    onShowUpdate: () -> Unit,
    onSignOut: () -> Unit,
) {
    FormPage("Settings", onBack) {
        SectionLabel("Account")
        Text(user.name, style = MaterialTheme.typography.titleMedium)
        Text(
            listOf(user.employeeId, user.email, user.role).filter { it.isNotBlank() }.joinToString(" · "),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (user.quotaExempt) Hint("Super Admin: not required to submit daily ideas.")
        else Hint("Daily quota: ${user.dailyIdeaQuota} ideas. You'll get a reminder at 19:00 if you're short.")
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(onClick = onChangePassword) { Text(if (user.hasPassword) "Change password" else "Set a password") }
            if (user.isAdmin) TextButton(onClick = onOpenTeam) { Text("Team ideas") }
            TextButton(onClick = onSignOut) { Text("Sign out") }
        }

        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        SectionLabel("App updates")
        Text("Version ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyLarge)
        when (update) {
            UpdateState.Checking -> Hint("Checking GitHub for a newer version…")
            UpdateState.UpToDate -> Hint("You're on the latest version.")
            is UpdateState.Failed -> Text(update.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            is UpdateState.Available -> Hint("Version ${update.info.version} is available.")
            is UpdateState.Downloading -> Hint("Downloading ${update.info.version}… ${(update.progress * 100).toInt()}%")
            is UpdateState.Ready -> Hint("Version ${update.info.version} is downloaded and ready to install.")
            UpdateState.Idle -> {}
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(vertical = 8.dp)) {
            OutlinedButton(onClick = onCheckUpdate, enabled = update != UpdateState.Checking && update !is UpdateState.Downloading) { Text("Check for updates") }
            if (update is UpdateState.Available || update is UpdateState.Ready) Button(onClick = onShowUpdate) { Text("Update") }
        }

        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        ConnectionSection(backendUrl, onSaveBackend, onResetBackend, onTestBackend)

        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        SectionLabel("About")
        Hint("Typefaces: Fraunces (SIL Open Font License 1.1) for headings and Garuda by TLWG (GPL-2+ with font exception) for text. Source: github.com/${BuildConfig.GITHUB_REPO}")
        Spacer(Modifier.height(32.dp))
    }
}
