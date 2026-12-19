package com.productivityhub.mobile.data

import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class TodoItem(
    val lineNumber: Int,
    val raw: String,
    val done: Boolean = false,
    val priority: String = "",
    val created: String = "",
    val completed: String = "",
    val projects: List<String> = emptyList(),
    val contexts: List<String> = emptyList(),
    val due: String = "",
    val rec: String = "",
    val threshold: String = "",
    val overdue: Boolean = false,
    val dueToday: Boolean = false,
)

data class ChecklistItem(
    val text: String,
    val checked: Boolean,
)

class TasksRepository(private val paths: SuitePaths) {

    fun loadTasks(today: LocalDate = LocalDate.now()): List<TodoItem> {
        val lines = AtomicFiles.readNonBlankLines(paths.todoFile)
        return lines.mapIndexed { idx, line -> parseLine(line, idx + 1, today) }
    }

    fun addTask(rawText: String, today: LocalDate = LocalDate.now()) {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return
        paths.ensureDirectories()
        AtomicFiles.appendLine(paths.todoFile, trimmed)
    }

    fun completeTask(lineNumber: Int, today: LocalDate = LocalDate.now()): Boolean {
        val lines = AtomicFiles.readNonBlankLines(paths.todoFile).toMutableList()
        val idx = lineNumber - 1
        if (idx !in lines.indices) return false

        val parsed = parseLine(lines[idx], lineNumber, today)
        if (parsed.done) return false

        val todayStr = today.format(DateTimeFormatter.ISO_LOCAL_DATE)
        val withoutPrio = lines[idx].replaceFirst(Regex("^\\([A-Z]\\)\\s+"), "")
        lines[idx] = "x $todayStr $withoutPrio"

        // If recurring, spawn next occurrence
        if (parsed.rec.isNotEmpty()) {
            val nextRaw = computeNextRecurrence(lines[idx], parsed, today)
            if (nextRaw != null) {
                lines.add(nextRaw)
            }
        }

        AtomicFiles.writeLinesAtomically(paths.todoFile, lines)
        return true
    }

    fun deleteTask(lineNumber: Int): Boolean {
        val lines = AtomicFiles.readNonBlankLines(paths.todoFile).toMutableList()
        val idx = lineNumber - 1
        if (idx !in lines.indices) return false
        lines.removeAt(idx)
        AtomicFiles.writeLinesAtomically(paths.todoFile, lines)
        return true
    }

    fun archiveCompleted(): Int {
        val lines = AtomicFiles.readNonBlankLines(paths.todoFile)
        val (done, pending) = lines.partition { parseLine(it, 0).done }
        if (done.isEmpty()) return 0

        val existingDone = AtomicFiles.readNonBlankLines(paths.doneFile)
        AtomicFiles.writeLinesAtomically(paths.doneFile, existingDone + done)
        AtomicFiles.writeLinesAtomically(paths.todoFile, pending)
        return done.size
    }

    fun listChecklists(): List<File> {
        paths.ensureDirectories()
        return paths.checklistsDir
            .listFiles { file -> file.isFile && !file.name.startsWith(".") }
            ?.sortedBy { it.name.lowercase() }
            ?: emptyList()
    }

    fun loadChecklist(file: File): List<ChecklistItem> {
        return AtomicFiles.readNonBlankLines(file).map { line ->
            when {
                line.startsWith("[x] ", ignoreCase = true) -> ChecklistItem(line.drop(4).trim(), true)
                line.startsWith("[ ] ") -> ChecklistItem(line.drop(4).trim(), false)
                line.startsWith("- [x] ", ignoreCase = true) -> ChecklistItem(line.drop(6).trim(), true)
                line.startsWith("- [ ] ") -> ChecklistItem(line.drop(6).trim(), false)
                else -> ChecklistItem(line, false)
            }
        }
    }

    fun saveChecklist(file: File, items: List<ChecklistItem>) {
        val lines = items.map { item ->
            val prefix = if (item.checked) "[x] " else "[ ] "
            prefix + item.text.trim()
        }
        AtomicFiles.writeLinesAtomically(file, lines)
    }

