package com.productivityhub.mobile.reminders

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.productivityhub.mobile.MainActivity
import com.productivityhub.mobile.core.FeatureModule
import com.productivityhub.mobile.core.FeaturePreferences
import com.productivityhub.mobile.data.ReminderHistoryEntry
import com.productivityhub.mobile.data.RemindersRepository
import com.productivityhub.mobile.data.SuitePaths
import com.productivityhub.mobile.notifications.NotificationChannels
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.io.File

class ReminderAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        NotificationChannels.ensureAll(context)
        val id = intent.getIntExtra(EXTRA_ID, 0)
        val message = intent.getStringExtra(EXTRA_MESSAGE) ?: "Reminder"
        val recurrence = intent.getStringExtra(EXTRA_RECURRENCE) ?: ""
        val nm = context.getSystemService(NotificationManager::class.java)

        when (intent.action) {
            ACTION_SNOOZE -> {
                nm?.cancel(id)
                ReminderScheduler.snooze10m(context, id, message, recurrence)
            }
            ACTION_DISMISS -> {
                nm?.cancel(id)
            }
            ACTION_FIRE -> {
                val enabled = runBlocking {
                    FeaturePreferences(context).isEnabled(FeatureModule.REMINDERS).first()
                }
                if (!enabled) return

                // Log to shared history.json
                val paths = SuitePaths(File(context.filesDir, "suite"))
                RemindersRepository(paths).appendHistory(
                    ReminderHistoryEntry(
                        message = message,
                        firedAtEpochSeconds = System.currentTimeMillis() / 1000L,
                        recurrence = recurrence,
                    )
                )

                // Remove one-shot or reschedule recurring
                ReminderScheduler.remove(context, id)
                if (recurrence.isNotEmpty()) {
                    ReminderScheduler.schedule(context, message, recurrence)
                }

                val snoozePi = PendingIntent.getBroadcast(
                    context,
                    id * 10 + 1,
                    Intent(context, ReminderAlarmReceiver::class.java).apply {
                        action = ACTION_SNOOZE
                        putExtra(EXTRA_ID, id)
                        putExtra(EXTRA_MESSAGE, message)
                        putExtra(EXTRA_RECURRENCE, recurrence)
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )

                val dismissPi = PendingIntent.getBroadcast(
                    context,
                    id * 10 + 2,
                    Intent(context, ReminderAlarmReceiver::class.java).apply {
                        action = ACTION_DISMISS
                        putExtra(EXTRA_ID, id)
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )

                val openPi = PendingIntent.getActivity(
                    context,
                    id,
                    Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )

                val notif = NotificationCompat.Builder(context, NotificationChannels.REMINDERS)
                    .setSmallIcon(android.R.drawable.ic_popup_reminder)
                    .setContentTitle("Reminder")
                    .setContentText(message)
                    .setAutoCancel(true)
                    .setContentIntent(openPi)
                    .addAction(0, "Snooze 10m", snoozePi)
                    .addAction(0, "Dismiss", dismissPi)
                    .build()

                nm?.notify(id, notif)
            }
        }
    }

    companion object {
        const val ACTION_FIRE = "com.productivityhub.mobile.reminders.FIRE"
        const val ACTION_SNOOZE = "com.productivityhub.mobile.reminders.SNOOZE"
        const val ACTION_DISMISS = "com.productivityhub.mobile.reminders.DISMISS"

        const val EXTRA_ID = "id"
        const val EXTRA_MESSAGE = "message"
        const val EXTRA_RECURRENCE = "recurrence"
    }
}

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val enabled = runBlocking {
            FeaturePreferences(context).isEnabled(FeatureModule.REMINDERS).first()
        }
        if (enabled) {
            ReminderScheduler.rescheduleAll(context)
        }
    }
}
