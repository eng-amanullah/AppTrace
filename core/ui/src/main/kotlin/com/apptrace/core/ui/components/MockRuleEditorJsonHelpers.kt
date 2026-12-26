package com.apptrace.core.ui.components

import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.common.extensions.equalsIgnoreCase
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener

internal fun prettyJsonOrSelf(raw: String): String {
    if (raw.length > AppTraceConstants.LARGE_JSON_PRETTY_PRINT_LIMIT_CHARS) return raw
    val candidate = raw.trim()
    return runCatching {
        when {
            candidate.startsWith(prefix = "{") -> JSONObject(candidate).toString(2)
            candidate.startsWith(prefix = "[") -> JSONArray(candidate).toString(2)
            else -> null
        }
    }.getOrNull() ?: raw
}

/** Multi-character insertions are treated as pastes and pretty-printed when they are valid JSON. */
internal fun formatOnPaste(previous: String, updated: String): String =
    if (updated.length - previous.length > 1) prettyJsonOrSelf(raw = updated) else updated

internal fun parseModelPayload(raw: String): Any {
    val candidate = normalizePayloadForMock(raw = raw).trim()
    if (candidate.isEmpty()) return JSONObject()
    return when {
        candidate.startsWith(prefix = "{") && candidate.endsWith(suffix = "}") -> {
            runCatching { JSONObject(candidate) }.getOrElse { candidate }
        }

        candidate.startsWith(prefix = "[") && candidate.endsWith(suffix = "]") -> {
            runCatching { JSONArray(candidate) }.getOrElse { candidate }
        }

        else -> candidate
    }
}

internal fun normalizePayloadForMock(raw: String): String {
    val candidate = raw.trim()
    if (candidate.isEmpty()) {
        return JSONObject().toString(2)
    }
    val parsedDirect = runCatching {
        JSONTokener(candidate).nextValue()
    }.getOrNull()
    if (parsedDirect is JSONObject) return parsedDirect.toString(2)
    if (parsedDirect is JSONArray) return parsedDirect.toString(2)

    val repaired = repairCommonJsonIssues(raw = candidate)
    val parsedRepaired = runCatching {
        JSONTokener(repaired).nextValue()
    }.getOrNull()
    if (parsedRepaired is JSONObject) return parsedRepaired.toString(2)
    if (parsedRepaired is JSONArray) return parsedRepaired.toString(2)

    if (candidate.startsWith(prefix = "{") || candidate.startsWith(prefix = "[")) {
        return JSONObject()
            .put("success", false)
            .put("message", "Invalid JSON input was auto-wrapped")
            .put("raw", candidate)
            .toString(2)
    }

    return candidate
}

internal fun repairCommonJsonIssues(raw: String): String {
    val noBom = raw.removePrefix(prefix = "\uFEFF")
    val normalizedQuotes = noBom
        .replace(oldChar = '“', newChar = '"')
        .replace(oldChar = '”', newChar = '"')
        .replace(oldChar = '‘', newChar = '\'')
        .replace(oldChar = '’', newChar = '\'')
    val noTrailingCommas = Regex(pattern = ",\\s*([}\\]])").replace(
        input = normalizedQuotes,
        replacement = "\$1",
    )
    val quotedKeys = Regex(pattern = "([\\{,]\\s*)([A-Za-z_][A-Za-z0-9_\\-]*)(\\s*:)").replace(
        input = noTrailingCommas,
        replacement = "\$1\"\$2\"\$3",
    )
    return Regex(pattern = "'([^'\\\\]*(?:\\\\.[^'\\\\]*)*)'").replace(
        input = quotedKeys,
        replacement = "\"$1\"",
    )
}

internal fun buildMockSuccessBody(payload: Any, message: String): String {
    val root = JSONObject()
    root.put("success", true)
    root.put("message", message)
    root.put("data", payload)
    return root.toString(2)
}

internal fun buildMockFailedBody(payload: Any, message: String): String {
    val root = JSONObject()
    root.put("success", false)
    root.put("message", message)
    root.put(
        "error",
        JSONObject()
            .put("code", "VALIDATION_FAILED")
            .put("details", payload),
    )
    return root.toString(2)
}

internal fun buildMockErrorBody(payload: Any, message: String): String {
    val root = JSONObject()
    root.put("success", false)
    root.put("message", message)
    root.put(
        "error",
        JSONObject()
            .put("code", "INTERNAL_SERVER_ERROR")
            .put("details", payload),
    )
    return root.toString(2)
}

internal fun ensureJsonContentType(headers: MutableList<MockRuleHeaderInput>) {
    val index = headers.indexOfFirst { item ->
        item.key.trim().equalsIgnoreCase(AppTraceConstants.HEADER_CONTENT_TYPE)
    }
    if (index >= 0) {
        headers[index] = headers[index].copy(value = AppTraceConstants.MIME_JSON)
    } else {
        headers.add(
            MockRuleHeaderInput(
                key = AppTraceConstants.HEADER_CONTENT_TYPE,
                value = AppTraceConstants.MIME_JSON,
            ),
        )
    }
}
