package com.apptrace.core.common.extensions

import java.util.Locale

/** Truncates this string if it exceeds [maxLength] and appends a clear notice. */
fun String.truncateWithNotice(maxLength: Int): String {
    if (length <= maxLength) return this
    return take(n = maxLength) + "\n… [truncated ${length - maxLength} chars]"
}

/** Escapes single quotes for safe inclusion inside single-quoted shell/cURL strings. */
fun String.escapeSingleQuotes(): String = replace(oldValue = "'", newValue = "'\\''")

/** Returns true when this trimmed text starts with `{` or `[` (looks like JSON). */
fun String?.isJsonCandidate(): Boolean {
    if (isNullOrBlank()) return false
    val t = trim()
    return t.startsWith(prefix = "{") || t.startsWith(prefix = "[")
}

/** Converts arbitrary text into a lowercase, filesystem-safe slug. */
fun String.safeFileSlug(maxLength: Int = 40, fallback: String = "trace"): String =
    lowercase(Locale.US)
        .replace(Regex(pattern = "[^a-z0-9]+"), replacement = "_")
        .trim('_')
        .take(n = maxLength)
        .ifEmpty { fallback }

/** Case-insensitive substring check. */
fun String.containsIgnoreCase(other: String): Boolean =
    contains(other, ignoreCase = true)

/** Returns true if this string contains any of [needles] (case-insensitive). */
fun String.containsAnyIgnoreCase(vararg needles: String): Boolean =
    needles.any { contains(other = it, ignoreCase = true) }

/** Case-insensitive equality check safe for nullable strings. */
fun String?.equalsIgnoreCase(other: String?): Boolean =
    equals(other, ignoreCase = true)

/** Trims whitespace and lowercases using [Locale.US] for stable grouping/lookup keys. */
fun String.normalizeKey(): String =
    trim().lowercase(locale = Locale.US)

/** Counts non-overlapping case-insensitive literal occurrences of [query]. */
fun String.countMatchesIgnoreCase(query: String): Int {
    if (query.isBlank() || isEmpty()) return 0
    val step = query.length
    var count = 0
    var idx = indexOf(string = query, startIndex = 0, ignoreCase = true)
    while (idx >= 0) {
        count++
        idx = indexOf(string = query, startIndex = idx + step, ignoreCase = true)
    }
    return count
}
