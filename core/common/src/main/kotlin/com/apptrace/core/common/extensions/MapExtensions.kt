package com.apptrace.core.common.extensions

import com.apptrace.core.common.constants.AppTraceConstants

/**
 * Returns a copy of this map with any keys present in [keysToRedact]
 * (matched case-insensitively) replaced with [placeholder].
 */
fun Map<String, String>.redactKeysCaseInsensitive(
    keysToRedact: Set<String>,
    placeholder: String = AppTraceConstants.REDACTED_PLACEHOLDER,
): Map<String, String> {
    if (keysToRedact.isEmpty()) return toMap()
    val lowered = keysToRedact.map { it.lowercase() }.toSet()
    return mapValues { (key, value) ->
        if (key.lowercase() in lowered) placeholder else value
    }
}
