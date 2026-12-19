package com.productivityhub.mobile.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context

object NotificationChannels {
    const val TIMERS_ONGOING = "timers_ongoing"
    const val TIMERS_DONE = "timers_done"
    const val REMINDERS = "reminders_alerts"
    const val QUICK_CAPTURE = "quick_capture_persistent"

    fun ensureAll(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return

        val ongoing = NotificationChannel(
            TIMERS_ONGOING,
            "Active Timers",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Live countdown for running timers and Pomodoro"
        }

        val timerDone = NotificationChannel(
            TIMERS_DONE,
            "Timer Completed",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Alerts when a timer or Pomodoro finishes"
        }

        val reminders = NotificationChannel(
            REMINDERS,
            "Reminders",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Scheduled and recurring reminder alerts"
        }

        val quickCapture = NotificationChannel(
            QUICK_CAPTURE,
            "Quick Capture Bar",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Persistent notification for inline Quick Note & Task input"
            setShowBadge(false)
        }

        nm.createNotificationChannels(listOf(ongoing, timerDone, reminders, quickCapture))
    }
}
