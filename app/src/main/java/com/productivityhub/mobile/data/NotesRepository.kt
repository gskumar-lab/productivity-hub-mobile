package com.productivityhub.mobile.data

import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

data class NoteEntry(
    val relPath: String,
    val title: String,
    val tags: List<String>,
    val file: File,
)

data class QuickNoteEntry(
    val raw: String,
    val timestamp: String,
    val text: String,
)

class NotesRepository(private val paths: SuitePaths) {

    fun listNotes(): List<NoteEntry> {
        paths.ensureDirectories()
        val root = paths.notesDir
        return root.walkTopDown()
            .filter { it.isFile && it.extension.equals("md", ignoreCase = true) }
            .map { file ->
                val rel = file.relativeTo(root).path.replace(File.separatorChar, '/')
                val content = runCatching { file.readText(Charsets.UTF_8) }.getOrDefault("")
                NoteEntry(
                    relPath = rel,
                    title = file.nameWithoutExtension,
                    tags = extractTags(content),
                    file = file,
                )
            }
            .sortedBy { it.relPath.lowercase() }
            .toList()
    }

    fun readNote(relPath: String): String {
        val file = File(paths.notesDir, relPath)
        return if (file.exists()) file.readText(Charsets.UTF_8) else ""
    }

    fun saveNote(relPath: String, content: String) {
        paths.ensureDirectories()
        val file = File(paths.notesDir, relPath)
        AtomicFiles.writeTextAtomically(file, content)
    }

    fun loadQuickNotes(): List<QuickNoteEntry> {
        val rawLines = AtomicFiles.readNonBlankLines(paths.quickNotesFile)
        return rawLines.asReversed().map { raw ->
            val clean = stripTimestamp(raw)
            val ts = if (clean != raw) raw.take(19) else ""
            QuickNoteEntry(raw = raw, timestamp = ts, text = clean)
        }
    }

    fun addQuickNote(text: String, now: LocalDateTime = LocalDateTime.now()) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        paths.ensureDirectories()
        val ts = now.format(TIMESTAMP_FMT)
        AtomicFiles.appendLine(paths.quickNotesFile, "[$ts] $clean")
    }

    fun searchNotes(query: String): List<NoteEntry> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return listNotes()
        return listNotes().filter { entry ->
            entry.relPath.lowercase().contains(q) ||
                entry.tags.any { it.lowercase().contains(q) } ||
                readNote(entry.relPath).lowercase().contains(q)
        }
    }

    companion object {
        private val TIMESTAMP_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
        private val QUICK_NOTE_TS_RE = Regex("^\\[?(\\d{4}-\\d{2}-\\d{2}[ T]\\d{2}:\\d{2}:\\d{2})\\]?\\s*[-:]?\\s*")
        private val TAG_RE = Regex("(?:^|\\s)#([A-Za-z0-9_-]+)")

        fun stripTimestamp(raw: String): String {
            return raw.replaceFirst(QUICK_NOTE_TS_RE, "").trim()
        }

        fun extractTags(content: String): List<String> {
            return TAG_RE.findAll(content)
                .map { it.groupValues[1] }
                .distinct()
                .toList()
        }
    }
}
