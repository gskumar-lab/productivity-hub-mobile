package com.productivityhub.mobile

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.productivityhub.mobile.core.FeatureModule
import com.productivityhub.mobile.core.FeaturePreferences
import com.productivityhub.mobile.data.NotesRepository
import com.productivityhub.mobile.data.RemindersRepository
import com.productivityhub.mobile.data.RoutineRepository
import com.productivityhub.mobile.data.SuitePaths
import com.productivityhub.mobile.data.TasksRepository
import com.productivityhub.mobile.data.TimersRepository
import com.productivityhub.mobile.notifications.NotificationChannels
import com.productivityhub.mobile.notifications.QuickCaptureNotification
import com.productivityhub.mobile.reminders.ReminderScheduler
import com.productivityhub.mobile.sync.ConflictChoice
import com.productivityhub.mobile.sync.GitCredentialsStore
import com.productivityhub.mobile.sync.GitSyncManager
import com.productivityhub.mobile.sync.GitSyncScheduler
import com.productivityhub.mobile.sync.SyncResult
import com.productivityhub.mobile.timers.TimerForegroundService
import com.productivityhub.mobile.ui.AppShell
import com.productivityhub.mobile.ui.theme.ProductivityHubTheme
import com.productivityhub.mobile.update.AppUpdater
import com.productivityhub.mobile.update.UpdateState
import com.productivityhub.mobile.widget.ProductivityWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainActivity : ComponentActivity() {

    private var sharedTextState = mutableStateOf<String?>(null)

    private val requestNotificationsPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Best-effort; user can still use the app without notifications */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationChannels.ensureAll(applicationContext)
        requestNotificationPermissionIfNeeded()
        handleShareIntent(intent)

        setContent {
            val prefs = remember { FeaturePreferences(applicationContext) }
            val paths = remember { SuitePaths(File(applicationContext.filesDir, "suite")) }
            val tasksRepo = remember { TasksRepository(paths) }
            val routineRepo = remember { RoutineRepository(paths) }
            val notesRepo = remember { NotesRepository(paths) }
            val timersRepo = remember { TimersRepository(paths) }
            val remindersRepo = remember { RemindersRepository(paths) }
            val credsStore = remember { GitCredentialsStore(applicationContext) }
            val syncManager = remember { GitSyncManager(paths) }

            val scope = rememberCoroutineScope()
            val enabledModules by prefs.enabledModules.collectAsStateWithLifecycle(
                initialValue = FeatureModule.entries.toSet()
            )
            val activeTimer by TimerForegroundService.state.collectAsStateWithLifecycle()

            var refreshTick by remember { mutableIntStateOf(0) }
            var gitConfig by remember { mutableStateOf(credsStore.load()) }
            var syncStatus by remember {
                mutableStateOf(if (gitConfig.isConfigured) "Ready" else "Not configured")
            }
            var isSyncing by remember { mutableStateOf(false) }
            var conflictPaths by remember { mutableStateOf<List<String>>(emptyList()) }
            var quickCaptureNotifEnabled by remember {
                mutableStateOf(QuickCaptureNotification.isEnabled(applicationContext))
            }
            var updateState by remember {
                mutableStateOf<UpdateState>(UpdateState.Idle(BuildConfig.VERSION_NAME))
            }
            val snackbarHostState = remember { SnackbarHostState() }
            val sharedText by sharedTextState

            fun showToast(msg: String) {
                scope.launch { snackbarHostState.showSnackbar(msg) }
            }

            LaunchedEffect(refreshTick, enabledModules, quickCaptureNotifEnabled) {
                ProductivityWidgetProvider.refreshAll(applicationContext)
                if (quickCaptureNotifEnabled) {
                    QuickCaptureNotification.refresh(applicationContext)
                }
            }

            val routineState = remember(refreshTick) { routineRepo.loadState() }
            val tasks = remember(refreshTick) { tasksRepo.loadTasks() }
            val checklists = remember(refreshTick) { tasksRepo.listChecklists() }
            val quickNotes = remember(refreshTick) { notesRepo.loadQuickNotes() }
            val notes = remember(refreshTick) { notesRepo.listNotes() }
            val timerPresets = remember(refreshTick) { timersRepo.loadPresets() }
            val activeReminders = remember(refreshTick) { ReminderScheduler.loadActive(applicationContext) }
            val reminderHistory = remember(refreshTick) { remindersRepo.loadHistory() }

            fun triggerSync() {
                if (isSyncing || FeatureModule.GIT_SYNC !in enabledModules) return
                isSyncing = true
                syncStatus = "Syncing..."
                scope.launch {
                    val result = withContext(Dispatchers.IO) { syncManager.sync(gitConfig) }
                    isSyncing = false
                    when (result) {
                        is SyncResult.Success -> {
                            syncStatus = result.message
                            conflictPaths = emptyList()
                            refreshTick++
                        }
                        is SyncResult.Conflict -> {
                            syncStatus = "Conflict detected"
                            conflictPaths = result.paths
                        }
                        is SyncResult.Offline -> syncStatus = "Offline: ${result.message}"
                        is SyncResult.NeedsConfig -> syncStatus = "Configure Git remote in Settings"
                        is SyncResult.Error -> syncStatus = "Error: ${result.message}"
                    }
                }
            }

            ProductivityHubTheme {
                AppShell(
                    enabledModules = enabledModules,
                    snackbarHostState = snackbarHostState,
                    quickCaptureNotifEnabled = quickCaptureNotifEnabled,
                    updateState = updateState,
                    sharedText = sharedText,
                    onConsumeSharedText = { sharedTextState.value = null },
                    routineState = routineState,
                    tasks = tasks,
                    checklists = checklists,
                    quickNotes = quickNotes,
                    notes = notes,
                    activeTimer = activeTimer,
                    timerPresets = timerPresets,
                    activeReminders = activeReminders,
                    reminderHistory = reminderHistory,
                    gitConfig = gitConfig,
                    syncStatus = syncStatus,
                    isSyncing = isSyncing,
                    conflictPaths = conflictPaths,
                    onToggleModule = { module, enabled ->
                        scope.launch {
                            prefs.setEnabled(module, enabled)
                            when (module) {
                                FeatureModule.GIT_SYNC -> {
                                    if (enabled && gitConfig.isConfigured) {
                                        GitSyncScheduler.schedule(applicationContext, gitConfig.intervalMinutes)
                                    } else {
                                        GitSyncScheduler.cancel(applicationContext)
                                    }
                                }
                                FeatureModule.TIMERS -> {
                                    if (!enabled) TimerForegroundService.stopAll(applicationContext)
                                }
                                FeatureModule.REMINDERS -> {
                                    if (enabled) {
                                        ReminderScheduler.rescheduleAll(applicationContext)
                                    } else {
                                        ReminderScheduler.cancelAllAlarms(applicationContext)
                                    }
                                }
                                else -> Unit
                            }
                        }
                    },
                    onResetDefaults = {
                        scope.launch { prefs.resetDefaults() }
                    },
                    onToggleQuickCaptureNotif = { enabled ->
                        quickCaptureNotifEnabled = enabled
                        QuickCaptureNotification.setEnabled(applicationContext, enabled)
                        showToast(if (enabled) "Quick Capture notification enabled" else "Quick Capture notification hidden")
                    },
                    onCheckForUpdates = {
                        updateState = UpdateState.Checking
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                AppUpdater.checkLatestRelease(BuildConfig.VERSION_NAME)
                            }
                            updateState = result
                        }
                    },
                    onDownloadAndInstallUpdate = { available ->
                        updateState = UpdateState.Downloading(available.latestVersion, 0)
                        scope.launch {
                            val downloaded = withContext(Dispatchers.IO) {
                                runCatching {
                                    AppUpdater.downloadApk(applicationContext, available.downloadUrl) { pct ->
                                        updateState = UpdateState.Downloading(available.latestVersion, pct)
                                    }
                                }
                            }
                            downloaded.onSuccess { file ->
                                updateState = UpdateState.ReadyToInstall(available.latestVersion, file)
                                AppUpdater.launchInstaller(applicationContext, file)
                            }.onFailure { err ->
                                updateState = UpdateState.Error(err.message ?: "Download failed")
                            }
                        }
                    },
                    onInstallReadyApk = { ready ->
                        AppUpdater.launchInstaller(applicationContext, ready.apkFile)
                    },
                    onSaveGitConfig = { newConfig ->
                        credsStore.save(newConfig)
                        gitConfig = newConfig
                        syncStatus = if (newConfig.isConfigured) "Saved" else "Not configured"
                        if (FeatureModule.GIT_SYNC in enabledModules && newConfig.isConfigured) {
                            GitSyncScheduler.schedule(applicationContext, newConfig.intervalMinutes)
                        }
                    },
                    onSyncNow = { triggerSync() },
                    onResolveConflict = { choice ->
                        scope.launch {
                            isSyncing = true
                            val result = withContext(Dispatchers.IO) {
                                syncManager.resolveConflict(gitConfig, choice)
                            }
                            isSyncing = false
                            conflictPaths = emptyList()
                            syncStatus = when (result) {
                                is SyncResult.Success -> result.message
                                is SyncResult.Error -> "Error: ${result.message}"
                                else -> syncStatus
                            }
                            refreshTick++
                        }
                    },
                    onAddTask = {
                        tasksRepo.addTask(it)
                        refreshTick++
                    },
                    onCompleteTask = {
                        tasksRepo.completeTask(it)
                        refreshTick++
                    },
                    onDeleteTask = {
                        tasksRepo.deleteTask(it)
                        refreshTick++
                    },
                    onArchiveCompleted = {
                        tasksRepo.archiveCompleted()
                        refreshTick++
                    },
                    loadChecklist = { tasksRepo.loadChecklist(it) },
                    onSaveChecklist = { file, items ->
                        tasksRepo.saveChecklist(file, items)
                        refreshTick++
                    },
                    onExportChecklist = { file ->
                        tasksRepo.exportUncheckedToTasks(file)
                        refreshTick++
                    },
                    onAddHabit = {
                        routineRepo.addHabit(it)
                        refreshTick++
                    },
                    onMarkHabitDone = {
                        routineRepo.markDone(it)
                        refreshTick++
                    },
                    onMarkHabitSkipped = {
                        routineRepo.markSkipped(it)
                        refreshTick++
                    },
                    onUndoHabitDone = {
                        routineRepo.undoFromDone(it)
                        refreshTick++
                    },
                    onUndoHabitSkipped = {
                        routineRepo.undoFromSkipped(it)
                        refreshTick++
                    },
                    onAddQuickNote = {
                        notesRepo.addQuickNote(it)
                        refreshTick++
                    },
                    readNote = { notesRepo.readNote(it) },
                    onSaveNote = { rel, content ->
                        notesRepo.saveNote(rel, content)
                        refreshTick++
                    },
                    onSearchNotes = { notesRepo.searchNotes(it) },
                    onStartCountdown = { label, secs ->
                        TimerForegroundService.startCountdown(applicationContext, label, secs)
                    },
                    onStartPomodoro = { label ->
                        TimerForegroundService.startPomodoro(applicationContext, label)
                    },
                    onToggleTimerPause = { TimerForegroundService.togglePauseResume(applicationContext) },
                    onExtendTimer = { TimerForegroundService.extend(applicationContext, it) },
                    onStopTimer = { TimerForegroundService.stopAll(applicationContext) },
                    onScheduleReminder = { msg, expr ->
                        ReminderScheduler.schedule(applicationContext, msg, expr)
                        refreshTick++
                    },
                    onCancelReminder = { id ->
                        ReminderScheduler.remove(applicationContext, id)
                        refreshTick++
                    },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleShareIntent(intent)
    }

    private fun handleShareIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val text = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim()
            if (!text.isNullOrEmpty()) {
                sharedTextState.value = text
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestNotificationsPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
