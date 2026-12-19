package com.productivityhub.mobile.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.productivityhub.mobile.core.FeatureModule
import com.productivityhub.mobile.data.ChecklistItem
import com.productivityhub.mobile.data.NoteEntry
import com.productivityhub.mobile.data.QuickNoteEntry
import com.productivityhub.mobile.data.ReminderHistoryEntry
import com.productivityhub.mobile.data.RoutineState
import com.productivityhub.mobile.data.TimerPreset
import com.productivityhub.mobile.data.TodoItem
import com.productivityhub.mobile.reminders.ActiveReminder
import com.productivityhub.mobile.sync.ConflictChoice
import com.productivityhub.mobile.sync.GitSyncConfig
import com.productivityhub.mobile.timers.ActiveTimerState
import com.productivityhub.mobile.update.UpdateState
import java.io.File

sealed class AppDestination(val label: String, val icon: ImageVector) {
    data object Overview : AppDestination("Overview", Icons.Default.Home)
    data object Tasks : AppDestination("Tasks", Icons.Default.CheckCircle)
    data object Routine : AppDestination("Routine", Icons.Default.Repeat)
    data object Notes : AppDestination("Notes", Icons.Default.Description)
    data object Timers : AppDestination("Timers", Icons.Default.Timer)
    data object Reminders : AppDestination("Reminders", Icons.Default.Notifications)
    data object Settings : AppDestination("Settings", Icons.Default.Settings)
}

