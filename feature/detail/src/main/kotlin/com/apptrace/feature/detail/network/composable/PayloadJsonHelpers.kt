package com.apptrace.feature.detail.network.composable

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import com.apptrace.core.ui.theme.AppTracePalette
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

internal fun AnnotatedString.Builder.appendHighlighted(
    text: String,
    baseColor: Color,
    query: String,
    palette: AppTracePalette,
    bold: Boolean = false,
    isActiveMatch: Boolean = false,
) {
    val start = length

    append(text = text)

    addStyle(
        style = SpanStyle(
            color = baseColor,
            fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
        ),
        start = start,
        end = length,
    )
    val cleanQuery = query.trim()
    if (cleanQuery.isNotEmpty()) {
        val highlightBg = if (isActiveMatch) palette.primary else palette.warning.copy(alpha = 0.35f)
        val highlightFg = if (isActiveMatch) palette.onPrimary else Color.Black
        val queryLen = cleanQuery.length
        var idx = text.indexOf(string = cleanQuery, startIndex = 0, ignoreCase = true)
        var added = 0
        while (idx >= 0 && added < 200) {
            addStyle(
                style = SpanStyle(
                    background = highlightBg,
                    color = highlightFg,
                    fontWeight = if (isActiveMatch) FontWeight.SemiBold else FontWeight.Normal,
                ),
                start = start + idx,
                end = start + idx + queryLen,
            )
            added++
            idx = text.indexOf(string = cleanQuery, startIndex = idx + queryLen, ignoreCase = true)
        }
    }
}

internal fun collectContainerPaths(
    element: JsonElement,
    path: String,
    out: MutableList<String>,
    maxPaths: Int = 500,
) {
    if (out.size >= maxPaths) return
    when (element) {
        is JsonObject -> {
            if (element.isNotEmpty()) {
                out.add(path)
                for ((k, v) in element) {
                    if (out.size >= maxPaths) return
                    collectContainerPaths(
                        element = v,
                        path = "$path.$k",
                        out = out,
                        maxPaths = maxPaths,
                    )
                }
            }
        }

        is JsonArray -> {
            if (element.isNotEmpty()) {
                out.add(path)
                for (i in element.indices) {
                    if (out.size >= maxPaths) return
                    collectContainerPaths(
                        element = element[i],
                        path = "$path[$i]",
                        out = out,
                        maxPaths = maxPaths,
                    )
                }
            }
        }

        else -> Unit
    }
}

internal fun parseJsonIfValid(raw: String?): JsonElement? {
    if (raw.isNullOrBlank()) return null
    val trimmed = raw.trim()
    if (!(trimmed.startsWith(prefix = "{") || trimmed.startsWith(prefix = "["))) return null
    return runCatching {
        prettyJsonFormatter.decodeFromString(
            deserializer = JsonElement.serializer(),
            string = trimmed,
        )
    }.getOrNull()
}

internal val prettyJsonFormatter = Json { prettyPrint = true }

internal fun findAllMatchOffsets(
    text: String,
    query: String,
    maxMatches: Int = 2_000,
): IntArray {
    val cleanQuery = query.trim()
    if (cleanQuery.isEmpty() || text.isEmpty()) return IntArray(0)
    val step = cleanQuery.length
    val out = ArrayList<Int>(64)
    var idx = text.indexOf(string = cleanQuery, startIndex = 0, ignoreCase = true)
    while (idx >= 0 && out.size < maxMatches) {
        out.add(idx)
        idx = text.indexOf(string = cleanQuery, startIndex = idx + step, ignoreCase = true)
    }
    if (out.isEmpty()) {
        val compactQuery = cleanQuery.replace(Regex(pattern = "\\s*:\\s*"), replacement = ":")
        if (compactQuery != cleanQuery) {
            val compactStep = compactQuery.length
            idx = text.indexOf(string = compactQuery, startIndex = 0, ignoreCase = true)
            while (idx >= 0 && out.size < maxMatches) {
                out.add(idx)
                idx = text.indexOf(string = compactQuery, startIndex = idx + compactStep, ignoreCase = true)
            }
        }
    }
    return out.toIntArray()
}

internal fun highlightSearch(
    text: String,
    query: String,
    palette: AppTracePalette,
    activeMatchIndex: Int = -1,
    activeCharOffset: Int = -1,
): AnnotatedString {
    val cleanQuery = query.trim()
    if (cleanQuery.isEmpty()) return AnnotatedString(text = text)

    val highlightBg = palette.warning.copy(alpha = 0.35f)
    val activeBg = palette.primary
    val activeFg = palette.onPrimary
    val queryLen = cleanQuery.length

    return buildAnnotatedString {
        append(text = text)
        var idx = text.indexOf(string = cleanQuery, startIndex = 0, ignoreCase = true)
        var matchIndex = 0
        while (idx >= 0 && matchIndex < 500) {
            val isActive = if (activeCharOffset >= 0) {
                idx == activeCharOffset
            } else {
                matchIndex == activeMatchIndex
            }
            addStyle(
                style = SpanStyle(
                    background = if (isActive) activeBg else highlightBg,
                    color = if (isActive) activeFg else Color.Black,
                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                ),
                start = idx,
                end = idx + queryLen,
            )
            matchIndex++
            idx = text.indexOf(string = cleanQuery, startIndex = idx + queryLen, ignoreCase = true)
        }
    }
}

