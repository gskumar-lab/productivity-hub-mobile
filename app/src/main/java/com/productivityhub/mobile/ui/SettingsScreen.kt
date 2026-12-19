package com.productivityhub.mobile.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.productivityhub.mobile.BuildConfig
import com.productivityhub.mobile.core.FeatureModule
import com.productivityhub.mobile.sync.ConflictChoice
import com.productivityhub.mobile.sync.GitSyncConfig
import com.productivityhub.mobile.update.UpdateState

@Composable
fun SettingsScreen(
    enabledModules: Set<FeatureModule>,
    quickCaptureNotifEnabled: Boolean,
    updateState: UpdateState,
    gitConfig: GitSyncConfig,
    syncStatus: String,
    isSyncing: Boolean,
    conflictPaths: List<String>,
    onToggleModule: (FeatureModule, Boolean) -> Unit,
    onToggleQuickCaptureNotif: (Boolean) -> Unit,
    onCheckForUpdates: () -> Unit,
    onDownloadAndInstallUpdate: (UpdateState.Available) -> Unit,
    onInstallReadyApk: (UpdateState.ReadyToInstall) -> Unit,
    onResetDefaults: () -> Unit,
    onSaveGitConfig: (GitSyncConfig) -> Unit,
    onSyncNow: () -> Unit,
    onResolveConflict: (ConflictChoice) -> Unit,
    modifier: Modifier = Modifier,
) {
    var remoteUrl by remember(gitConfig) { mutableStateOf(gitConfig.remoteUrl) }
    var branch by remember(gitConfig) { mutableStateOf(gitConfig.branch) }
    var username by remember(gitConfig) { mutableStateOf(gitConfig.username) }
    var token by remember(gitConfig) { mutableStateOf(gitConfig.token) }
    var intervalText by remember(gitConfig) { mutableStateOf(gitConfig.intervalMinutes.toString()) }

    if (conflictPaths.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { onResolveConflict(ConflictChoice.ABORT) },
            title = { Text("Git Sync Conflict") },
            text = {
                Text(
                    "Conflicts detected in:\n${conflictPaths.joinToString("\n")}\n\n" +
                        "Choose how to resolve:"
                )
            },
            confirmButton = {
                Button(onClick = { onResolveConflict(ConflictChoice.KEEP_LOCAL) }) {
                    Text("Keep Local")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onResolveConflict(ConflictChoice.USE_REMOTE) }) {
                        Text("Use Remote")
                    }
                    TextButton(onClick = { onResolveConflict(ConflictChoice.ABORT) }) {
                        Text("Abort")
                    }
                }
            },
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Modules", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Enable or disable parts of the app. Disabling a module hides its UI and pauses its background tasks without deleting data.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = onResetDefaults) {
                    Text("Reset")
                }
            }
        }

        items(FeatureModule.entries, key = { it.id }) { module ->
            val checked = module in enabledModules
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                    ) {
                        Text(module.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            module.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = checked,
                        onCheckedChange = { onToggleModule(module, it) },
                    )
                }
            }
        }

        item {
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            Text("Notifications", style = MaterialTheme.typography.headlineSmall)
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                    ) {
                        Text("Persistent Quick Capture", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Keep a notification with inline + Note, + Task, and next habit actions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = quickCaptureNotifEnabled,
                        onCheckedChange = onToggleQuickCaptureNotif,
                    )
                }
            }
        }

        item {
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            Text("App Updates", style = MaterialTheme.typography.headlineSmall)
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        "Installed version: v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    when (updateState) {
                        is UpdateState.Idle -> Text(
                            "Tap Check for Updates to fetch the latest GitHub release.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        is UpdateState.Checking -> {
                            Text("Checking GitHub Releases...", style = MaterialTheme.typography.bodySmall)
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                        is UpdateState.UpToDate -> Text(
                            "You are on the latest version (v${updateState.currentVersion}).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        is UpdateState.Available -> {
                            Text(
                                "Update available: v${updateState.latestVersion}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            if (updateState.releaseNotes.isNotEmpty()) {
                                Text(
                                    updateState.releaseNotes.take(240),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Button(onClick = { onDownloadAndInstallUpdate(updateState) }) {
                                Text("Download & Install v${updateState.latestVersion}")
                            }
                        }
                        is UpdateState.Downloading -> {
                            Text(
                                "Downloading v${updateState.latestVersion} (${updateState.progressPercent}%)...",
                                style = MaterialTheme.typography.bodySmall,
                            )
                            LinearProgressIndicator(
                                progress = { updateState.progressPercent / 100f },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        is UpdateState.ReadyToInstall -> {
                            Text(
                                "v${updateState.latestVersion} ready to install.",
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Button(onClick = { onInstallReadyApk(updateState) }) {
                                Text("Install Now")
                            }
                        }
                        is UpdateState.Error -> Text(
                            "Error: ${updateState.message}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    if (updateState !is UpdateState.Checking && updateState !is UpdateState.Downloading) {
                        OutlinedButton(onClick = onCheckForUpdates) {
                            Text("Check for Updates")
                        }
                    }
                }
            }
        }

        if (FeatureModule.GIT_SYNC in enabledModules) {
            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Text("Git Sync", style = MaterialTheme.typography.headlineSmall)
                Text(
                    syncStatus,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedTextField(
                            value = remoteUrl,
                            onValueChange = { remoteUrl = it },
                            label = { Text("Remote HTTPS URL") },
                            placeholder = { Text("https://github.com/user/productivity-data.git") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = branch,
                                onValueChange = { branch = it },
                                label = { Text("Branch") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = intervalText,
                                onValueChange = { intervalText = it.filter(Char::isDigit) },
                                label = { Text("Interval (min)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it },
                            label = { Text("Username") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = token,
                            onValueChange = { token = it },
                            label = { Text("Personal Access Token (PAT)") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onSaveGitConfig(
                                        GitSyncConfig(
                                            remoteUrl = remoteUrl,
                                            branch = branch.ifBlank { "main" },
                                            username = username.ifBlank { "git" },
                                            token = token,
                                            intervalMinutes = (intervalText.toLongOrNull() ?: 30L).coerceAtLeast(15L),
                                        )
                                    )
                                },
                            ) {
                                Text("Save")
                            }
                            Button(
                                enabled = !isSyncing && remoteUrl.isNotBlank(),
                                onClick = onSyncNow,
                            ) {
                                Text(if (isSyncing) "Syncing..." else "Sync Now")
                            }
                        }
                    }
                }
            }
        }
    }
}
