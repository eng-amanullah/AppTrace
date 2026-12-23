package com.apptrace.feature.detail.network.composable

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

@Composable
fun JsonTreeNode(
    keyName: String?,
    element: JsonElement,
    path: String,
    depth: Int,
    isLast: Boolean,
    collapsedNodes: MutableMap<String, Boolean>,
    searchQuery: String,
    palette: AppTracePalette,
) {
    val indent = (depth * 14).dp
    val trailingComma = if (isLast) "" else ","

    when (element) {
        is JsonObject -> {
            val isCollapsed = collapsedNodes[path] == true
            val count = element.size
            val summary = if (count == 1) "1 key" else "$count keys"
            val isEmpty = count == 0

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        other = if (!isEmpty) Modifier.clickable {
                            collapsedNodes[path] = !isCollapsed
                        }
                        else Modifier,
                    )
                    .padding(start = indent, top = 1.dp, bottom = 1.dp),
            ) {
                if (!isEmpty) {
                    Icon(
                        imageVector = if (isCollapsed) Icons.AutoMirrored.Rounded.KeyboardArrowRight else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = if (isCollapsed) "Expand" else "Collapse",
                        tint = palette.onSurfaceVariant,
                        modifier = Modifier.size(size = 14.dp),
                    )
                }
                Text(
                    text = buildAnnotatedString {
                        if (keyName != null) {
                            appendHighlighted(
                                text = "\"$keyName\"",
                                baseColor = palette.primary,
                                query = searchQuery,
                                palette = palette,
                                bold = true
                            )
                            append(text = ": ")
                        }
                        append(text = "{")
                        if (isEmpty) {
                            append(text = "}$trailingComma")
                        } else if (isCollapsed) {
                            append(text = " … $summary }$trailingComma")
                        }
                    },
                    fontFamily = FontFamily.Monospace,
                    fontSize = 14.sp,
                    lineHeight = 22.sp,
                    color = palette.onSurfaceVariant,
                    modifier = if (isEmpty) Modifier.padding(start = 14.dp) else Modifier,
                )
            }

            if (!isEmpty && !isCollapsed) {
                val entries = element.entries.toList()
                entries.forEachIndexed { idx, (k, v) ->
                    JsonTreeNode(
                        keyName = k,
                        element = v,
                        path = "$path.$k",
                        depth = depth + 1,
                        isLast = idx == entries.lastIndex,
                        collapsedNodes = collapsedNodes,
                        searchQuery = searchQuery,
                        palette = palette,
                    )
                }
                Text(
                    text = "}$trailingComma",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 14.sp,
                    lineHeight = 22.sp,
                    color = palette.onSurfaceVariant,
                    modifier = Modifier.padding(start = indent + 14.dp),
                )
            }
        }

        is JsonArray -> {
            val isCollapsed = collapsedNodes[path] == true
            val count = element.size
            val summary = if (count == 1) "1 item" else "$count items"
            val isEmpty = count == 0

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        other = if (!isEmpty) Modifier.clickable {
                            collapsedNodes[path] = !isCollapsed
                        }
                        else Modifier,
                    )
                    .padding(start = indent, top = 1.dp, bottom = 1.dp),
            ) {
                if (!isEmpty) {
                    Icon(
                        imageVector = if (isCollapsed) Icons.AutoMirrored.Rounded.KeyboardArrowRight else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = if (isCollapsed) "Expand" else "Collapse",
                        tint = palette.onSurfaceVariant,
                        modifier = Modifier.size(size = 14.dp),
                    )
                }
                Text(
                    text = buildAnnotatedString {
                        if (keyName != null) {
                            appendHighlighted(
                                text = "\"$keyName\"",
                                baseColor = palette.primary,
                                query = searchQuery,
                                palette = palette,
                                bold = true
                            )
                            append(text = ": ")
                        }
                        append(text = "[")
                        if (isEmpty) {
                            append(text = "]$trailingComma")
                        } else if (isCollapsed) {
                            append(text = " … $summary ]$trailingComma")
                        }
                    },
                    fontFamily = FontFamily.Monospace,
                    fontSize = 14.sp,
                    lineHeight = 22.sp,
                    color = palette.onSurfaceVariant,
                    modifier = if (isEmpty) Modifier.padding(start = 14.dp) else Modifier,
                )
            }

            if (!isEmpty && !isCollapsed) {
                element.forEachIndexed { idx, item ->
                    JsonTreeNode(
                        keyName = null,
                        element = item,
                        path = "$path[$idx]",
                        depth = depth + 1,
                        isLast = idx == element.lastIndex,
                        collapsedNodes = collapsedNodes,
                        searchQuery = searchQuery,
                        palette = palette,
                    )
                }
                Text(
                    text = "]$trailingComma",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 14.sp,
                    lineHeight = 22.sp,
                    color = palette.onSurfaceVariant,
                    modifier = Modifier.padding(start = indent + 14.dp),
                )
            }
        }

        is JsonPrimitive -> {
            val valueColor = when {
                element is JsonNull -> palette.error
                element.isString -> palette.success
                element.content == "true" || element.content == "false" -> palette.error
                else -> palette.warning
            }
            val boldVal =
                element is JsonNull || (!element.isString && (element.content == "true" || element.content == "false"))
            val valueText = if (element.isString) "\"${element.content}\"" else element.content

            SelectionContainer {
                Text(
                    text = buildAnnotatedString {
                        if (keyName != null) {
                            appendHighlighted(
                                text = "\"$keyName\"",
                                baseColor = palette.primary,
                                query = searchQuery,
                                palette = palette,
                                bold = true
                            )
                            append(text = ": ")
                        }
                        appendHighlighted(
                            text = valueText,
                            baseColor = valueColor,
                            query = searchQuery,
                            palette = palette,
                            bold = boldVal
                        )
                        append(text = trailingComma)
                    },
                    fontFamily = FontFamily.Monospace,
                    fontSize = 14.sp,
                    lineHeight = 22.sp,
                    modifier = Modifier.padding(start = indent + 14.dp, top = 1.dp, bottom = 1.dp),
                )
            }
        }
    }
}

@Preview(name = "JsonTreeNode — Light", showBackground = true, widthDp = 360)
@Composable
private fun JsonTreeNodeLightPreview() {
    val sample =
        remember { Json.parseToJsonElement(string = "{\"id\": 1, \"name\": \"AppTrace\", \"active\": true, \"tags\": [\"qa\", \"dev\"]}") }
    val collapsed = remember { mutableStateMapOf<String, Boolean>() }
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        JsonTreeNode(
            keyName = null,
            element = sample,
            path = "$",
            depth = 0,
            isLast = true,
            collapsedNodes = collapsed,
            searchQuery = "",
            palette = LocalAppTracePalette.current,
        )
    }
}

@Preview(name = "JsonTreeNode — Dark", showBackground = true, widthDp = 360)
@Composable
private fun JsonTreeNodeDarkPreview() {
    val sample =
        remember { Json.parseToJsonElement(string = "{\"id\": 1, \"status\": \"ok\", \"items\": [1, 2, 3]}") }
    val collapsed = remember { mutableStateMapOf<String, Boolean>() }
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        JsonTreeNode(
            keyName = null,
            element = sample,
            path = "$",
            depth = 0,
            isLast = true,
            collapsedNodes = collapsed,
            searchQuery = "",
            palette = LocalAppTracePalette.current,
        )
    }
}
