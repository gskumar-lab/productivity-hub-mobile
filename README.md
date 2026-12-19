# Productivity Hub Mobile (Android)

An Android companion port of [Productivity Hub](https://github.com/gskumar-lab/productivity-hub) built with **Kotlin**, **Jetpack Compose**, **Material 3**, and **JGit**.

It uses the exact same plain-text and Markdown `data/` format (`notes/`, `quick-notes.txt`, `routine/`, `Todo/todo.txt`, `Todo/checklists/`, `timers/`, `reminders/`) so your Linux desktop and Android phone stay in sync over Git.

## Features
- **Modular Feature Toggles (`Settings → Modules`):** Enable or disable any module (`Notes`, `Routine`, `Tasks & Checklists`, `Timers & Pomodoro`, `Reminders`, `Git Sync`) at any time. Disabling a module hides its UI and stops its background work without deleting any data.
- **Overview Dashboard & Quick Capture (`+`):** At-a-glance summary for enabled modules plus a Quick Capture sheet (also triggered via Android's **Share** menu).
- **Tasks & Checklists:** `todo.txt` parser with `(A)–(F)` priorities, `+projects`, `@contexts`, `due:`, `rec:` recurrence, `done.txt` archiving, and checklists export.
- **Routine:** Daily habits (`@Daily`, `@Weekday`, `@Weekend`, `@Mon–@Sun`), rollover, Done/Skip/Undo, and one-tap Pomodoro launch.
- **Notes:** Markdown vault with `#tag` search, Edit/Preview toggle, and timestamped Quick Notes.
- **Timers & Reminders:** `ForegroundService` countdown/Pomodoro notifications and `AlarmManager` reminders with **Snooze 10m** / **Dismiss** actions and `BOOT_COMPLETED` restore.
- **Git Sync:** Pure-JVM sync via JGit over HTTPS + PAT (stored in `EncryptedSharedPreferences`), `WorkManager` periodic sync, and `Keep Local` / `Use Remote` / `Abort` conflict resolution. See [DATA_SPEC.md](DATA_SPEC.md) for the full desktop–mobile storage contract.
- **Home Screen Widget:** Shows today's Routine progress and pending Tasks count for enabled modules.

## Building

Requires **Android Studio** (or Android SDK 35 + JDK 17–21 + Gradle):

1. Open `/home/gskumar/Work/productivity-hub-mobile` in Android Studio, or run `./gradlew assembleDebug` once Gradle wrapper / Android SDK is configured.
2. Run unit tests with `./gradlew testDebugUnitTest`.
