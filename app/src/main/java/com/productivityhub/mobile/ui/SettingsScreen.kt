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
import com.productivityhub.mobile.core.FeatureModule
import com.productivityhub.mobile.sync.ConflictChoice
import com.productivityhub.mobile.sync.GitSyncConfig

@Composable
fun SettingsScreen(
    enabledModules: Set<FeatureModule>,
    gitConfig: GitSyncConfig,
    syncStatus: String,
    isSyncing: Boolean,
    conflictPaths: List<String>,
    onToggleModule: (FeatureModule, Boolean) -> Unit,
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
