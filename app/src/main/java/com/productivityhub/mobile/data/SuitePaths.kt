package com.productivityhub.mobile.data

import java.io.File

/**
 * Mirrors desktop CorePaths directory layout so Git sync is 100% compatible.
 */
class SuitePaths(val suiteRoot: File) {

    val dataDir: File get() = File(suiteRoot, "data")
    val stateDir: File get() = File(suiteRoot, "state")

    val notesDir: File get() = File(dataDir, "notes")
    val quickNotesFile: File get() = File(notesDir, "quick-notes.txt")

    val routineDir: File get() = File(dataDir, "routine")
    val routineMasterFile: File get() = File(routineDir, "master.txt")
    val routineTodoFile: File get() = File(routineDir, "todo.txt")
    val routineDoneFile: File get() = File(routineDir, "done.txt")
    val routineSkipFile: File get() = File(routineDir, "skip.txt")
    val routineHistoryFile: File get() = File(routineDir, "history.log")
    val routineLastRunFile: File get() = File(routineDir, "last_run.txt")

    val todoDir: File get() = File(dataDir, "Todo")
    val todoFile: File get() = File(todoDir, "todo.txt")
    val doneFile: File get() = File(todoDir, "done.txt")
    val inboxFile: File get() = File(todoDir, "inbox.txt")
    val checklistsDir: File get() = File(todoDir, "checklists")
    val activeChecklistsDir: File get() = File(checklistsDir, "active")

    val timersDir: File get() = File(dataDir, "timers")
    val presetsFile: File get() = File(timersDir, "presets.txt")
    val timersStateFile: File get() = File(stateDir, "timers.json")

    val remindersDir: File get() = File(dataDir, "reminders")
    val remindersHistoryFile: File get() = File(remindersDir, "history.json")

    val syncLogFile: File get() = File(stateDir, "sync.log")

    fun ensureDirectories() {
        listOf(
            suiteRoot,
            dataDir,
            stateDir,
            notesDir,
            routineDir,
            todoDir,
            checklistsDir,
            activeChecklistsDir,
            timersDir,
            remindersDir,
        ).forEach { dir ->
            if (!dir.exists()) {
                dir.mkdirs()
            }
        }
    }
}
