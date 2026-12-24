package com.apptrace.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** Shared pretty-printing JSON instance reused across detail, mock, and DB screens. */
val commonPrettyJsonFormatter: Json = Json { prettyPrint = true }

/** Parses [raw] into a [JsonElement] when it starts with `{` or `[` and is valid JSON. */
fun parseCommonJsonIfValid(raw: String?): JsonElement? {
    if (raw.isNullOrBlank()) return null
    val trimmed = raw.trim()
    if (!(trimmed.startsWith(prefix = "{") || trimmed.startsWith(prefix = "["))) return null
    return runCatching {
        commonPrettyJsonFormatter.decodeFromString(
            deserializer = JsonElement.serializer(),
            string = trimmed,
        )
    }.getOrNull()
}

/** Returns pretty-printed JSON if [raw] is valid JSON, or `null` otherwise. */
fun tryFormatCommonPrettyJson(raw: String?): String? {
    val parsed = parseCommonJsonIfValid(raw = raw) ?: return null
    return commonPrettyJsonFormatter.encodeToString(
        serializer = JsonElement.serializer(),
        value = parsed,
    )
}

/** Collects all collapsible object/array node paths inside [element]. */
fun collectCommonJsonContainerPaths(
    element: JsonElement,
    path: String,
    out: MutableList<String>,
) {
    when (element) {
        is JsonObject -> {
            if (element.isNotEmpty()) {
                out.add(path)
                element.forEach { (k, v) ->
                    collectCommonJsonContainerPaths(
                        element = v,
                        path = "$path.$k",
                        out = out,
                    )
                }
            }
        }
        is JsonArray -> {
            if (element.isNotEmpty()) {
                out.add(path)
                element.forEachIndexed { idx, v ->
                    collectCommonJsonContainerPaths(
                        element = v,
                        path = "$path[$idx]",
                        out = out,
                    )
                }
            }
        }
        else -> Unit
    }
}

/**
 * Shared **Tree / Raw** (or **Tree / Edit**) segmented toggle matching the Details → Response tab.
 */
@Composable
fun CommonJsonModeToggle(
    showTree: Boolean,
    palette: AppTracePalette,
    onSelectTree: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    rawLabel: String = "Raw",
    treeLabel: String = "Tree",
) {
    Row(modifier = modifier.clip(shape = RoundedCornerShape(size = 8.dp))) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 8.dp,
                bottomStart = 8.dp,
                topEnd = 0.dp,
                bottomEnd = 0.dp,
            ),
            color = if (showTree) palette.primary else palette.surface,
            border = BorderStroke(
                width = 1.dp,
                color = if (showTree) palette.primary else palette.outlineVariant,
            ),
            modifier = Modifier.clickable { onSelectTree(true) },
        ) {
            Text(
                text = treeLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (showTree) palette.onPrimary else palette.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
        Surface(
            shape = RoundedCornerShape(
                topStart = 0.dp,
                bottomStart = 0.dp,
                topEnd = 8.dp,
                bottomEnd = 8.dp,
            ),
            color = if (!showTree) palette.primary else palette.surface,
            border = BorderStroke(
                width = 1.dp,
                color = if (!showTree) palette.primary else palette.outlineVariant,
            ),
            modifier = Modifier.clickable { onSelectTree(false) },
        ) {
            Text(
                text = rawLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (!showTree) palette.onPrimary else palette.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}

/**
 * Shared collapsible JSON tree viewer used across Response, Request, and Mock screens.
 */
@Composable
fun CommonJsonTreeView(
    element: JsonElement,
    collapsedNodes: MutableMap<String, Boolean>,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(space = 4.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        CommonJsonTreeNode(
            keyName = null,
            element = element,
            path = "$",
            depth = 0,
            collapsedNodes = collapsedNodes,
            palette = palette,
        )
    }
}

@Composable
private fun CommonJsonTreeNode(
    keyName: String?,
    element: JsonElement,
    path: String,
    depth: Int,
    collapsedNodes: MutableMap<String, Boolean>,
    palette: AppTracePalette,
) {
    val indentPadding = (depth * 14).dp
    val prefix = if (keyName != null) "\"$keyName\": " else ""
    when (element) {
        is JsonObject -> {
            val isCollapsed = collapsedNodes[path] == true
            Text(
                text = "$prefix${if (isCollapsed) "{ ${element.size} keys }" else "{"}",
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.onSurface,
                modifier = Modifier
                    .padding(start = indentPadding)
                    .clickable { collapsedNodes[path] = !isCollapsed },
            )
            if (!isCollapsed) {
                element.entries.forEach { (k, v) ->
                    CommonJsonTreeNode(
                        keyName = k,
                        element = v,
                        path = "$path.$k",
                        depth = depth + 1,
                        collapsedNodes = collapsedNodes,
                        palette = palette,
                    )
                }
                Text(
                    text = "}",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    color = palette.onSurfaceVariant,
                    modifier = Modifier.padding(start = indentPadding),
                )
            }
        }
        is JsonArray -> {
            val isCollapsed = collapsedNodes[path] == true
            Text(
                text = "$prefix${if (isCollapsed) "[ ${element.size} items ]" else "["}",
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.onSurface,
                modifier = Modifier
                    .padding(start = indentPadding)
                    .clickable { collapsedNodes[path] = !isCollapsed },
            )
            if (!isCollapsed) {
                element.forEachIndexed { idx, v ->
                    CommonJsonTreeNode(
                        keyName = null,
                        element = v,
                        path = "$path[$idx]",
                        depth = depth + 1,
                        collapsedNodes = collapsedNodes,
                        palette = palette,
                    )
                }
                Text(
                    text = "]",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    color = palette.onSurfaceVariant,
                    modifier = Modifier.padding(start = indentPadding),
                )
            }
        }
        is JsonNull -> {
            Text(
                text = "${prefix}null",
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                color = palette.onSurfaceVariant,
                modifier = Modifier.padding(start = indentPadding),
            )
        }
        is JsonPrimitive -> {
            val valueColor = when {
                element.isString -> palette.success
                element.content == "true" || element.content == "false" -> palette.info
                else -> palette.warning
            }
            Text(
                text = "$prefix${element.toString()}",
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                color = valueColor,
                modifier = Modifier.padding(start = indentPadding),
            )
        }
    }
}
