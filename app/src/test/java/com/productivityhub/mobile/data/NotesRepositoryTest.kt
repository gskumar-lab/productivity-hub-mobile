package com.productivityhub.mobile.data

import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.LocalDateTime

class NotesRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun savesAndSearchesMarkdownNotesWithTags() {
        val paths = SuitePaths(tempFolder.newFolder("suite"))
        val repo = NotesRepository(paths)

        repo.saveNote("work/roadmap.md", "# Roadmap\nLaunch #android app #sync")
        val notes = repo.listNotes()
        assertEquals(1, notes.size)
        assertEquals("work/roadmap.md", notes[0].relPath)
        assertEquals(listOf("android", "sync"), notes[0].tags)

        val hits = repo.searchNotes("android")
        assertEquals(1, hits.size)
    }

    @Test
    fun quickNotesLoadInReverseChronologicalOrder() {
        val paths = SuitePaths(tempFolder.newFolder("suite"))
        val repo = NotesRepository(paths)

        repo.addQuickNote("First thought", LocalDateTime.of(2026, 12, 19, 9, 0, 0))
        repo.addQuickNote("Second thought", LocalDateTime.of(2026, 12, 19, 9, 5, 0))

        val loaded = repo.loadQuickNotes()
        assertEquals(2, loaded.size)
        assertEquals("Second thought", loaded[0].text)
        assertEquals("First thought", loaded[1].text)
    }
}
