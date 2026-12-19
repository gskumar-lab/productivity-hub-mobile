package com.productivityhub.mobile.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.productivityhub.mobile.data.NoteEntry
import com.productivityhub.mobile.data.QuickNoteEntry

private enum class NotesTab(val label: String) {
    QUICK("Quick Notes"),
    MARKDOWN("Markdown Vault"),
}

@Composable
fun NotesScreen(
    quickNotes: List<QuickNoteEntry>,
    notes: List<NoteEntry>,
    readNote: (String) -> String,
    onAddQuickNote: (String) -> Unit,
    onSaveNote: (String, String) -> Unit,
    onSearch: (String) -> List<NoteEntry>,
    modifier: Modifier = Modifier,
) {
    var tab by remember { mutableStateOf(NotesTab.QUICK) }
    var quickInput by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var openNotePath by remember { mutableStateOf<String?>(null) }
    var editingContent by remember { mutableStateOf("") }
    var isEditing by remember { mutableStateOf(false) }
    var newNoteName by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (openNotePath != null) {
            val relPath = openNotePath!!
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = {
                    openNotePath = null
                    isEditing = false
                }) {
                    Text("← Back")
                }
                Text(relPath, style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { isEditing = !isEditing }) {
                        Text(if (isEditing) "Preview" else "Edit")
                    }
                    if (isEditing) {
                        Button(onClick = {
                            onSaveNote(relPath, editingContent)
                            isEditing = false
                        }) {
                            Text("Save")
                        }
                    }
                }
            }

            if (isEditing) {
                OutlinedTextField(
                    value = editingContent,
                    onValueChange = { editingContent = it },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    item {
                        Text(
                            text = editingContent.ifBlank { "(Empty note)" },
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
            return@Column
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NotesTab.entries.forEach { t ->
                FilterChip(
                    selected = tab == t,
                    onClick = { tab = t },
                    label = { Text(t.label) },
                )
            }
        }

        if (tab == NotesTab.QUICK) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = quickInput,
                    onValueChange = { quickInput = it },
                    placeholder = { Text("Capture a quick note...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    enabled = quickInput.isNotBlank(),
                    onClick = {
                        onAddQuickNote(quickInput)
                        quickInput = ""
                    },
                ) {
                    Text("Save")
                }
            }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(quickNotes, key = { it.raw }) { item ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            if (item.timestamp.isNotEmpty()) {
                                Text(
                                    text = item.timestamp,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(text = item.text, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        } else {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search notes or #tags...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = newNoteName,
                    onValueChange = { newNoteName = it },
                    placeholder = { Text("New note (e.g. ideas.md)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    enabled = newNoteName.isNotBlank(),
                    onClick = {
                        val rel = if (newNoteName.trim().endsWith(".md")) {
                            newNoteName.trim()
                        } else {
                            "${newNoteName.trim()}.md"
                        }
                        onSaveNote(rel, "# ${rel.removeSuffix(".md")}\n\n")
                        newNoteName = ""
                        openNotePath = rel
                        editingContent = readNote(rel)
                        isEditing = true
                    },
                ) {
                    Text("New")
                }
            }

            val visibleNotes = remember(notes, searchQuery) {
                if (searchQuery.isBlank()) notes else onSearch(searchQuery)
            }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(visibleNotes, key = { it.relPath }) { note ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                openNotePath = note.relPath
                                editingContent = readNote(note.relPath)
                                isEditing = false
                            },
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(note.relPath, style = MaterialTheme.typography.titleSmall)
                            if (note.tags.isNotEmpty()) {
                                Text(
                                    text = note.tags.joinToString(" ") { "#$it" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
