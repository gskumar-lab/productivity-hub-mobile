# Productivity Hub Mobile (Android)

Your all-in-one personal productivity app for Android—**Notes, Daily Habits, Tasks, Checklists, Timers, and Reminders**—synced with [Productivity Hub](https://github.com/gskumar-lab/productivity-hub) on Linux using your own Git repository.

---

## 1. Download & Install on Android (No Coding Needed)

1. Open the **[Releases](https://github.com/gskumar-lab/productivity-hub-mobile/releases)** page on your phone.
2. Under the latest release (e.g. `v0.1.0`), tap **`productivity-hub-mobile-v0.1.0.apk`** (or `app-debug.apk`) to download it.
3. Tap the downloaded `.apk` file to install it.
   - *First time installing an APK?* Android will ask you to allow **"Install unknown apps"** for your browser or file manager—tap **Settings → Allow**, then go back and tap **Install**.
4. Open **Productivity Hub** from your app drawer and allow notifications when prompted (needed for Timers and Reminders).

---

## 2. First-Time Setup

### Turn Off Features You Don't Need
Don't want Timers or Habits on your phone?
- Tap the **Settings (gear icon)** → **Modules**.
- Toggle any feature (**Notes**, **Routine**, **Tasks & Checklists**, **Timers & Pomodoro**, **Reminders**, **Git Sync**) on or off.
- Turning a module off only hides it and pauses its notifications/alarms—**it never deletes your data**.

### Sync With Your Linux Desktop (Optional)
If you want your tasks, notes, and routines to stay synced with your computer:
1. Create a **private GitHub repository** (or use the same one you already use on Linux desktop).
2. Create a GitHub **Personal Access Token (PAT)**:
   - Go to **GitHub → Settings → Developer settings → Personal access tokens → Fine-grained tokens** (or Tokens classic).
   - Grant **Read and Write** access to **Contents** for your data repo and copy the token.
3. In the Android app, open **Settings → Git Sync**:
   - **Remote HTTPS URL:** `https://github.com/<your-username>/<your-data-repo>.git`
   - **Branch:** `main`
   - **Username:** `<your-username>`
   - **Personal Access Token (PAT):** paste your token
   - Tap **Save**, then **Sync Now**.

---

## 3. Daily Use Tips
- **Fast Capture (`+` button):** Tap the **`+`** button at the bottom right to save a **Quick Note**, **Task**, or **Reminder** in seconds.
- **Share from Any App:** Select text or a link in your browser → tap **Share** → pick **Productivity Hub** to save it straight to your Quick Notes, Tasks, or Reminders.
- **Home Screen Widget:** Long-press your home screen → **Widgets** → add **Productivity Hub** to see your daily Routine and pending Tasks at a glance.

---

## For Developers (Building from Source)
- Data layout compatibility spec: [DATA_SPEC.md](DATA_SPEC.md)
- GitHub Actions CI automatically runs unit tests (`testDebugUnitTest`) and builds the APK (`assembleDebug`) on every push to `main` and publishes releases on `v*` tags.
- To build locally in **Android Studio**, open this folder and run `./gradlew assembleDebug` (or `gradle assembleDebug` with Android SDK 35 + JDK 17).
