package com.apptrace.core.common.utils

import java.net.URI

/**
 * Pure Kotlin URL / query helpers shared across domain, network, and UI modules.
 */
object UrlUtils {
    fun extractHost(url: String): String =
        runCatching { URI(url).host.orEmpty() }.getOrDefault("")

    fun extractPathWithQuery(url: String): String = runCatching {
        val u = URI(url)
        val path = u.rawPath.ifEmpty { "/" }
        if (u.rawQuery.isNullOrEmpty()) path else "$path?${u.rawQuery}"
    }.getOrDefault(defaultValue = url)

    fun parseQueryParams(url: String): List<Pair<String, String>> = runCatching {
        val raw = URI(url).rawQuery ?: return emptyList()
        if (raw.isBlank()) return emptyList()
        raw.split("&").mapNotNull { pair ->
            if (pair.isBlank()) return@mapNotNull null
            val idx = pair.indexOf('=')
            if (idx < 0) pair to "" else pair.substring(0, idx) to pair.substring(startIndex = idx + 1)
        }
    }.getOrDefault(defaultValue = emptyList())

    fun isHttps(url: String): Boolean =
        url.startsWith(prefix = "https://", ignoreCase = true)

    fun stripQuery(path: String): String =
        path.substringBefore(delimiter = "?").trim()
}
