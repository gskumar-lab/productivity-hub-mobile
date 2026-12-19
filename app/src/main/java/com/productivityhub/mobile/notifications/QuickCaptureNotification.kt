package com.productivityhub.mobile.notifications

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.RemoteInput
import com.productivityhub.mobile.MainActivity
import com.productivityhub.mobile.core.FeatureModule
import com.productivityhub.mobile.core.FeaturePreferences
import com.productivityhub.mobile.data.NotesRepository
import com.productivityhub.mobile.data.RoutineRepository
import com.productivityhub.mobile.data.SuitePaths
import com.productivityhub.mobile.data.TasksRepository
import com.productivityhub.mobile.widget.ProductivityWidgetProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.io.File

object QuickCaptureNotification {
    private const val NOTIF_ID = 3001
    private const val PREFS_NAME = "quick_capture_notif_prefs"
    private const val KEY_ENABLED = "enabled"

    const val KEY_NOTE_INPUT = "quick_note_reply"
    const val KEY_TASK_INPUT = "quick_task_reply"

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENABLED, true)

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ENABLED, enabled)
            .apply()
        if (enabled) refresh(context) else cancel(context)
    }

    fun cancel(context: Context) {
        context.getSystemService(NotificationManager::class.java)?.cancel(NOTIF_ID)
    }

    fun refresh(context: Context) {
        if (!isEnabled(context)) {
            cancel(context)
            return
        }
        NotificationChannels.ensureAll(context)
        val enabled = runBlocking { FeaturePreferences(context).enabledModules.first() }
        val hasNotes = FeatureModule.NOTES in enabled
        val hasTasks = FeatureModule.TASKS in enabled
        val hasRoutine = FeatureModule.ROUTINE in enabled

        if (!hasNotes && !hasTasks && !hasRoutine) {
            cancel(context)
            return
        }

        val paths = SuitePaths(File(context.filesDir, "suite"))
        val summaryParts = mutableListOf<String>()
        if (hasRoutine) {
            val r = RoutineRepository(paths).loadState()
            summaryParts += "Routine ${r.done.size}/${r.totalCount}"
        }
        if (hasTasks) {
            val pending = TasksRepository(paths).loadTasks().count { !it.done }
            summaryParts += "$pending tasks pending"
        }

        val openPi = PendingIntent.getActivity(
            context,
            NOTIF_ID,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = NotificationCompat.Builder(context, NotificationChannels.QUICK_CAPTURE)
            .setSmallIcon(android.R.drawable.ic_menu_edit)
            .setContentTitle("Productivity Hub")
            .setContentText(summaryParts.joinToString(" · ").ifEmpty { "Quick Capture ready" })
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openPi)

        if (hasNotes) {
            val noteInput = RemoteInput.Builder(KEY_NOTE_INPUT)
                .setLabel("Write a quick note...")
                .build()
            val notePi = PendingIntent.getBroadcast(
                context,
                3002,
                Intent(context, QuickCaptureReceiver::class.java).apply {
                    action = QuickCaptureReceiver.ACTION_QUICK_NOTE
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
            )
            builder.addAction(
                NotificationCompat.Action.Builder(0, "+ Note", notePi)
                    .addRemoteInput(noteInput)
                    .build()
            )
        }

        if (hasTasks) {
            val taskInput = RemoteInput.Builder(KEY_TASK_INPUT)
                .setLabel("Add task (e.g. Pay rent due:2026-12-20)")
                .build()
            val taskPi = PendingIntent.getBroadcast(
                context,
                3003,
                Intent(context, QuickCaptureReceiver::class.java).apply {
                    action = QuickCaptureReceiver.ACTION_QUICK_TASK
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
            )
            builder.addAction(
                NotificationCompat.Action.Builder(0, "+ Task", taskPi)
                    .addRemoteInput(taskInput)
                    .build()
            )
        }

        if (hasRoutine) {
            val remaining = RoutineRepository(paths).loadState().todo.firstOrNull()
            if (remaining != null) {
                val habitPi = PendingIntent.getBroadcast(
                    context,
                    3004,
                    Intent(context, QuickCaptureReceiver::class.java).apply {
                        action = QuickCaptureReceiver.ACTION_COMPLETE_NEXT_HABIT
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                builder.addAction(0, "Done: ${remaining.take(18)}", habitPi)
            }
        }

        context.getSystemService(NotificationManager::class.java)?.notify(NOTIF_ID, builder.build())
    }
}

class QuickCaptureReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val paths = SuitePaths(File(context.filesDir, "suite"))
        val bundle = RemoteInput.getResultsFromIntent(intent)

        when (intent.action) {
            ACTION_QUICK_NOTE -> {
                val text = bundle?.getCharSequence(QuickCaptureNotification.KEY_NOTE_INPUT)?.toString()?.trim()
                if (!text.isNullOrEmpty()) {
                    NotesRepository(paths).addQuickNote(text)
                }
            }
            ACTION_QUICK_TASK -> {
                val text = bundle?.getCharSequence(QuickCaptureNotification.KEY_TASK_INPUT)?.toString()?.trim()
                if (!text.isNullOrEmpty()) {
                    TasksRepository(paths).addTask(text)
                }
            }
            ACTION_COMPLETE_NEXT_HABIT -> {
                val repo = RoutineRepository(paths)
                val next = repo.loadState().todo.firstOrNull()
                if (next != null) {
                    repo.markDone(next)
                }
            }
        }

        QuickCaptureNotification.refresh(context)
        ProductivityWidgetProvider.refreshAll(context)
    }

    companion object {
        const val ACTION_QUICK_NOTE = "com.productivityhub.mobile.notifications.QUICK_NOTE"
        const val ACTION_QUICK_TASK = "com.productivityhub.mobile.notifications.QUICK_TASK"
        const val ACTION_COMPLETE_NEXT_HABIT = "com.productivityhub.mobile.notifications.COMPLETE_NEXT_HABIT"
    }
}
