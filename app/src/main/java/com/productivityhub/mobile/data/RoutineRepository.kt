package com.productivityhub.mobile.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

data class RoutineState(
    val date: LocalDate,
    val todo: List<String>,
    val done: List<String>,
    val skipped: List<String>,
) {
    val totalCount: Int get() = todo.size + done.size + skipped.size
    val progressPercent: Int
        get() = if (totalCount <= 0) 0 else ((done.size + skipped.size) * 100) / totalCount
}

class RoutineRepository(private val paths: SuitePaths) {

    fun loadState(today: LocalDate = LocalDate.now()): RoutineState {
        paths.ensureDirectories()
        checkRollover(today)
        return RoutineState(
            date = today,
            todo = AtomicFiles.readNonBlankLines(paths.routineTodoFile),
            done = AtomicFiles.readNonBlankLines(paths.routineDoneFile),
            skipped = AtomicFiles.readNonBlankLines(paths.routineSkipFile),
        )
    }

    fun checkRollover(today: LocalDate = LocalDate.now()) {
        paths.ensureDirectories()
        val lastRunStr = AtomicFiles.readNonBlankLines(paths.routineLastRunFile).firstOrNull()
        val todayStr = today.toString()
        if (lastRunStr == todayStr) return

        // Archive previous day's results into history.log if a previous run existed
        if (!lastRunStr.isNullOrEmpty()) {
            val prevDone = AtomicFiles.readNonBlankLines(paths.routineDoneFile)
            val prevSkip = AtomicFiles.readNonBlankLines(paths.routineSkipFile)
            val prevTodo = AtomicFiles.readNonBlankLines(paths.routineTodoFile)
            val total = prevDone.size + prevSkip.size + prevTodo.size
            if (total > 0) {
                val summary = "$lastRunStr|done:${prevDone.size}|skip:${prevSkip.size}|missed:${prevTodo.size}"
                AtomicFiles.appendLine(paths.routineHistoryFile, summary)
            }
        }

        val master = AtomicFiles.readNonBlankLines(paths.routineMasterFile)
        val todaysTasks = master.filter { matchesScheduleTags(it, today) }
        AtomicFiles.writeLinesAtomically(paths.routineTodoFile, todaysTasks)
        AtomicFiles.writeLinesAtomically(paths.routineDoneFile, emptyList())
        AtomicFiles.writeLinesAtomically(paths.routineSkipFile, emptyList())
        AtomicFiles.writeTextAtomically(paths.routineLastRunFile, "$todayStr\n")
    }

    fun markDone(task: String): Boolean = moveTask(task, paths.routineTodoFile, paths.routineDoneFile)

    fun markSkipped(task: String): Boolean = moveTask(task, paths.routineTodoFile, paths.routineSkipFile)

    fun undoFromDone(task: String): Boolean = moveTask(task, paths.routineDoneFile, paths.routineTodoFile)

    fun undoFromSkipped(task: String): Boolean = moveTask(task, paths.routineSkipFile, paths.routineTodoFile)

    fun addHabit(task: String, today: LocalDate = LocalDate.now()) {
        val clean = task.trim()
        if (clean.isEmpty()) return
        paths.ensureDirectories()
        AtomicFiles.appendLine(paths.routineMasterFile, clean)
        if (matchesScheduleTags(clean, today)) {
            AtomicFiles.appendLine(paths.routineTodoFile, clean)
        }
    }

    private fun moveTask(task: String, fromFile: java.io.File, toFile: java.io.File): Boolean {
        val fromLines = AtomicFiles.readNonBlankLines(fromFile).toMutableList()
        val idx = fromLines.indexOf(task)
        if (idx < 0) return false
        fromLines.removeAt(idx)
        AtomicFiles.writeLinesAtomically(fromFile, fromLines)
        AtomicFiles.appendLine(toFile, task)
        return true
    }

    companion object {
        private val ANY_SCHEDULE_TAG_RE =
            Regex("@(?:Daily|Weekday|Weekend|Mon|Tue|Wed|Thu|Fri|Sat|Sun)\\b")
        private val WEEKEND_RE = Regex("@Weekend\\b")
        private val WEEKDAY_RE = Regex("@Weekday\\b")

        fun matchesScheduleTags(taskLine: String, date: LocalDate): Boolean {
            if (!ANY_SCHEDULE_TAG_RE.containsMatchIn(taskLine)) return true

            val dayShort = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)
            val isWeekend = date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY

            val dayOrDaily = Regex("@(?:${Regex.escape(dayShort)}|Daily)\\b")
            if (dayOrDaily.containsMatchIn(taskLine)) return true
            if (isWeekend && WEEKEND_RE.containsMatchIn(taskLine)) return true
            if (!isWeekend && WEEKDAY_RE.containsMatchIn(taskLine)) return true
            return false
        }
    }
}
