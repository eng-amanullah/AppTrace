package com.apptrace.domain.model

import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.common.extensions.startsWithIgnoreCase
import com.apptrace.core.format.CurlFormatter
import kotlinx.serialization.Serializable
import java.net.URI

/** Immutable snapshot of a captured HTTP transaction. */
@Serializable
data class NetworkLog(
    val id: String,
    val method: String,
    val url: String,
    val requestTimeMillis: Long,
    val responseTimeMillis: Long? = null,
    val durationMs: Long? = null,
    val statusCode: Int? = null,
    val statusMessage: String? = null,
    val requestHeaders: Map<String, String> = emptyMap(),
    val responseHeaders: Map<String, String> = emptyMap(),
    val requestBody: String? = null,
    val responseBody: String? = null,
    val requestSizeBytes: Long = 0L,
    val responseSizeBytes: Long = 0L,
    val protocol: String? = null,
    val tlsVersion: String? = null,
    val cipherSuite: String? = null,
    val contentType: String? = null,
    val error: String? = null,
    val isMocked: Boolean = false,
    val mockRuleId: String? = null,
    val isCached: Boolean = false,
    val cachedFromMillis: Long? = null,
) {
    val host: String
        get() = runCatching { URI(url).host.orEmpty() }.getOrDefault(defaultValue = "")

    val isHttps: Boolean
        get() = url.startsWithIgnoreCase(prefix = AppTraceConstants.HTTPS_SCHEME_PREFIX)

    val totalSizeBytes: Long
        get() = requestSizeBytes + responseSizeBytes

    val path: String
        get() = runCatching {
            val u = URI(url)
            val p = u.rawPath.ifEmpty { "/" }
            if (u.rawQuery.isNullOrEmpty()) p else "$p?${u.rawQuery}"
        }.getOrDefault(defaultValue = url)

    val isSuccess: Boolean get() = error == null && statusCode != null && statusCode in 200..299
    val isClientError: Boolean get() = statusCode != null && statusCode in 400..499
    val isServerOrNetworkError: Boolean get() = error != null || (statusCode != null && statusCode >= 500)

    fun toCurl(): String = CurlFormatter.format(
        method = method,
        url = url,
        headers = requestHeaders,
        body = requestBody,
    )

    fun toShareText(): String = buildString {
        appendLine(value = "$method $url")
        appendLine(value = "Status: ${statusCode ?: if (error != null) "ERR" else "PENDING"} ${statusMessage.orEmpty()}".trim())
        if (durationMs != null) appendLine(value = "Duration: $durationMs ms")
        if (isMocked) appendLine(value = "Mocked: true")
        if (requestHeaders.isNotEmpty()) {
            appendLine(value = "\n--- Request Headers ---")
            requestHeaders.forEach { (k, v) -> appendLine(value = "$k: $v") }
        }
        if (!requestBody.isNullOrBlank()) {
            appendLine(value = "\n--- Request Body ---")
            appendLine(value = requestBody)
        }
        if (responseHeaders.isNotEmpty()) {
            appendLine(value = "\n--- Response Headers ---")
            responseHeaders.forEach { (k, v) -> appendLine(value = "$k: $v") }
        }
        if (!responseBody.isNullOrBlank()) {
            appendLine(value = "\n--- Response Body ---")
            appendLine(value = responseBody)
        }
        if (!error.isNullOrBlank()) {
            appendLine(value = "\n--- Error ---")
            appendLine(value = error)
        }
    }.trim()
}
