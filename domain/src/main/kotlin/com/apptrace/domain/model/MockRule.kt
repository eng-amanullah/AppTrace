package com.apptrace.domain.model

import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.common.extensions.containsIgnoreCase
import com.apptrace.core.common.extensions.equalsIgnoreCase
import kotlinx.serialization.Serializable

/** API mock rule matched against outgoing HTTP requests. */
@Serializable
data class MockRule(
    val id: String,
    val method: String = AppTraceConstants.HTTP_METHOD_GET,
    val pathPattern: String,
    val statusCode: Int = AppTraceConstants.DEFAULT_MOCK_STATUS_CODE,
    val delayMs: Long = 0L,
    val responseBody: String = "{}",
    val responseHeaders: Map<String, String> = mapOf(
        AppTraceConstants.HEADER_CONTENT_TYPE to AppTraceConstants.MIME_JSON,
    ),
    val enabled: Boolean = true,
) {
    fun matches(requestMethod: String, requestUrl: String): Boolean {
        if (!enabled) return false
        val methodMatches = method.equalsIgnoreCase(other = AppTraceConstants.HTTP_METHOD_ANY) ||
            method.equalsIgnoreCase(other = requestMethod)
        return methodMatches && requestUrl.containsIgnoreCase(other = pathPattern)
    }
}
