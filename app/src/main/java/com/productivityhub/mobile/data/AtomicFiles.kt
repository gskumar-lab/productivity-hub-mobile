package com.productivityhub.mobile.data

import java.io.File
import java.io.IOException

/**
 * Atomic file persistence matching CorePaths::writeFileAtomically on desktop.
 * Writes to a temp file in the same directory and atomically replaces [target].
 */
object AtomicFiles {

    fun writeAtomically(target: File, content: ByteArray) {
        val parent = target.parentFile
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw IOException("Failed to create directory: ${parent.absolutePath}")
        }
        val tmp = File.createTempFile("${target.name}.", ".tmp", parent)
        try {
            tmp.writeBytes(content)
            if (target.exists() && !target.delete()) {
                // On Android/POSIX, renameTo overwrites atomically on same filesystem;
                // only fail if both renameTo and delete+renameTo fail.
            }
            if (!tmp.renameTo(target)) {
                throw IOException("Failed to move temp file to ${target.absolutePath}")
            }
        } finally {
            if (tmp.exists()) {
                tmp.delete()
            }
        }
    }

    fun writeTextAtomically(target: File, text: String) {
        writeAtomically(target, text.toByteArray(Charsets.UTF_8))
    }

    fun readNonBlankLines(file: File): List<String> {
        if (!file.exists()) return emptyList()
        return file.readLines(Charsets.UTF_8)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    fun writeLinesAtomically(target: File, lines: List<String>) {
        val payload = if (lines.isEmpty()) {
            ""
        } else {
            lines.joinToString(separator = "\n", postfix = "\n")
        }
        writeTextAtomically(target, payload)
    }

    fun appendLine(target: File, line: String) {
        val existing = readNonBlankLines(target)
        writeLinesAtomically(target, existing + line.trim())
    }
}
