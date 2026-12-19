package com.productivityhub.mobile.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.productivityhub.mobile.data.RoutineState

@Composable
fun RoutineScreen(
    state: RoutineState,
    timersEnabled: Boolean,
    onAddHabit: (String) -> Unit,
    onMarkDone: (String) -> Unit,
    onMarkSkipped: (String) -> Unit,
    onUndoDone: (String) -> Unit,
    onUndoSkipped: (String) -> Unit,
    onStartPomodoro: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var newHabit by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Today (${state.date})",
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = "${state.progressPercent}% (${state.done.size}/${state.totalCount})",
                style = MaterialTheme.typography.labelLarge,
            )
        }

        LinearProgressIndicator(
            progress = { state.progressPercent / 100f },
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = newHabit,
                onValueChange = { newHabit = it },
                placeholder = { Text("New habit (e.g. Read 20m @Daily)") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            Button(
                enabled = newHabit.isNotBlank(),
                onClick = {
                    onAddHabit(newHabit)
                    newHabit = ""
                },
            ) {
                Text("Add")
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("@Daily", "@Weekday", "@Weekend").forEach { tag ->
                AssistChip(
                    onClick = {
                        if (!newHabit.contains(tag)) {
                            newHabit = (newHabit.trim() + " $tag").trim()
                        }
                    },
                    label = { Text(tag) },
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (state.todo.isNotEmpty()) {
                item {
                    Text("Remaining", style = MaterialTheme.typography.labelLarge)
                }
                items(state.todo, key = { "todo_$it" }) { task ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(task, modifier = Modifier.weight(1f))
                            Row {
                                if (timersEnabled) {
                                    IconButton(onClick = { onStartPomodoro(task) }) {
                                        Icon(Icons.Default.Timer, contentDescription = "Start Pomodoro")
                                    }
                                }
                                IconButton(onClick = { onMarkDone(task) }) {
                                    Icon(Icons.Default.Check, contentDescription = "Done")
                                }
                                IconButton(onClick = { onMarkSkipped(task) }) {
                                    Icon(Icons.Default.Close, contentDescription = "Skip")
                                }
                            }
                        }
                    }
                }
            }

            if (state.done.isNotEmpty()) {
                item {
                    Text("Completed", style = MaterialTheme.typography.labelLarge)
                }
                items(state.done, key = { "done_$it" }) { task ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                task,
                                modifier = Modifier.weight(1f),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            IconButton(onClick = { onUndoDone(task) }) {
                                Icon(Icons.Default.Undo, contentDescription = "Undo")
                            }
                        }
                    }
                }
            }

            if (state.skipped.isNotEmpty()) {
                item {
                    Text("Skipped", style = MaterialTheme.typography.labelLarge)
                }
                items(state.skipped, key = { "skip_$it" }) { task ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                task,
                                modifier = Modifier.weight(1f),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            IconButton(onClick = { onUndoSkipped(task) }) {
                                Icon(Icons.Default.Undo, contentDescription = "Undo")
                            }
                        }
                    }
                }
            }
        }
    }
}
