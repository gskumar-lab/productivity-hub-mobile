# Productivity Hub Mobile — Shared Data Specification

This document defines the file layout shared between **Productivity Hub (Linux Desktop)** and **Productivity Hub Mobile (Android)** so both apps can sync seamlessly over the same Git repository.

## 1. Directory Contract

Inside the synced suite root (`~/.productivity-suite` on desktop, `context.filesDir/suite` on Android):

| Path | Synced via Git? | Owner / Purpose |
|---|---|---|
| `data/notes/` | Yes | Markdown (`.md`) notes organized in folders |
| `data/notes/quick-notes.txt` | Yes | Timestamped quick notes |
| `data/routine/` | Yes | Daily habit definitions, completions, streaks, history |
| `data/Todo/todo.txt` | Yes | Active tasks in `todo.txt` format (`(A)–(F)`, `due:`, `+project`, `@context`, `rec:`) |
| `data/Todo/done.txt` | Yes | Archived completed tasks |
| `data/Todo/inbox.txt` | Yes | Quick-captured inbox tasks |
| `data/Todo/checklists/` | Yes | Reusable checklist templates and active checklists |
| `data/timers/` | Yes | Saved timer presets and shared timer definitions |
| `data/reminders/` | Yes | Scheduled and recurring reminders |
| `state/` | **No** (`.gitignore`) | Device-local logs, sync locks, PID files, local timer worker state |

## 2. Device-Local Preferences (Not Synced)

- **Enabled Feature Modules:** Stored in Android `DataStore` (`feature_modules`). Disabling a module on Android hides its UI and stops its background alarms/services/workers without deleting or modifying any files in `data/`.
- **Git Credentials:** Personal Access Token (PAT) stored in Android Keystore / encrypted preferences.
- **UI Theme & Notification Channels:** Configured per device.

## 3. Atomic Writes

All writes to `data/` files on Android must write to a temporary file in the same directory and atomically rename/replace the target file (matching `CorePaths::writeFileAtomically` on desktop).
