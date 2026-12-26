package com.apptrace.domain.model

import kotlinx.serialization.Serializable

/** Category of non-HTTP event recorded in AppTrace. */
@Serializable
enum class TraceEventType(val badgeLabel: String) {
    CRASH(badgeLabel = "CRASH"),
    ANR(badgeLabel = "ANR"),
    EVENT(badgeLabel = "EVENT"),
}

/** Immutable representation of a crash, ANR, or custom analytics event. */
@Serializable
data class TraceEvent(
    val id: String,
    val type: TraceEventType,
    val title: String,
    val subtitle: String = "",
    val meta: String = "",
    val timestampMillis: Long,
    val details: String? = null,
    val stackTrace: String? = null,
    val blockedMs: Long? = null,
) {
    val secondaryLabel: String
        @Suppress("DefaultLocale")
        get() = when (type) {
            TraceEventType.CRASH -> "FATAL"
            TraceEventType.ANR -> if (blockedMs != null) String.format(
                "%.1fs",
                blockedMs / 1000.0,
            ) else "BLOCK"

            TraceEventType.EVENT -> "TRACK"
        }

    fun toShareText(): String = buildString {
        appendLine(value = "[${type.badgeLabel}] $title")
        if (subtitle.isNotEmpty()) appendLine(value = subtitle)
        if (meta.isNotEmpty()) appendLine(value = "Source: $meta")
        if (blockedMs != null) appendLine(value = "Blocked: $blockedMs ms")
        if (!details.isNullOrBlank()) {
            appendLine(value = "\n--- Details ---")
            appendLine(value = details)
        }
        if (!stackTrace.isNullOrBlank()) {
            appendLine(value = "\n--- Stack Trace ---")
            appendLine(value = stackTrace)
        }
    }.trim()
}
