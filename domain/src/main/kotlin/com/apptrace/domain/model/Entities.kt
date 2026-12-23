package com.apptrace.domain.model

import com.apptrace.core.common.extensions.containsIgnoreCase
import com.apptrace.core.common.extensions.equalsIgnoreCase
import com.apptrace.core.format.CurlFormatter
import com.apptrace.core.language.AppTraceLanguage
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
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
) {
    val host: String
        get() = runCatching { URI(url).host.orEmpty() }.getOrDefault("")

    val isHttps: Boolean
        get() = url.startsWith("https://", ignoreCase = true)

    val totalSizeBytes: Long
        get() = requestSizeBytes + responseSizeBytes

    val path: String
        get() = runCatching {
            val u = URI(url)
            val p = u.rawPath.ifEmpty { "/" }
            if (u.rawQuery.isNullOrEmpty()) p else "$p?${u.rawQuery}"
        }.getOrDefault(url)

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
        appendLine("$method $url")
        appendLine("Status: ${statusCode ?: if (error != null) "ERR" else "PENDING"} ${statusMessage.orEmpty()}".trim())
        if (durationMs != null) appendLine("Duration: ${durationMs} ms")
        if (isMocked) appendLine("Mocked: true")
        if (requestHeaders.isNotEmpty()) {
            appendLine("\n--- Request Headers ---")
            requestHeaders.forEach { (k, v) -> appendLine("$k: $v") }
        }
        if (!requestBody.isNullOrBlank()) {
            appendLine("\n--- Request Body ---")
            appendLine(requestBody)
        }
        if (responseHeaders.isNotEmpty()) {
            appendLine("\n--- Response Headers ---")
            responseHeaders.forEach { (k, v) -> appendLine("$k: $v") }
        }
        if (!responseBody.isNullOrBlank()) {
            appendLine("\n--- Response Body ---")
            appendLine(responseBody)
        }
        if (!error.isNullOrBlank()) {
            appendLine("\n--- Error ---")
            appendLine(error)
        }
    }.trim()
}

/** Category of non-HTTP event recorded in AppTrace. */
@Serializable
enum class TraceEventType(val badgeLabel: String) {
    CRASH("CRASH"),
    ANR("ANR"),
    EVENT("EVENT"),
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
        get() = when (type) {
            TraceEventType.CRASH -> "FATAL"
            TraceEventType.ANR -> if (blockedMs != null) String.format("%.1fs", blockedMs / 1000.0) else "BLOCK"
            TraceEventType.EVENT -> "TRACK"
        }

    fun toShareText(): String = buildString {
        appendLine("[${type.badgeLabel}] $title")
        if (subtitle.isNotEmpty()) appendLine(subtitle)
        if (meta.isNotEmpty()) appendLine("Source: $meta")
        if (blockedMs != null) appendLine("Blocked: ${blockedMs} ms")
        if (!details.isNullOrBlank()) {
            appendLine("\n--- Details ---")
            appendLine(details)
        }
        if (!stackTrace.isNullOrBlank()) {
            appendLine("\n--- Stack Trace ---")
            appendLine(stackTrace)
        }
    }.trim()
}

/** API mock rule matched against outgoing HTTP requests. */
@Serializable
data class MockRule(
    val id: String,
    val method: String = "GET",
    val pathPattern: String,
    val statusCode: Int = 200,
    val delayMs: Long = 0L,
    val responseBody: String = "{}",
    val responseHeaders: Map<String, String> = mapOf("content-type" to "application/json"),
    val enabled: Boolean = true,
) {
    fun matches(requestMethod: String, requestUrl: String): Boolean {
        if (!enabled) return false
        val methodMatches = method.equalsIgnoreCase("ANY") ||
            method.equalsIgnoreCase(requestMethod)
        return methodMatches && requestUrl.containsIgnoreCase(pathPattern)
    }
}

/** Kind of local storage backing a [DbTable] snapshot across Android, iOS, and Web. */
@Serializable
enum class DbStoreType(val label: String) {
    SQLITE("SQLite"),
    ROOM("Room"),
    DRIFT("Drift"),
    SHARED_PREFS("Prefs"),
    DATA_STORE("DataStore"),
    HIVE("Hive"),
    ISAR("Isar"),
    OBJECT_BOX("ObjectBox"),
    SECURE_STORAGE("Secure"),
    USER_DEFAULTS("UserDefaults"),
    CORE_DATA("CoreData"),
    KEYCHAIN("Keychain"),
    LOCAL_STORAGE("localStorage"),
    SESSION_STORAGE("sessionStorage"),
    INDEXED_DB("IndexedDB"),
    COOKIES("Cookies"),
    CACHE_STORAGE("Cache"),
    CUSTOM("Custom"),
}

/** Immutable snapshot of a local DB table or key-value store. */
@Serializable
data class DbTable(
    val name: String,
    val type: DbStoreType,
    val columns: List<String> = emptyList(),
    val rows: List<Map<String, String?>> = emptyList(),
    val updatedAtMillis: Long,
    val sensitive: Boolean = false,
) {
    val rowCount: Int get() = rows.size

    val effectiveColumns: List<String>
        get() = columns.ifEmpty {
            rows.flatMap { it.keys }.distinct()
        }

    fun toPrettyJson(): String = prettyJson.encodeToString(this)

    companion object {
        private val prettyJson = Json { prettyPrint = true }
    }
}

@Serializable
enum class BubbleDockPosition(val label: String) {
    BOTTOM_RIGHT("Bottom Right"),
    BOTTOM_LEFT("Bottom Left"),
    RIGHT_EDGE("Right Edge"),
}

@Serializable
enum class AppTraceThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
}

@Serializable
enum class FloatingMode(val label: String) {
    IN_APP_OVERLAY("In-App Card"),
    SYSTEM_BUBBLE("OS Bubble"),
}

@Serializable
enum class BubbleSize(val label: String, val heightDp: Int) {
    SMALL("Small", 480),
    MEDIUM("Medium", 600),
    LARGE("Large", 760),
}

@Serializable
enum class BubbleViewMode(val label: String) {
    COMPACT("Compact"),
    FULL("Full"),
}

/** Persistent UI settings for the AppTrace Inspector Hub. */
@Serializable
data class AppTraceSettings(
    val language: AppTraceLanguage = AppTraceLanguage.ENGLISH,
    val themeMode: AppTraceThemeMode = AppTraceThemeMode.SYSTEM,
    val floatingBubbleEnabled: Boolean = false,
    val floatingMode: FloatingMode = FloatingMode.SYSTEM_BUBBLE,
    val bubbleSize: BubbleSize = BubbleSize.LARGE,
    val bubbleViewMode: BubbleViewMode = BubbleViewMode.COMPACT,
    val persistentNotificationEnabled: Boolean = true,
    val vibrateOnAlert: Boolean = true,
    val confirmBeforeClear: Boolean = true,
    val bubbleDockPosition: BubbleDockPosition = BubbleDockPosition.BOTTOM_RIGHT,
)