    fun exportUncheckedToTasks(file: File): Int {
        val items = loadChecklist(file).filter { !it.checked }
        if (items.isEmpty()) return 0
        paths.ensureDirectories()
        val existing = AtomicFiles.readNonBlankLines(paths.todoFile)
        val toAdd = items.map { it.text }
        AtomicFiles.writeLinesAtomically(paths.todoFile, existing + toAdd)
        return toAdd.size
    }

    private fun computeNextRecurrence(completedLine: String, item: TodoItem, today: LocalDate): String? {
        val rec = item.rec.lowercase()
        val strict = rec.startsWith("+")
        val spec = if (strict) rec.drop(1) else rec
        val match = Regex("^(\\d+)([dwmy])$").matchEntire(spec) ?: return null
        val amount = match.groupValues[1].toLongOrNull() ?: return null
        val unit = match.groupValues[2]

        val baseDate = if (strict && item.due.isNotEmpty()) {
            runCatching { LocalDate.parse(item.due) }.getOrDefault(today)
        } else {
            today
        }
        val nextDue = when (unit) {
            "d" -> baseDate.plusDays(amount)
            "w" -> baseDate.plusWeeks(amount)
            "m" -> baseDate.plusMonths(amount)
            "y" -> baseDate.plusYears(amount)
            else -> return null
        }.format(DateTimeFormatter.ISO_LOCAL_DATE)

        val cleaned = item.raw
            .replaceFirst(Regex("^x\\s+\\d{4}-\\d{2}-\\d{2}\\s+"), "")
            .replace(Regex("\\bdue:\\S+"), "due:$nextDue")
        return if (cleaned.contains("due:")) cleaned else "$cleaned due:$nextDue"
    }

    companion object {
        private val DATE_RE = Regex("^\\d{4}-\\d{2}-\\d{2}$")
        private val PRIO_RE = Regex("^\\(([A-Z])\\)$")

        fun parseLine(line: String, lineNumber: Int, today: LocalDate = LocalDate.now()): TodoItem {
            val raw = line.trim()
            if (raw.isEmpty()) return TodoItem(lineNumber = lineNumber, raw = "")

            val tokens = raw.split(Regex("\\s+")).filter { it.isNotEmpty() }
            var idx = 0
            var done = false
            var completed = ""
            var priority = ""
            var created = ""

            if (idx < tokens.size && tokens[idx] == "x") {
                done = true
                idx++
                if (idx < tokens.size && DATE_RE.matches(tokens[idx])) {
                    completed = tokens[idx]
                    idx++
                }
            }

            if (!done && idx < tokens.size) {
                val m = PRIO_RE.matchEntire(tokens[idx])
                if (m != null) {
                    priority = m.groupValues[1]
                    idx++
                }
            }

            if (idx < tokens.size && DATE_RE.matches(tokens[idx])) {
                created = tokens[idx]
                idx++
            }

            val projects = mutableListOf<String>()
            val contexts = mutableListOf<String>()
            var due = ""
            var rec = ""
            var threshold = ""

            for (i in idx until tokens.size) {
                val tok = tokens[i]
                when {
                    tok.startsWith("+") && tok.length > 1 -> projects += tok.substring(1)
                    tok.startsWith("@") && tok.length > 1 -> contexts += tok.substring(1)
                    tok.startsWith("due:") && tok.length > 4 -> due = tok.substring(4)
                    tok.startsWith("rec:") && tok.length > 4 -> rec = tok.substring(4)
                    tok.startsWith("t:") && tok.length > 2 -> threshold = tok.substring(2)
                }
            }

            var overdue = false
            var dueToday = false
            if (!done && due.isNotEmpty()) {
                runCatching { LocalDate.parse(due) }.getOrNull()?.let { d ->
                    overdue = d.isBefore(today)
                    dueToday = d.isEqual(today)
                }
            }

            return TodoItem(
                lineNumber = lineNumber,
                raw = raw,
                done = done,
                priority = priority,
                created = created,
                completed = completed,
                projects = projects,
                contexts = contexts,
                due = due,
                rec = rec,
                threshold = threshold,
                overdue = overdue,
                dueToday = dueToday,
            )
        }
    }
}
