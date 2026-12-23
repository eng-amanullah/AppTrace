package com.apptrace.core.config

import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.common.extensions.redactKeysCaseInsensitive
import com.apptrace.core.common.extensions.truncateWithNotice

/**
 * Runtime configuration for AppTrace inspection, redaction, and alert behavior.
 */
data class AppTraceConfig(
    val enabled: Boolean = true,
    val maxLogs: Int = AppTraceConstants.DEFAULT_MAX_LOGS,
    val maxBodyLength: Int = AppTraceConstants.DEFAULT_MAX_BODY_LENGTH,
    val anrThresholdMs: Long = AppTraceConstants.DEFAULT_ANR_THRESHOLD_MS,
    val vibrateOnCrashOrAnr: Boolean = true,
    val redactedHeaders: Set<String> = AppTraceConstants.DEFAULT_REDACTED_HEADERS,
    /** Optional explicit domain list; leave empty to auto-detect from captured traffic. */
    val appDomains: Set<String> = emptySet(),
    /** Persist only mock rules across restarts. */
    val persistMockRules: Boolean = true,
    /** Persist logs/events/db snapshots to internal storage so crashes & restarts keep history. */
    val persistCapturedData: Boolean = true,
    /** Auto-request POST_NOTIFICATIONS on first resumed host activity (Android 13+). */
    val autoRequestNotificationPermission: Boolean = true,
    @Deprecated(
        message = "Use appDomains for optional manual overrides, or leave empty for auto-detection.",
        replaceWith = ReplaceWith(expression = "appDomains"),
    )
    val appDomain: String = "",
) {
    /** Returns a copy of [headers] with sensitive keys masked case-insensitively. */
    fun sanitizeHeaders(headers: Map<String, String>): Map<String, String> =
        headers.redactKeysCaseInsensitive(keysToRedact = redactedHeaders)

    /** Truncates [body] cleanly if it exceeds [maxBodyLength]. */
    fun sanitizeBody(body: String?): String? =
        body?.truncateWithNotice(maxLength = maxBodyLength)
}
