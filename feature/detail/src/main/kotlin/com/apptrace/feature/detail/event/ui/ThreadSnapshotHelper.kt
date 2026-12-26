package com.apptrace.feature.detail.event.ui

import java.util.Locale

private val systemFramePrefixes = listOf(
    "at android.",
    "at androidx.",
    "at java.",
    "at javax.",
    "at dalvik.",
    "at kotlin.",
    "at kotlinx.",
    "at com.android.",
    "at sun.",
)

internal fun isAppFrame(line: String): Boolean {
    val trimmed = line.trim()
    return trimmed.startsWith(prefix = "at ") &&
        systemFramePrefixes.none { prefix -> trimmed.startsWith(prefix = prefix) }
}

internal data class ThreadSnapshot(
    val name: String,
    val id: Long,
    val priority: Int,
    val stateLabel: String,
    val topFrame: String,
    val frames: List<String>,
)

internal fun captureThreadsSnapshot(): List<ThreadSnapshot> = runCatching {
    Thread.getAllStackTraces().entries
        .map { (thread, stack) ->
            val stateLabel = when (thread.state) {
                Thread.State.BLOCKED -> "BLOCKED"
                Thread.State.RUNNABLE -> "RUNNABLE"
                Thread.State.WAITING, Thread.State.TIMED_WAITING -> "WAITING"
                Thread.State.NEW -> "NEW"
                Thread.State.TERMINATED -> "TERMINATED"
            }
            val frames = stack.take(n = 8).map { el -> "at $el" }
            ThreadSnapshot(
                name = thread.name,
                id = thread.id,
                priority = thread.priority,
                stateLabel = stateLabel,
                topFrame = stack.firstOrNull()
                    ?.let { "${it.className.substringAfterLast('.')}.${it.methodName} (${it.fileName ?: "Unknown"}:${it.lineNumber})" }
                    .orEmpty(),
                frames = frames,
            )
        }
        .sortedWith(
            compareBy<ThreadSnapshot>(
                { it.name != "main" },
                { it.stateLabel != "BLOCKED" },
                { it.stateLabel != "RUNNABLE" },
                { it.name.lowercase(locale = Locale.US) },
            ),
        )
}.getOrDefault(defaultValue = emptyList())
