package com.apptrace.feature.feed.util

import com.apptrace.domain.model.TraceEvent
import com.apptrace.domain.model.TraceEventType

/**
 * Returns the event source label (`event.meta` trimmed, or `"Other"` if blank).
 */
internal fun eventSourceLabel(event: TraceEvent): String =
    event.meta.trim().ifBlank { "Other" }

/**
 * Counts events of type [TraceEventType.EVENT] grouped by their source/holder
 * (e.g. `"Firebase Analytics"`, `"Mixpanel"`, `"Amplitude"`), preserving insertion order.
 */
internal fun eventSourceCounts(events: List<TraceEvent>): Map<String, Int> {
    val counts = linkedMapOf<String, Int>()
    events.forEach { event ->
        if (event.type == TraceEventType.EVENT) {
            val source = eventSourceLabel(event = event)
            counts[source] = (counts[source] ?: 0) + 1
        }
    }
    return counts
}

/**
 * Returns `true` only when events originate from 2 or more distinct sources/holders.
 */
internal fun hasMultipleEventSources(counts: Map<String, Int>): Boolean = counts.size > 1
