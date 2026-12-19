package com.productivityhub.mobile.core

/**
 * User-configurable modules of Productivity Hub Mobile.
 * Overview and Settings are always available; all other modules can be
 * enabled or disabled by the user without deleting any synced data files.
 */
enum class FeatureModule(
    val id: String,
    val title: String,
    val description: String,
    val defaultEnabled: Boolean = true,
) {
    NOTES(
        id = "notes",
        title = "Notes & Quick Notes",
        description = "Markdown notes, #tags, search, and timestamped quick notes",
    ),
    ROUTINE(
        id = "routine",
        title = "Routine",
        description = "Daily habits, streaks, and 30-day completion history",
    ),
    TASKS(
        id = "tasks",
        title = "Tasks & Checklists",
        description = "todo.txt tasks, priorities, due dates, and reusable checklists",
    ),
    TIMERS(
        id = "timers",
        title = "Timers & Pomodoro",
        description = "Countdowns, presets, stopwatch, and Pomodoro focus sessions",
    ),
    REMINDERS(
        id = "reminders",
        title = "Reminders",
        description = "Scheduled and recurring alerts with Snooze and Dismiss actions",
    ),
    GIT_SYNC(
        id = "git_sync",
        title = "Git Sync",
        description = "Sync your data folder with a remote Git repository",
    ),
}
