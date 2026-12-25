package com.apptrace.core.common.constants

/**
 * Centralized constants shared across AppTrace modules.
 */
object AppTraceConstants {
    const val DEFAULT_MAX_LOGS = 500
    const val DEFAULT_PAGE_SIZE = 20
    const val DEFAULT_MAX_BODY_LENGTH = Int.MAX_VALUE
    const val DEFAULT_ANR_THRESHOLD_MS = 180_000L
    const val SLOW_REQUEST_THRESHOLD_MS = 1_000L
    const val REDACTED_PLACEHOLDER = "••••••"

    val HTTP_METHODS = listOf("ALL", "GET", "POST", "PUT", "PATCH", "DELETE")
    val MOCK_HTTP_METHODS = listOf("GET", "POST", "PUT", "PATCH", "DELETE", "ANY")

    val DEFAULT_REDACTED_HEADERS = setOf(
        "authorization",
        "cookie",
        "set-cookie",
        "x-api-key",
    )

    val CORRELATION_HEADER_KEYS = setOf(
        "x-request-id",
        "x-transaction-id",
        "x-trace-id",
        "x-correlation-id",
        "traceparent",
    )
}
