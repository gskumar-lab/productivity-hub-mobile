package com.productivityhub.mobile.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.LocalDate

class TasksRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun parsesTodoTxtMetadataCorrectly() {
        val today = LocalDate.of(2026, 12, 19)
        val item = TasksRepository.parseLine(
            "(A) 2026-12-01 Pay rent +Finance @home due:2026-12-18 rec:1m",
            lineNumber = 1,
            today = today,
        )

        assertFalse(item.done)
        assertEquals("A", item.priority)
        assertEquals("2026-12-01", item.created)
        assertEquals(listOf("Finance"), item.projects)
        assertEquals(listOf("home"), item.contexts)
        assertEquals("2026-12-18", item.due)
        assertEquals("1m", item.rec)
        assertTrue(item.overdue)
        assertFalse(item.dueToday)
    }

    @Test
    fun completesRecurringTaskAndSpawnsNextOccurrence() {
        val paths = SuitePaths(tempFolder.newFolder("suite"))
        val repo = TasksRepository(paths)
        val today = LocalDate.of(2026, 12, 19)

        repo.addTask("(B) Weekly review +GTD due:2026-12-19 rec:1w", today)
        assertTrue(repo.completeTask(1, today))

        val tasks = repo.loadTasks(today)
        assertEquals(2, tasks.size)
        assertTrue(tasks[0].done)
        assertEquals("2026-12-19", tasks[0].completed)
        assertFalse(tasks[1].done)
        assertEquals("2026-12-26", tasks[1].due)
    }
}
