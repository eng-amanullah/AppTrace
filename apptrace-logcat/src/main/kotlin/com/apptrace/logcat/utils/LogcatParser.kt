package com.apptrace.logcat.utils

data class LogcatEntry(
    val id: Long,
    val timestamp: String,
    val level: String,
    val tag: String,
    val message: String,
    val raw: String,
)

object LogcatParser {
    const val MAX_LINES = 500
    val LEVELS = listOf("ALL", "D", "I", "W", "E")

    private val timeRegex = Regex(
        pattern = """^(\d{2}-\d{2}\s+\d{2}:\d{2}:\d{2}\.\d{3})\s+([VDIWEAF])/([^\s(:]+)\(\s*\d+\):\s*(.*)$""",
    )

    fun parseLine(id: Long, line: String): LogcatEntry? {
        val trimmed = line.trimEnd()
        if (trimmed.isEmpty() || trimmed.startsWith(prefix = "---------")) return null
        val match = timeRegex.matchEntire(input = trimmed)
        return if (match != null) {
            LogcatEntry(
                id = id,
                timestamp = match.groupValues[1].substringAfter(delimiter = ' '),
                level = match.groupValues[2],
                tag = match.groupValues[3].trim(),
                message = match.groupValues[4],
                raw = trimmed,
            )
        } else {
            LogcatEntry(
                id = id,
                timestamp = "",
                level = "D",
                tag = "Logcat",
                message = trimmed,
                raw = trimmed,
            )
        }
    }
}
