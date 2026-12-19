package com.productivityhub.mobile.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.time.LocalDateTime

class TimersAndRemindersTest {

    @Test
    fun parsesTimerDurations() {
        assertEquals(5400, TimersRepository.parseDuration("1h30m"))
        assertEquals(45, TimersRepository.parseDuration("45s"))
        assertEquals(1500, TimersRepository.parseDuration("25"))
        assertEquals("1:30:00", TimersRepository.formatTime(5400))
        assertEquals("05:00", TimersRepository.formatTime(300))
    }

    @Test
    fun parsesReminderSchedules() {
        val now = LocalDateTime.of(2026, 12, 19, 10, 0, 0) // Saturday

        val rel = RemindersRepository.parseReminderTime("15m", now)
        assertNotNull(rel)
        assertEquals(900, rel!!.delaySeconds)

        val every = RemindersRepository.parseReminderTime("every 1h", now)
        assertNotNull(every)
        assertEquals(3600, every!!.delaySeconds)
        assertEquals("every 1h", every.recurrence)

        val weekdays = RemindersRepository.parseReminderTime("weekdays 09:00", now)
        assertNotNull(weekdays)
        assertEquals("weekdays 09:00", weekdays!!.recurrence)
    }
}
