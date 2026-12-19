package com.productivityhub.mobile.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.productivityhub.mobile.data.ReminderHistoryEntry
import com.productivityhub.mobile.data.RemindersRepository
import com.productivityhub.mobile.reminders.ActiveReminder
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun RemindersScreen(
    activeReminders: List<ActiveReminder>,
    history: List<ReminderHistoryEntry>,
    onSchedule: (message: String, timeExpr: String) -> Unit,
    onCancel: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var message by remember { mutableStateOf("") }
    var timeExpr by remember { mutableStateOf("") }
    val fmt = remember { DateTimeFormatter.ofPattern("MMM d, HH:mm").withZone(ZoneId.systemDefault()) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("New Reminder", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        label = { Text("Message") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = timeExpr,
                            onValueChange = { timeExpr = it },
                            placeholder = { Text("15m, 14:30, daily 09:00") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        val valid = message.isNotBlank() &&
                            RemindersRepository.parseReminderTime(timeExpr) != null
                        Button(
                            enabled = valid,
                            onClick = {
                                onSchedule(message, timeExpr)
                                message = ""
                                timeExpr = ""
                            },
                        ) {
                            Text("Set")
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf("15m", "1h", "daily 09:00", "weekdays 18:00").forEach { preset ->
                            AssistChip(
                                onClick = { timeExpr = preset },
                                label = { Text(preset) },
                            )
                        }
                    }
                }
            }
        }

        item {
            Text("Active Reminders (${activeReminders.size})", style = MaterialTheme.typography.titleMedium)
        }
        if (activeReminders.isEmpty()) {
            item {
                Text(
                    "No active reminders.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(activeReminders, key = { it.id }) { item ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.message, style = MaterialTheme.typography.bodyLarge)
                            val whenText = fmt.format(Instant.ofEpochMilli(item.triggerAtMillis))
                            val sub = if (item.recurrence.isNotEmpty()) {
                                "$whenText · ${item.recurrence}"
                            } else {
                                whenText
                            }
                            Text(
                                sub,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { onCancel(item.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Cancel")
                        }
                    }
                }
            }
        }

        if (history.isNotEmpty()) {
            item {
                Text("Recent", style = MaterialTheme.typography.titleMedium)
            }
            items(history.asReversed().take(10)) { h ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(h.message, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            fmt.format(Instant.ofEpochSecond(h.firedAtEpochSeconds)),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
