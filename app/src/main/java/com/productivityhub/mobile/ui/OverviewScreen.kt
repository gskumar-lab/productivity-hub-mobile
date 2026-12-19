package com.productivityhub.mobile.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.productivityhub.mobile.core.FeatureModule
import com.productivityhub.mobile.data.QuickNoteEntry
import com.productivityhub.mobile.data.RoutineState
import com.productivityhub.mobile.data.TodoItem

@Composable
fun OverviewScreen(
    enabledModules: Set<FeatureModule>,
    routineState: RoutineState,
    tasks: List<TodoItem>,
    quickNotes: List<QuickNoteEntry>,
    syncStatus: String,
    isSyncing: Boolean,
    onSyncNow: () -> Unit,
    onNavigate: (AppDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (FeatureModule.ROUTINE in enabledModules) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Today's Routine", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${routineState.done.size}/${routineState.totalCount}",
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { routineState.progressPercent / 100f },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedButton(onClick = { onNavigate(AppDestination.Routine) }) {
                            Text("Open Routine")
                        }
                    }
                }
            }
        }

        if (FeatureModule.TASKS in enabledModules) {
            item {
                val pending = tasks.filter { !it.done }
                val overdue = pending.count { it.overdue }
                val dueToday = pending.count { it.dueToday }
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("Tasks", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${pending.size} pending · $dueToday due today · $overdue overdue",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        pending.take(3).forEach { task ->
                            Text("• ${task.raw}", style = MaterialTheme.typography.bodyMedium)
                        }
                        OutlinedButton(onClick = { onNavigate(AppDestination.Tasks) }) {
                            Text("Open Tasks")
                        }
                    }
                }
            }
        }

        if (FeatureModule.NOTES in enabledModules) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("Recent Quick Notes", style = MaterialTheme.typography.titleMedium)
                        if (quickNotes.isEmpty()) {
                            Text(
                                "No quick notes yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            quickNotes.take(3).forEach { note ->
                                Text("• ${note.text}", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        OutlinedButton(onClick = { onNavigate(AppDestination.Notes) }) {
                            Text("Open Notes")
                        }
                    }
                }
            }
        }

        if (FeatureModule.GIT_SYNC in enabledModules) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Git Sync", style = MaterialTheme.typography.titleMedium)
                            Text(
                                syncStatus,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Button(enabled = !isSyncing, onClick = onSyncNow) {
                            Text(if (isSyncing) "Syncing..." else "Sync")
                        }
                    }
                }
            }
        }
    }
}
