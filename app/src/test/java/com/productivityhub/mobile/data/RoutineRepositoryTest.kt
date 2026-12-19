package com.productivityhub.mobile.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.LocalDate

class RoutineRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun scheduleTagsMatchExpectedDays() {
        val saturday = LocalDate.of(2026, 12, 19) // Saturday
        val monday = LocalDate.of(2026, 12, 21)   // Monday

        assertTrue(RoutineRepository.matchesScheduleTags("Drink water @Daily", saturday))
        assertTrue(RoutineRepository.matchesScheduleTags("Deep work @Weekday", monday))
        assertFalse(RoutineRepository.matchesScheduleTags("Deep work @Weekday", saturday))
        assertTrue(RoutineRepository.matchesScheduleTags("Laundry @Weekend", saturday))
        assertTrue(RoutineRepository.matchesScheduleTags("Gym @Mon", monday))
        assertFalse(RoutineRepository.matchesScheduleTags("Gym @Mon", saturday))
    }

    @Test
    fun rolloverAndCompletionUpdateState() {
        val paths = SuitePaths(tempFolder.newFolder("suite"))
        val repo = RoutineRepository(paths)
        val today = LocalDate.of(2026, 12, 19)

        repo.addHabit("Meditate @Daily", today)
        val initial = repo.loadState(today)
        assertEquals(listOf("Meditate @Daily"), initial.todo)
        assertEquals(0, initial.progressPercent)

        assertTrue(repo.markDone("Meditate @Daily"))
        val after = repo.loadState(today)
        assertTrue(after.todo.isEmpty())
        assertEquals(listOf("Meditate @Daily"), after.done)
        assertEquals(100, after.progressPercent)
    }
}
