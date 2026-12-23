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
    if (query.isNotBlank()) {
        val highlightBg = palette.warning.copy(alpha = 0.35f)

        Regex(
            pattern = Regex.escape(literal = query),
            options = setOf(element = RegexOption.IGNORE_CASE)
        ).findAll(input = text).forEach { match ->
            addStyle(
                style = SpanStyle(background = highlightBg, color = Color.Black),
                start = start + match.range.first,
                end = start + match.range.last + 1,
            )
        }
    }
}

internal fun collectContainerPaths(element: JsonElement, path: String, out: MutableList<String>) {
    when (element) {
        is JsonObject -> {
            if (element.isNotEmpty()) {
                out.add(path)
                element.forEach { (k, v) ->
                    collectContainerPaths(
                        element = v,
                        path = "$path.$k",
                        out = out
                    )
                }
            }
        }

        is JsonArray -> {
            if (element.isNotEmpty()) {
                out.add(path)
                element.forEachIndexed { i, v ->
                    collectContainerPaths(
                        element = v,
                        path = "$path[$i]",
                        out = out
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
            string = trimmed
        )
    }.getOrNull()
}

internal val prettyJsonFormatter = Json { prettyPrint = true }

internal fun highlightSearch(
    text: String,
    query: String,
    palette: AppTracePalette
): AnnotatedString {
    if (query.isBlank()) return AnnotatedString(text = text)

    val highlightBg = palette.warning.copy(alpha = 0.35f)

    return buildAnnotatedString {
        append(text = text)
        Regex(
            pattern = Regex.escape(literal = query),
            options = setOf(element = RegexOption.IGNORE_CASE)
        ).findAll(input = text).forEach { match ->
            addStyle(
                style = SpanStyle(background = highlightBg, color = Color.Black),
                start = match.range.first,
                end = match.range.last + 1
            )
        }
    }
}

