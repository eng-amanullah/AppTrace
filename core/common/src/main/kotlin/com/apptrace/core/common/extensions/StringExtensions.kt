package com.apptrace.core.common.extensions

import java.util.Locale

/** Truncates this string if it exceeds [maxLength] and appends a clear notice. */
fun String.truncateWithNotice(maxLength: Int): String {
    if (length <= maxLength) return this
    return take(maxLength) + "\n… [truncated ${length - maxLength} chars]"
}

/** Escapes single quotes for safe inclusion inside single-quoted shell/cURL strings. */
fun String.escapeSingleQuotes(): String = replace("'", "'\\''")

/** Returns true when this trimmed text starts with `{` or `[` (looks like JSON). */
fun String?.isJsonCandidate(): Boolean {
    if (isNullOrBlank()) return false
    val t = trim()
    return t.startsWith("{") || t.startsWith("[")
}

/** Converts arbitrary text into a lowercase, filesystem-safe slug. */
fun String.safeFileSlug(maxLength: Int = 40, fallback: String = "trace"): String =
    lowercase(Locale.US)
        .replace(Regex("[^a-z0-9]+"), "_")
        .trim('_')
        .take(maxLength)
        .ifEmpty { fallback }

/** Case-insensitive substring check. */
fun String.containsIgnoreCase(other: String): Boolean =
    contains(other, ignoreCase = true)

/** Returns true if this string contains any of [needles] (case-insensitive). */
fun String.containsAnyIgnoreCase(vararg needles: String): Boolean =
    needles.any { contains(it, ignoreCase = true) }

/** Case-insensitive equality check safe for nullable strings. */
fun String?.equalsIgnoreCase(other: String?): Boolean =
    equals(other, ignoreCase = true)

/** Trims whitespace and lowercases using [Locale.US] for stable grouping/lookup keys. */
fun String.normalizeKey(): String =
    trim().lowercase(locale = Locale.US)

/** Counts non-overlapping case-insensitive literal occurrences of [query]. */
fun String.countMatchesIgnoreCase(query: String): Int {
    if (query.isBlank()) return 0
    return Regex(
        pattern = Regex.escape(literal = query),
        options = setOf(element = RegexOption.IGNORE_CASE),
    ).findAll(input = this).count()
}
