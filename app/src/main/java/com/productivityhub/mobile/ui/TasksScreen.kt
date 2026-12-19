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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.productivityhub.mobile.data.ChecklistItem
import com.productivityhub.mobile.data.TodoItem
import java.io.File

private enum class TaskFilter(val label: String) {
    PENDING("Pending"),
    TODAY("Due Today"),
    OVERDUE("Overdue"),
    COMPLETED("Completed"),
    CHECKLISTS("Checklists"),
}

@Composable
fun TasksScreen(
    tasks: List<TodoItem>,
    checklists: List<File>,
    loadChecklist: (File) -> List<ChecklistItem>,
    onSaveChecklist: (File, List<ChecklistItem>) -> Unit,
    onExportChecklist: (File) -> Unit,
    onAddTask: (String) -> Unit,
    onCompleteTask: (Int) -> Unit,
    onDeleteTask: (Int) -> Unit,
    onArchiveCompleted: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var filter by remember { mutableStateOf(TaskFilter.PENDING) }
    var newTaskText by remember { mutableStateOf("") }
    var selectedChecklist by remember(checklists) { mutableStateOf(checklists.firstOrNull()) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TaskFilter.entries.forEach { f ->
                FilterChip(
                    selected = filter == f,
                    onClick = { filter = f },
                    label = { Text(f.label) },
                )
            }
        }

        if (filter != TaskFilter.CHECKLISTS) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = newTaskText,
                    onValueChange = { newTaskText = it },
                    placeholder = { Text("(A) Task +project @context due:YYYY-MM-DD") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    enabled = newTaskText.isNotBlank(),
                    onClick = {
                        onAddTask(newTaskText)
                        newTaskText = ""
                    },
                ) {
                    Text("Add")
                }
            }

            if (filter == TaskFilter.COMPLETED && tasks.any { it.done }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    OutlinedButton(onClick = onArchiveCompleted) {
                        Text("Archive Completed to done.txt")
                    }
                }
            }

            val visibleTasks = remember(tasks, filter) {
                when (filter) {
                    TaskFilter.PENDING -> tasks.filter { !it.done }
                    TaskFilter.TODAY -> tasks.filter { !it.done && it.dueToday }
                    TaskFilter.OVERDUE -> tasks.filter { !it.done && it.overdue }
                    TaskFilter.COMPLETED -> tasks.filter { it.done }
                    TaskFilter.CHECKLISTS -> emptyList()
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (visibleTasks.isEmpty()) {
                    item {
                        Text(
                            "No tasks in ${filter.label}.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    items(visibleTasks, key = { "${it.lineNumber}_${it.raw}" }) { item ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.raw,
                                        style = MaterialTheme.typography.bodyMedium,
                                        textDecoration = if (item.done) TextDecoration.LineThrough else TextDecoration.None,
                                    )
                                    val meta = buildList {
                                        if (item.priority.isNotEmpty()) add("(${item.priority})")
                                        if (item.due.isNotEmpty()) add("due:${item.due}")
                                        if (item.rec.isNotEmpty()) add("rec:${item.rec}")
                                    }.joinToString(" · ")
                                    if (meta.isNotEmpty()) {
                                        Text(
                                            text = meta,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (item.overdue) {
                                                MaterialTheme.colorScheme.error
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                        )
                                    }
                                }
                                Row {
                                    if (!item.done) {
                                        IconButton(onClick = { onCompleteTask(item.lineNumber) }) {
                                            Icon(Icons.Default.Check, contentDescription = "Complete")
                                        }
                                    }
                                    IconButton(onClick = { onDeleteTask(item.lineNumber) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Checklists view
            if (checklists.isEmpty()) {
                Text(
                    "No checklists found in data/Todo/checklists/.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    checklists.forEach { file ->
                        FilterChip(
                            selected = selectedChecklist == file,
                            onClick = { selectedChecklist = file },
                            label = { Text(file.nameWithoutExtension) },
                        )
                    }
                }

                val activeFile = selectedChecklist
                if (activeFile != null) {
                    var items by remember(activeFile) { mutableStateOf(loadChecklist(activeFile)) }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextButton(onClick = { onExportChecklist(activeFile) }) {
                            Text("Export Unchecked to Tasks")
                        }
                    }
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(items.size) { index ->
                            val item = items[index]
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = item.checked,
                                    onCheckedChange = { checked ->
                                        val updated = items.toMutableList()
                                        updated[index] = item.copy(checked = checked)
                                        items = updated
                                        onSaveChecklist(activeFile, updated)
                                    },
                                )
                                Text(
                                    text = item.text,
                                    textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
