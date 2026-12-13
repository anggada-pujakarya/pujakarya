package com.pujakarya.tracker.ui.screens

import com.pujakarya.tracker.ui.t
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pujakarya.tracker.ui.UpdateState
import com.pujakarya.tracker.update.ReleaseInfo
import java.io.File

@Composable
fun UpdateDialog(
    state: UpdateState,
    currentVersion: String,
    onDownload: (ReleaseInfo) -> Unit,
    onInstall: (File) -> Unit,
    onSkip: (ReleaseInfo) -> Unit,
    onDismiss: () -> Unit,
) {
    val info = when (state) {
        is UpdateState.Available -> state.info
        is UpdateState.Downloading -> state.info
        is UpdateState.Ready -> state.info
        else -> return
    }
    AlertDialog(
        onDismissRequest = { if (state !is UpdateState.Downloading) onDismiss() },
        title = { Text(t("Version {0} is here", info.version), style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column {
                Text(t("You have {0}.", currentVersion), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (info.notes.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Column(Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState())) {
                        Text(info.notes.trim(), style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (state is UpdateState.Downloading) {
                    Spacer(Modifier.height(14.dp))
                    LinearProgressIndicator(progress = { state.progress }, modifier = Modifier.fillMaxWidth())
                    Text(t("Downloading… {0}%", (state.progress * 100).toInt()), style = MaterialTheme.typography.labelSmall)
                }
                if (state is UpdateState.Ready) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "If Android asks, allow PUJAKARYA to install apps, then tap Install again.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            when (state) {
                is UpdateState.Available -> Button(onClick = { onDownload(info) }) { Text(t("Download")) }
                is UpdateState.Ready -> Button(onClick = { onInstall(state.file) }) { Text(t("Install")) }
                else -> {}
            }
        },
        dismissButton = {
            if (state is UpdateState.Available) {
                TextButton(onClick = { onSkip(info) }) { Text(t("Skip this version")) }
            } else if (state is UpdateState.Ready) {
                TextButton(onClick = onDismiss) { Text(t("Later")) }
            }
        },
    )
}
