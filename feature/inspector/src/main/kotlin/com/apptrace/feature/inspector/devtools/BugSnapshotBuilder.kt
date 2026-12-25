package com.apptrace.feature.inspector.devtools

import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.model.TraceEvent

/**
 * Builds a single shareable Markdown bug snapshot bundling device info,
 * recent network calls, recent events/crashes/ANRs, and background jobs.
 */
object BugSnapshotBuilder {
    @Volatile
    var logsProvider: () -> List<NetworkLog> = { emptyList() }

    @Volatile
    var eventsProvider: () -> List<TraceEvent> = { emptyList() }

    fun buildMarkdown(
        deviceSnapshot: DeviceEnvSnapshot,
        logs: List<NetworkLog>,
        events: List<TraceEvent>,
        jobs: List<BackgroundJobRecord> = emptyList(),
        maxItems: Int = 20,
    ): String = buildString {
        appendLine(deviceSnapshot.toReportText())
        appendLine()
        appendLine("## Recent Network Calls (${logs.take(maxItems).size} / ${logs.size})")
        if (logs.isEmpty()) {
            appendLine("- None")
        } else {
            logs.take(maxItems).forEach { log ->
                val status = log.statusCode?.toString() ?: (log.error ?: "PENDING")
                appendLine("- `${log.method}` ${log.path} → **$status** (${log.durationMs}ms)")
            }
        }
        appendLine()
        appendLine("## Recent Events / Crashes (${events.take(maxItems).size} / ${events.size})")
        if (events.isEmpty()) {
            appendLine("- None")
        } else {
            events.take(maxItems).forEach { ev ->
                appendLine("- [${ev.type}] **${ev.title}** ${ev.subtitle}")
            }
        }
        if (jobs.isNotEmpty()) {
            appendLine()
            appendLine("## Background Jobs (${jobs.take(maxItems).size})")
            jobs.take(maxItems).forEach { job ->
                val errSuffix = job.lastError?.let { " — $it" }.orEmpty()
                appendLine("- [${job.status}] ${job.name} (retries: ${job.retryCount})$errSuffix")
            }
        }
    }.trimEnd()
}
