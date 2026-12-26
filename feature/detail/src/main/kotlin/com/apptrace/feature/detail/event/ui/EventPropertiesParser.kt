package com.apptrace.feature.detail.event.ui

/**
 * Parses Android `Bundle[{k=v, ...}]` strings (from Firebase Analytics auto-capture) or
 * simple `key=value` / `key: value` multi-line event metadata into ordered property pairs.
 * Returns an empty list if [raw] does not match a structured property format.
 */
internal fun parseEventProperties(raw: String?): List<Pair<String, String>> {
    val trimmed = raw?.trim().orEmpty()
    if (trimmed.isEmpty()) return emptyList()

    // Format 1: Android Bundle.toString() -> "Bundle[{key1=val1, key2=val2}]"
    if (trimmed.startsWith(prefix = "Bundle[{") && trimmed.endsWith(suffix = "}]")) {
        val inner = trimmed.removePrefix("Bundle[{").removeSuffix("}]").trim()
        if (inner.isEmpty()) return emptyList()
        return inner.split(", ")
            .mapNotNull { token ->
                val eqIdx = token.indexOf('=')
                if (eqIdx <= 0) return@mapNotNull null
                val key = token.substring(0, eqIdx).trim()
                val value = token.substring(eqIdx + 1).trim()
                if (key.isEmpty()) null else key to value
            }
    }

    // Format 2: Multi-line "key=value" or "key: value" (avoiding URLs or stack trace lines)
    val lines = trimmed.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
    if (lines.size < 2 && !lines.firstOrNull().orEmpty().contains('=')) return emptyList()
    val pairs = lines.mapNotNull { line ->
        if (line.startsWith(prefix = "at ") || line.contains(other = "://")) return@mapNotNull null
        val sepIdx = line.indexOf('=').takeIf { it > 0 } ?: line.indexOf(':').takeIf { it > 0 }
            ?: return@mapNotNull null
        val key = line.substring(0, sepIdx).trim()
        val value = line.substring(sepIdx + 1).trim()
        if (key.isEmpty() || key.contains(' ')) null else key to value
    }
    return if (pairs.size == lines.size && pairs.isNotEmpty()) pairs else emptyList()
}