private enum class QuickCaptureKind(val label: String) {
    QUICK_NOTE("Quick Note"),
    TASK("Task"),
    REMINDER("Reminder"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppShell(
    enabledModules: Set<FeatureModule>,
    snackbarHostState: SnackbarHostState,
    quickCaptureNotifEnabled: Boolean,
    updateState: UpdateState,
    sharedText: String?,
    onConsumeSharedText: () -> Unit,
    routineState: RoutineState,
    tasks: List<TodoItem>,
    checklists: List<File>,
    quickNotes: List<QuickNoteEntry>,
    notes: List<NoteEntry>,
    activeTimer: ActiveTimerState,
    timerPresets: List<TimerPreset>,
    activeReminders: List<ActiveReminder>,
    reminderHistory: List<ReminderHistoryEntry>,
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
    onAddTask: (String) -> Unit,
    onCompleteTask: (Int) -> Unit,
    onDeleteTask: (Int) -> Unit,
    onArchiveCompleted: () -> Unit,
    loadChecklist: (File) -> List<ChecklistItem>,
    onSaveChecklist: (File, List<ChecklistItem>) -> Unit,
    onExportChecklist: (File) -> Unit,
    onAddHabit: (String) -> Unit,
    onMarkHabitDone: (String) -> Unit,
    onMarkHabitSkipped: (String) -> Unit,
    onUndoHabitDone: (String) -> Unit,
    onUndoHabitSkipped: (String) -> Unit,
    onAddQuickNote: (String) -> Unit,
    readNote: (String) -> String,
    onSaveNote: (String, String) -> Unit,
    onSearchNotes: (String) -> List<NoteEntry>,
    onStartCountdown: (String, Int) -> Unit,
    onStartPomodoro: (String) -> Unit,
    onToggleTimerPause: () -> Unit,
    onExtendTimer: (Int) -> Unit,
    onStopTimer: () -> Unit,
    onScheduleReminder: (String, String) -> Unit,
    onCancelReminder: (Int) -> Unit,
) {
    val activeDestinations = remember(enabledModules) {
        buildList {
            add(AppDestination.Overview)
            if (FeatureModule.TASKS in enabledModules) add(AppDestination.Tasks)
            if (FeatureModule.ROUTINE in enabledModules) add(AppDestination.Routine)
            if (FeatureModule.NOTES in enabledModules) add(AppDestination.Notes)
            if (FeatureModule.TIMERS in enabledModules) add(AppDestination.Timers)
            if (FeatureModule.REMINDERS in enabledModules) add(AppDestination.Reminders)
            add(AppDestination.Settings)
        }
    }

    var current by remember { mutableStateOf<AppDestination>(AppDestination.Overview) }
    var overflowExpanded by remember { mutableStateOf(false) }
    var showQuickCapture by remember { mutableStateOf(false) }
    var prefillCaptureText by remember { mutableStateOf("") }

    LaunchedEffect(sharedText) {
        if (!sharedText.isNullOrBlank()) {
            prefillCaptureText = sharedText
            showQuickCapture = true
            onConsumeSharedText()
        }
    }

    LaunchedEffect(activeDestinations) {
        if (current !in activeDestinations) {
            current = AppDestination.Overview
        }
    }

    val barDestinations = if (activeDestinations.size <= 5) {
        activeDestinations
    } else {
        activeDestinations.take(4)
    }
    val overflowDestinations = if (activeDestinations.size <= 5) {
        emptyList()
    } else {
        activeDestinations.drop(4)
    }

    val captureKinds = remember(enabledModules) {
        buildList {
            if (FeatureModule.NOTES in enabledModules) add(QuickCaptureKind.QUICK_NOTE)
            if (FeatureModule.TASKS in enabledModules) add(QuickCaptureKind.TASK)
            if (FeatureModule.REMINDERS in enabledModules) add(QuickCaptureKind.REMINDER)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(current.label) },
                actions = {
                    if (FeatureModule.GIT_SYNC in enabledModules) {
                        IconButton(enabled = !isSyncing, onClick = onSyncNow) {
                            Icon(Icons.Default.Sync, contentDescription = "Sync Now")
                        }
                    }
                    if (current != AppDestination.Settings) {
                        IconButton(onClick = { current = AppDestination.Settings }) {
                            Icon(Icons.Default.Settings, contentDescription = "Settings")
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            if (captureKinds.isNotEmpty() && current != AppDestination.Settings) {
                FloatingActionButton(onClick = { showQuickCapture = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Quick Capture")
                }
            }
        },
        bottomBar = {
            NavigationBar {
                barDestinations.forEach { dest ->
                    NavigationBarItem(
                        selected = current == dest,
                        onClick = { current = dest },
                        icon = { Icon(dest.icon, contentDescription = dest.label) },
                        label = { Text(dest.label) },
                    )
                }
                if (overflowDestinations.isNotEmpty()) {
                    NavigationBarItem(
                        selected = current in overflowDestinations,
                        onClick = { overflowExpanded = true },
                        icon = { Icon(Icons.Default.MoreHoriz, contentDescription = "More") },
                        label = { Text("More") },
                    )
                    Box {
                        DropdownMenu(
                            expanded = overflowExpanded,
                            onDismissRequest = { overflowExpanded = false },
                        ) {
                            overflowDestinations.forEach { dest ->
                                DropdownMenuItem(
                                    text = { Text(dest.label) },
                                    leadingIcon = { Icon(dest.icon, contentDescription = null) },
                                    onClick = {
                                        current = dest
                                        overflowExpanded = false
                                    },
                                )
                            }
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding)
        when (current) {
            AppDestination.Overview -> OverviewScreen(
                enabledModules = enabledModules,
                routineState = routineState,
                tasks = tasks,
                quickNotes = quickNotes,
                syncStatus = syncStatus,
                isSyncing = isSyncing,
                onSyncNow = onSyncNow,
                onNavigate = { current = it },
                modifier = contentModifier,
            )
            AppDestination.Tasks -> TasksScreen(
                tasks = tasks,
                checklists = checklists,
                loadChecklist = loadChecklist,
                onSaveChecklist = onSaveChecklist,
                onExportChecklist = onExportChecklist,
                onAddTask = onAddTask,
                onCompleteTask = onCompleteTask,
                onDeleteTask = onDeleteTask,
                onArchiveCompleted = onArchiveCompleted,
                modifier = contentModifier,
            )
            AppDestination.Routine -> RoutineScreen(
                state = routineState,
                timersEnabled = FeatureModule.TIMERS in enabledModules,
                onAddHabit = onAddHabit,
                onMarkDone = onMarkHabitDone,
                onMarkSkipped = onMarkHabitSkipped,
                onUndoDone = onUndoHabitDone,
                onUndoSkipped = onUndoHabitSkipped,
                onStartPomodoro = { task ->
                    onStartPomodoro(task)
                    current = AppDestination.Timers
                },
                modifier = contentModifier,
            )
            AppDestination.Notes -> NotesScreen(
                quickNotes = quickNotes,
                notes = notes,
                readNote = readNote,
                onAddQuickNote = onAddQuickNote,
                onSaveNote = onSaveNote,
                onSearch = onSearchNotes,
                modifier = contentModifier,
            )
            AppDestination.Settings -> SettingsScreen(
                enabledModules = enabledModules,
                quickCaptureNotifEnabled = quickCaptureNotifEnabled,
                updateState = updateState,
                gitConfig = gitConfig,
                syncStatus = syncStatus,
                isSyncing = isSyncing,
                conflictPaths = conflictPaths,
                onToggleModule = onToggleModule,
                onToggleQuickCaptureNotif = onToggleQuickCaptureNotif,
                onCheckForUpdates = onCheckForUpdates,
                onDownloadAndInstallUpdate = onDownloadAndInstallUpdate,
                onInstallReadyApk = onInstallReadyApk,
                onResetDefaults = onResetDefaults,
                onSaveGitConfig = onSaveGitConfig,
                onSyncNow = onSyncNow,
                onResolveConflict = onResolveConflict,
                modifier = contentModifier,
            )
            AppDestination.Timers -> TimersScreen(
                activeTimer = activeTimer,
                presets = timerPresets,
                onStartCountdown = onStartCountdown,
                onStartPomodoro = onStartPomodoro,
                onTogglePauseResume = onToggleTimerPause,
                onExtend = onExtendTimer,
                onStop = onStopTimer,
                modifier = contentModifier,
            )
            AppDestination.Reminders -> RemindersScreen(
                activeReminders = activeReminders,
                history = reminderHistory,
                onSchedule = onScheduleReminder,
                onCancel = onCancelReminder,
                modifier = contentModifier,
            )
        }
    }

    if (showQuickCapture && captureKinds.isNotEmpty()) {
        var selectedKind by remember(captureKinds) { mutableStateOf(captureKinds.first()) }
        var text by remember(prefillCaptureText) { mutableStateOf(prefillCaptureText) }
        var reminderTime by remember { mutableStateOf("15m") }
        ModalBottomSheet(onDismissRequest = {
            showQuickCapture = false
            prefillCaptureText = ""
        }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Quick Capture", style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    captureKinds.forEach { kind ->
                        FilterChip(
                            selected = selectedKind == kind,
                            onClick = { selectedKind = kind },
                            label = { Text(kind.label) },
                        )
                    }
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = {
                        Text(
                            when (selectedKind) {
                                QuickCaptureKind.QUICK_NOTE -> "Write a quick note..."
                                QuickCaptureKind.TASK -> "(A) Task +project @context due:YYYY-MM-DD"
                                QuickCaptureKind.REMINDER -> "Reminder message..."
                            }
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (selectedKind == QuickCaptureKind.REMINDER) {
                    OutlinedTextField(
                        value = reminderTime,
                        onValueChange = { reminderTime = it },
                        label = { Text("When (e.g. 15m, 14:30, daily 09:00)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Button(
                    enabled = text.isNotBlank() &&
                        (selectedKind != QuickCaptureKind.REMINDER || reminderTime.isNotBlank()),
                    onClick = {
                        when (selectedKind) {
                            QuickCaptureKind.QUICK_NOTE -> onAddQuickNote(text)
                            QuickCaptureKind.TASK -> onAddTask(text)
                            QuickCaptureKind.REMINDER -> onScheduleReminder(text, reminderTime)
                        }
                        text = ""
                        prefillCaptureText = ""
                        showQuickCapture = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Save ${selectedKind.label}")
                }
            }
        }
    }
}

@Composable
private fun ModulePlaceholderScreen(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = title, style = MaterialTheme.typography.headlineMedium)
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}
