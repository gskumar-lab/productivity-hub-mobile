package com.productivityhub.mobile.reminders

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
import com.productivityhub.mobile.data.ReminderHistoryEntry
import com.productivityhub.mobile.data.RemindersRepository
import com.productivityhub.mobile.data.SuitePaths
import com.productivityhub.mobile.notifications.NotificationChannels
import com.productivityhub.mobile.notifications.QuickCaptureNotification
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
            ACTION_SNOOZE_CUSTOM -> {
                val reply = RemoteInput.getResultsFromIntent(intent)
                    ?.getCharSequence(KEY_SNOOZE_INPUT)
                    ?.toString()
                    ?.trim()
                nm?.cancel(id)
                if (!reply.isNullOrEmpty() && RemindersRepository.parseReminderTime(reply) != null) {
                    ReminderScheduler.schedule(context, message, reply)
                } else {
                    ReminderScheduler.snooze10m(context, id, message, recurrence)
                }
            }
            ACTION_DISMISS -> {
                nm?.cancel(id)
            }
            ACTION_FIRE -> {
                val enabled = runBlocking {
                    FeaturePreferences(context).isEnabled(FeatureModule.REMINDERS).first()
                }
                if (!enabled) return

                val paths = SuitePaths(File(context.filesDir, "suite"))
                RemindersRepository(paths).appendHistory(
                    ReminderHistoryEntry(
                        message = message,
                        firedAtEpochSeconds = System.currentTimeMillis() / 1000L,
                        recurrence = recurrence,
                    )
                )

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

                val customSnoozeInput = RemoteInput.Builder(KEY_SNOOZE_INPUT)
                    .setLabel("e.g. 30m, 1h, 18:00")
                    .build()
                val customSnoozePi = PendingIntent.getBroadcast(
                    context,
                    id * 10 + 3,
                    Intent(context, ReminderAlarmReceiver::class.java).apply {
                        action = ACTION_SNOOZE_CUSTOM
                        putExtra(EXTRA_ID, id)
                        putExtra(EXTRA_MESSAGE, message)
                        putExtra(EXTRA_RECURRENCE, recurrence)
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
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

                val customSnoozeAction = NotificationCompat.Action.Builder(0, "Snooze...", customSnoozePi)
                    .addRemoteInput(customSnoozeInput)
                    .build()

                val notif = NotificationCompat.Builder(context, NotificationChannels.REMINDERS)
                    .setSmallIcon(android.R.drawable.ic_popup_reminder)
                    .setContentTitle("Reminder")
                    .setContentText(message)
                    .setOngoing(true)
                    .setContentIntent(openPi)
                    .addAction(0, "Snooze 10m", snoozePi)
                    .addAction(customSnoozeAction)
                    .addAction(0, "Dismiss", dismissPi)
                    .build()

                nm?.notify(id, notif)
            }
        }
    }

    companion object {
        const val ACTION_FIRE = "com.productivityhub.mobile.reminders.FIRE"
        const val ACTION_SNOOZE = "com.productivityhub.mobile.reminders.SNOOZE"
        const val ACTION_SNOOZE_CUSTOM = "com.productivityhub.mobile.reminders.SNOOZE_CUSTOM"
        const val ACTION_DISMISS = "com.productivityhub.mobile.reminders.DISMISS"

        const val KEY_SNOOZE_INPUT = "snooze_duration_input"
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
        QuickCaptureNotification.refresh(context)
    }
}
