package com.productivityhub.mobile.data

import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

data class ParsedReminderSchedule(
    val delaySeconds: Int,
    val label: String,
    val recurrence: String = "",
)

data class ReminderHistoryEntry(
    val message: String,
    val firedAtEpochSeconds: Long,
    val recurrence: String = "",
)

class RemindersRepository(private val paths: SuitePaths) {

    fun loadHistory(): List<ReminderHistoryEntry> {
        val file = paths.remindersHistoryFile
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        ReminderHistoryEntry(
                            message = obj.optString("message"),
                            firedAtEpochSeconds = obj.optLong("firedAt"),
                            recurrence = obj.optString("recurrence"),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun appendHistory(entry: ReminderHistoryEntry) {
        paths.ensureDirectories()
        val existing = loadHistory() + entry
        val arr = JSONArray()
        existing.takeLast(100).forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("message", item.message)
                    put("firedAt", item.firedAtEpochSeconds)
                    if (item.recurrence.isNotEmpty()) put("recurrence", item.recurrence)
                }
            )
        }
        AtomicFiles.writeTextAtomically(paths.remindersHistoryFile, arr.toString())
    }

    companion object {
        private val EVERY_RE = Regex("^every\\s+(\\d+\\s*[smh])$")
        private val DAILY_RE = Regex("^(daily|weekdays)\\s+(.+)$")
        private val RELATIVE_RE = Regex("^(\\d+)\\s*([smh])$")
        private val ISO_DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

        fun parseReminderTime(
            rawInput: String,
            now: LocalDateTime = LocalDateTime.now(),
        ): ParsedReminderSchedule? {
            val trimmed = rawInput.trim()
            if (trimmed.isEmpty()) return null
            val lower = trimmed.lowercase(Locale.ENGLISH)

            // 1. Recurring interval: "every 30m", "every 1h", "every 45s"
            EVERY_RE.matchEntire(lower)?.let { m ->
                val sub = parseReminderTime(m.groupValues[1], now) ?: return null
                return ParsedReminderSchedule(
                    delaySeconds = sub.delaySeconds,
                    label = "every ${sub.label}",
                    recurrence = "every ${sub.label}",
                )
            }

            // 2. Recurring daily / weekdays: "daily 09:00", "weekdays 18:00"
            DAILY_RE.matchEntire(lower)?.let { m ->
                val kind = m.groupValues[1]
                val targetTime = parseClockString(m.groupValues[2]) ?: return null
                var candidate = now.toLocalDate().atTime(targetTime)
                if (!candidate.isAfter(now)) {
                    candidate = candidate.plusDays(1)
                }
                if (kind == "weekdays") {
                    while (candidate.dayOfWeek == DayOfWeek.SATURDAY ||
                        candidate.dayOfWeek == DayOfWeek.SUNDAY
                    ) {
                        candidate = candidate.plusDays(1)
                    }
                }
                val secs = Duration.between(now, candidate).seconds.toInt().coerceAtLeast(1)
                val formattedTime = targetTime.format(DateTimeFormatter.ofPattern("HH:mm"))
                return ParsedReminderSchedule(
                    delaySeconds = secs,
                    label = "$kind $formattedTime",
                    recurrence = "$kind $formattedTime",
                )
            }

            // 3. Relative duration: "15m", "2h", "45s"
            RELATIVE_RE.matchEntire(lower)?.let { m ->
                val value = m.groupValues[1].toIntOrNull() ?: return null
                if (value <= 0) return null
                val unit = m.groupValues[2]
                val secs = when (unit) {
                    "s" -> value
                    "m" -> value * 60
                    "h" -> value * 3600
                    else -> return null
                }
                return ParsedReminderSchedule(delaySeconds = secs, label = "$value$unit")
            }

            // 4. Exact "YYYY-MM-DD HH:mm"
            runCatching { LocalDateTime.parse(trimmed, ISO_DT_FMT) }.getOrNull()?.let { dt ->
                val secs = Duration.between(now, dt).seconds.toInt()
                if (secs <= 0) return null
                return ParsedReminderSchedule(delaySeconds = secs, label = trimmed)
            }

            // 5. Clock time today/tomorrow: "14:30", "9am"
            parseClockString(lower)?.let { t ->
                var candidate = now.toLocalDate().atTime(t)
                if (!candidate.isAfter(now)) {
                    candidate = candidate.plusDays(1)
                }
                val secs = Duration.between(now, candidate).seconds.toInt().coerceAtLeast(1)
                return ParsedReminderSchedule(
                    delaySeconds = secs,
                    label = t.format(DateTimeFormatter.ofPattern("HH:mm")),
                )
            }

            return null
        }

        private fun parseClockString(raw: String): LocalTime? {
            val clean = raw.trim().lowercase(Locale.ENGLISH).replace(" ", "")
            val patterns = listOf("H:mm", "HH:mm", "H:mm:ss", "h:mma", "ha")
            for (pat in patterns) {
                val fmt = DateTimeFormatter.ofPattern(pat, Locale.ENGLISH)
                val parsed = runCatching { LocalTime.parse(clean.uppercase(Locale.ENGLISH), fmt) }.getOrNull()
                if (parsed != null) return parsed
            }
            return null
        }
    }
}
