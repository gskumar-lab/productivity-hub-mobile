package com.productivityhub.mobile.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.productivityhub.mobile.data.AtomicFiles
import com.productivityhub.mobile.data.RemindersRepository
import com.productivityhub.mobile.data.SuitePaths
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class ActiveReminder(
    val id: Int,
    val message: String,
    val triggerAtMillis: Long,
    val label: String,
    val recurrence: String = "",
)

object ReminderScheduler {

    private fun storeFile(context: Context): File =
        File(SuitePaths(File(context.filesDir, "suite")).stateDir, "active_reminders.json")

    fun loadActive(context: Context): List<ActiveReminder> {
        val file = storeFile(context)
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        ActiveReminder(
                            id = o.getInt("id"),
                            message = o.getString("message"),
                            triggerAtMillis = o.getLong("triggerAtMillis"),
                            label = o.optString("label"),
                            recurrence = o.optString("recurrence"),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveActive(context: Context, list: List<ActiveReminder>) {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("message", r.message)
                    put("triggerAtMillis", r.triggerAtMillis)
                    put("label", r.label)
                    if (r.recurrence.isNotEmpty()) put("recurrence", r.recurrence)
                }
            )
        }
        AtomicFiles.writeTextAtomically(storeFile(context), arr.toString())
    }

    fun schedule(context: Context, message: String, rawTime: String): ActiveReminder? {
        val parsed = RemindersRepository.parseReminderTime(rawTime) ?: return null
        val triggerAt = System.currentTimeMillis() + parsed.delaySeconds * 1000L
        val existing = loadActive(context)
        val nextId = ((existing.maxOfOrNull { it.id } ?: 100) + 1)
        val reminder = ActiveReminder(
            id = nextId,
            message = message.trim(),
            triggerAtMillis = triggerAt,
            label = parsed.label,
            recurrence = parsed.recurrence,
        )
        saveActive(context, existing + reminder)
        setAlarm(context, reminder)
        return reminder
    }

    fun snooze10m(context: Context, id: Int, message: String, recurrence: String = "") {
        val triggerAt = System.currentTimeMillis() + 10 * 60 * 1000L
        val updated = loadActive(context).filterNot { it.id == id } + ActiveReminder(
            id = id,
            message = message,
            triggerAtMillis = triggerAt,
            label = "Snoozed 10m",
            recurrence = recurrence,
        )
        saveActive(context, updated)
        setAlarm(context, updated.last())
    }

    fun remove(context: Context, id: Int) {
        cancelAlarm(context, id)
        saveActive(context, loadActive(context).filterNot { it.id == id })
    }

    fun cancelAllAlarms(context: Context) {
        loadActive(context).forEach { cancelAlarm(context, it.id) }
    }

    fun rescheduleAll(context: Context) {
        val now = System.currentTimeMillis()
        loadActive(context).forEach { r ->
            if (r.triggerAtMillis > now) {
                setAlarm(context, r)
            }
        }
    }

    private fun setAlarm(context: Context, reminder: ActiveReminder) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = alarmPendingIntent(context, reminder)
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
        if (canExact) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.triggerAtMillis, pi)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.triggerAtMillis, pi)
        }
    }

    private fun cancelAlarm(context: Context, id: Int) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = ReminderAlarmReceiver.ACTION_FIRE
        }
        val pi = PendingIntent.getBroadcast(
            context,
            id,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pi != null) {
            am.cancel(pi)
            pi.cancel()
        }
    }

    private fun alarmPendingIntent(context: Context, reminder: ActiveReminder): PendingIntent {
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = ReminderAlarmReceiver.ACTION_FIRE
            putExtra(ReminderAlarmReceiver.EXTRA_ID, reminder.id)
            putExtra(ReminderAlarmReceiver.EXTRA_MESSAGE, reminder.message)
            putExtra(ReminderAlarmReceiver.EXTRA_RECURRENCE, reminder.recurrence)
        }
        return PendingIntent.getBroadcast(
            context,
            reminder.id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
