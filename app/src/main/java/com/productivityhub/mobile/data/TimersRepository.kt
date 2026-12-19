package com.productivityhub.mobile.data

data class TimerPreset(
    val name: String,
    val seconds: Int,
) {
    val formatted: String get() = TimersRepository.formatTime(seconds)
}

class TimersRepository(private val paths: SuitePaths) {

    fun loadPresets(): List<TimerPreset> {
        paths.ensureDirectories()
        if (!paths.presetsFile.exists()) {
            val defaults = listOf(
                TimerPreset("Tea (5m)", 300),
                TimerPreset("Soft-Boiled Egg (6m)", 360),
                TimerPreset("Power Nap (20m)", 1200),
            )
            savePresets(defaults)
            return defaults
        }

        return AtomicFiles.readNonBlankLines(paths.presetsFile).mapNotNull { line ->
            val sep = line.indexOf('|')
            if (sep <= 0) return@mapNotNull null
            val name = line.substring(0, sep).trim()
            val secs = line.substring(sep + 1).trim().toIntOrNull() ?: return@mapNotNull null
            if (name.isEmpty() || secs <= 0) return@mapNotNull null
            TimerPreset(name = name, seconds = secs)
        }
    }

    fun savePresets(presets: List<TimerPreset>) {
        paths.ensureDirectories()
        val lines = presets
            .filter { it.name.isNotBlank() && it.seconds > 0 }
            .map { "${it.name.trim()}|${it.seconds}" }
        AtomicFiles.writeLinesAtomically(paths.presetsFile, lines)
    }

    companion object {
        private val TOKEN_RE = Regex("(\\d+)\\s*([hms])")

        /**
         * Parses expressions like "1h30m", "10m", "45s", or plain integer minutes/seconds ("25" -> 25m).
         */
        fun parseDuration(input: String): Int {
            val trimmed = input.trim().lowercase()
            if (trimmed.isEmpty()) return 0

            val plain = trimmed.toIntOrNull()
            if (plain != null) {
                return if (plain > 0) plain * 60 else 0
            }

            var totalSecs = 0
            var matchedAny = false
            for (m in TOKEN_RE.findAll(trimmed)) {
                val value = m.groupValues[1].toIntOrNull() ?: continue
                matchedAny = true
                totalSecs += when (m.groupValues[2]) {
                    "h" -> value * 3600
                    "m" -> value * 60
                    "s" -> value
                    else -> 0
                }
            }
            return if (matchedAny && totalSecs > 0) totalSecs else 0
        }

        fun formatTime(totalSeconds: Int): String {
            val secs = totalSeconds.coerceAtLeast(0)
            val h = secs / 3600
            val m = (secs % 3600) / 60
            val s = secs % 60
            return if (h > 0) {
                "%d:%02d:%02d".format(h, m, s)
            } else {
                "%02d:%02d".format(m, s)
            }
        }
    }
}
