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
    const val DEFAULT_LOG_RETENTION_MINUTES = 1_440
    const val DEFAULT_MOCK_STATUS_CODE = 200
    const val LARGE_JSON_PRETTY_PRINT_LIMIT_CHARS = 50_000
    const val REDACTED_PLACEHOLDER = "••••••"

    const val HTTP_SCHEME_PREFIX = "http://"
    const val HTTPS_SCHEME_PREFIX = "https://"

    const val HEADER_CONTENT_TYPE = "content-type"
    const val MIME_JSON = "application/json"
    const val MIME_MARKDOWN = "text/markdown"
    const val HTTP_METHOD_GET = "GET"
    const val HTTP_METHOD_ANY = "ANY"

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
