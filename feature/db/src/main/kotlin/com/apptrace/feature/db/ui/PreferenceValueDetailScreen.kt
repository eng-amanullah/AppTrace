package com.apptrace.feature.db.ui

import com.apptrace.core.common.extensions.containsIgnoreCase
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonScaffold
import com.apptrace.core.ui.common.CommonScrollJumpBox
import com.apptrace.core.ui.common.CommonSearchField
import com.apptrace.core.ui.components.CommonJsonShimmer
import com.apptrace.core.ui.components.rememberAsyncJsonState
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.inspector.mvi.InspectorIntent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

private sealed class PrefTreeRow {
    abstract val stableKey: String
    abstract val depth: Int
    abstract val searchText: String

    data class ContainerStart(
        override val stableKey: String,
        val path: String,
        val keyName: String?,
        val isObject: Boolean,
        val count: Int,
        val isLast: Boolean,
        val isCollapsed: Boolean,
        override val depth: Int,
    ) : PrefTreeRow() {
        override val searchText: String = keyName.orEmpty()
    }

    data class ContainerEnd(
        override val stableKey: String,
        val isObject: Boolean,
        val isLast: Boolean,
        override val depth: Int,
    ) : PrefTreeRow() {
        override val searchText: String = ""
    }

    data class Primitive(
        override val stableKey: String,
        val keyName: String?,
        val element: JsonPrimitive,
        val isLast: Boolean,
        override val depth: Int,
    ) : PrefTreeRow() {
        val formattedValue: String = if (element is JsonNull) {
            "null"
        } else if (element.isString) {
            "\"${element.content}\""
        } else {
            element.content
        }
        override val searchText: String = if (keyName != null) {
            "\"$keyName\": $formattedValue"
        } else {
            formattedValue
        }
    }
}

private fun flattenPrefJson(
    element: JsonElement,
    collapsedNodes: Map<String, Boolean>,
    keyName: String? = null,
    path: String = "$",
    depth: Int = 0,
    isLast: Boolean = true,
    out: MutableList<PrefTreeRow> = mutableListOf(),
): List<PrefTreeRow> {
    when (element) {
        is JsonObject -> {
            val isCollapsed = collapsedNodes[path] == true
            out.add(
                PrefTreeRow.ContainerStart(
                    stableKey = "${path}_start",
                    path = path,
                    keyName = keyName,
                    isObject = true,
                    count = element.size,
                    isLast = isLast,
                    isCollapsed = isCollapsed,
                    depth = depth,
                ),
            )
            if (!isCollapsed && element.isNotEmpty()) {
                val entries = element.entries.toList()
                entries.forEachIndexed { idx, (k, v) ->
                    flattenPrefJson(
                        element = v,
                        collapsedNodes = collapsedNodes,
                        keyName = k,
                        path = "$path.$k",
                        depth = depth + 1,
                        isLast = idx == entries.lastIndex,
                        out = out,
                    )
                }
                out.add(
                    PrefTreeRow.ContainerEnd(
                        stableKey = "${path}_end",
                        isObject = true,
                        isLast = isLast,
                        depth = depth,
                    ),
                )
            }
        }
        is JsonArray -> {
            val isCollapsed = collapsedNodes[path] == true
            out.add(
                PrefTreeRow.ContainerStart(
                    stableKey = "${path}_start",
                    path = path,
                    keyName = keyName,
                    isObject = false,
                    count = element.size,
                    isLast = isLast,
                    isCollapsed = isCollapsed,
                    depth = depth,
                ),
            )
            if (!isCollapsed && element.isNotEmpty()) {
                element.forEachIndexed { idx, item ->
                    flattenPrefJson(
                        element = item,
                        collapsedNodes = collapsedNodes,
                        keyName = null,
                        path = "$path[$idx]",
                        depth = depth + 1,
                        isLast = idx == element.lastIndex,
                        out = out,
                    )
                }
                out.add(
                    PrefTreeRow.ContainerEnd(
                        stableKey = "${path}_end",
                        isObject = false,
                        isLast = isLast,
                        depth = depth,
                    ),
                )
            }
        }
        is JsonPrimitive -> {
            out.add(
                PrefTreeRow.Primitive(
                    stableKey = path,
                    keyName = keyName,
                    element = element,
                    isLast = isLast,
                    depth = depth,
                ),
            )
        }
    }
    return out
}

private fun collectAllContainerPaths(
    element: JsonElement,
    path: String = "$",
    out: MutableList<String> = mutableListOf(),
): List<String> {
    when (element) {
        is JsonObject -> {
            if (element.isNotEmpty()) {
                out.add(path)
                element.forEach { (k, v) -> collectAllContainerPaths(v, "$path.$k", out) }
            }
        }
        is JsonArray -> {
            if (element.isNotEmpty()) {
                out.add(path)
                element.forEachIndexed { idx, item -> collectAllContainerPaths(item, "$path[$idx]", out) }
            }
        }
        else -> Unit
    }
    return out
}

private fun AnnotatedString.Builder.appendHighlighted(
    text: String,
    baseColor: androidx.compose.ui.graphics.Color,
    query: String,
    palette: AppTracePalette,
    bold: Boolean = false,
    isActiveMatch: Boolean = false,
) {
    val cleanQuery = query.trim()
    val baseStyle = SpanStyle(
        color = baseColor,
        fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
    )
    if (cleanQuery.isEmpty()) {
        pushStyle(baseStyle)
        append(text)
        pop()
        return
    }
    val lowerText = text.lowercase()
    val lowerQuery = cleanQuery.lowercase()
    var cursor = 0
    while (cursor < text.length) {
        val hit = lowerText.indexOf(lowerQuery, startIndex = cursor)
        if (hit < 0) {
            pushStyle(baseStyle)
            append(text.substring(cursor))
            pop()
            break
        }
        if (hit > cursor) {
            pushStyle(baseStyle)
            append(text.substring(cursor, hit))
            pop()
        }
        pushStyle(
            SpanStyle(
                color = if (isActiveMatch) palette.onPrimary else palette.onSurface,
                background = if (isActiveMatch) {
                    palette.primary
                } else {
                    palette.warning.copy(alpha = 0.35f)
                },
                fontWeight = FontWeight.Bold,
            ),
        )
        append(text.substring(hit, hit + lowerQuery.length))
        pop()
        cursor = hit + lowerQuery.length
    }
}

/**
 * Full-screen expanded tree viewer for large SharedPreferences / DataStore values,
 * with live search, match navigation, expand/collapse all, long-press selection,
 * and dual jump-to-top / jump-to-bottom scrollbar controls.
 */
@Composable
fun PreferenceValueDetailScreen(
    storeName: String,
    prefKey: String,
    prefValue: String,
    valueType: String,
    palette: AppTracePalette,
    onBack: () -> Unit,
    onIntent: (intent: InspectorIntent) -> Unit,
) {
    var searchOpen by remember { mutableStateOf(value = false) }
    var searchQuery by remember { mutableStateOf(value = "") }
    var activeMatchIndex by remember { mutableIntStateOf(value = 0) }
    var matchNavNonce by remember { mutableIntStateOf(value = 0) }
    var treeVersion by remember { mutableIntStateOf(value = 0) }
    val collapsedNodes = remember(key1 = prefKey, key2 = prefValue.length) {
        mutableStateMapOf<String, Boolean>()
    }

    val jsonState = rememberAsyncJsonState(raw = prefValue)
    val parsedJson = jsonState.parsed
    val listState = rememberLazyListState()

    val rows by produceState(
        initialValue = emptyList<PrefTreeRow>(),
        key1 = parsedJson,
        key2 = treeVersion,
    ) {
        value = if (parsedJson == null) {
            emptyList()
        } else {
            withContext(Dispatchers.Default) {
                flattenPrefJson(element = parsedJson, collapsedNodes = collapsedNodes.toMap())
            }
        }
    }

    val textLines by produceState(
        initialValue = emptyList<String>(),
        key1 = parsedJson == null && !jsonState.isLoading,
        key2 = prefValue.length,
    ) {
        value = if (parsedJson != null || jsonState.isLoading) {
            emptyList()
        } else {
            withContext(Dispatchers.Default) {
                prefValue.split('\n')
            }
        }
    }

    val cleanQuery = searchQuery.trim()
    val matchedIndices = remember(cleanQuery, rows, textLines, parsedJson != null) {
        if (cleanQuery.isEmpty()) {
            emptyList()
        } else if (parsedJson != null) {
            rows.indices.filter { idx ->
                rows[idx].searchText.containsIgnoreCase(other = cleanQuery)
            }
        } else {
            textLines.indices.filter { idx ->
                textLines[idx].containsIgnoreCase(other = cleanQuery)
            }
        }
    }

    LaunchedEffect(key1 = cleanQuery, key2 = matchedIndices.size) {
        activeMatchIndex = 0
    }

    val activeTargetIndex = matchedIndices.getOrNull(activeMatchIndex) ?: -1
    LaunchedEffect(
        activeTargetIndex,
        activeMatchIndex,
        cleanQuery,
        matchNavNonce,
    ) {
        if (cleanQuery.isNotEmpty() && activeTargetIndex >= 0) {
            if (matchNavNonce > 0) {
                listState.animateScrollToItem(index = activeTargetIndex, scrollOffset = -80)
            } else {
                listState.scrollToItem(index = activeTargetIndex, scrollOffset = -80)
            }
        }
    }

    CommonScaffold(
        title = prefKey,
        subtitle = if (parsedJson != null) {
            stringResource(id = R.string.apptrace_db_pref_json_meta, valueType, prefValue.length)
        } else {
            stringResource(id = R.string.apptrace_db_pref_meta, valueType, prefValue.length)
        },
        palette = palette,
        onBackClick = onBack,
        actions = {
            if (parsedJson != null) {
                val allCollapsed = collapsedNodes.isNotEmpty() && collapsedNodes.values.any { it }
                IconButton(
                    onClick = {
                        if (allCollapsed) {
                            collapsedNodes.clear()
                        } else {
                            collectAllContainerPaths(parsedJson).forEach { path ->
                                collapsedNodes[path] = true
                            }
                        }
                        treeVersion++
                    },
                ) {
                    Icon(
                        imageVector = if (allCollapsed) Icons.Rounded.UnfoldMore else Icons.Rounded.UnfoldLess,
                        contentDescription = stringResource(
                            id = if (allCollapsed) R.string.apptrace_studio_expand else R.string.apptrace_studio_collapse,
                        ),
                        tint = if (palette.isDark) palette.onSurface else palette.onPrimary,
                    )
                }
            }
            IconButton(
                onClick = {
                    searchOpen = !searchOpen
                    if (!searchOpen) searchQuery = ""
                },
            ) {
                Icon(
                    imageVector = if (searchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                    contentDescription = stringResource(id = R.string.apptrace_action_search),
                    tint = if (palette.isDark) palette.onSurface else palette.onPrimary,
                )
            }
            IconButton(
                onClick = {
                    onIntent(
                        InspectorIntent.CopyText(
                            label = "$storeName · $prefKey",
                            text = prefValue,
                        ),
                    )
                },
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = stringResource(id = R.string.apptrace_action_copy),
                    tint = if (palette.isDark) palette.onSurface else palette.onPrimary,
                )
            }
        },
        headerBottomContent = {
            AnimatedVisibility(visible = searchOpen) {
                DisableSelection {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(color = palette.surface)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        CommonSearchField(
                            value = searchQuery,
                            placeholder = stringResource(id = R.string.apptrace_db_pref_search_hint),
                            palette = palette,
                            onValueChange = { searchQuery = it },
                            modifier = Modifier.weight(weight = 1f),
                        )
                        if (cleanQuery.isNotEmpty()) {
                            Text(
                                text = if (matchedIndices.isEmpty()) {
                                    "0/0"
                                } else {
                                    "${activeMatchIndex + 1}/${matchedIndices.size}"
                                },
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                color = palette.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                            IconButton(
                                enabled = matchedIndices.isNotEmpty(),
                                onClick = {
                                    if (matchedIndices.isNotEmpty()) {
                                        activeMatchIndex = if (activeMatchIndex <= 0) {
                                            matchedIndices.lastIndex
                                        } else {
                                            activeMatchIndex - 1
                                        }
                                        matchNavNonce++
                                    }
                                },
                                modifier = Modifier.size(size = 32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowUp,
                                    contentDescription = "Previous match",
                                    tint = palette.primary,
                                )
                            }
                            IconButton(
                                enabled = matchedIndices.isNotEmpty(),
                                onClick = {
                                    if (matchedIndices.isNotEmpty()) {
                                        activeMatchIndex = (activeMatchIndex + 1) % matchedIndices.size
                                        matchNavNonce++
                                    }
                                },
                                modifier = Modifier.size(size = 32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Next match",
                                    tint = palette.primary,
                                )
                            }
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(color = palette.surface)
                .padding(paddingValues = innerPadding),
        ) {
            HorizontalDivider(
                thickness = 1.dp,
                color = palette.outlineVariant.copy(alpha = 0.6f),
            )
            if (jsonState.isLoading) {
                Box(modifier = Modifier.fillMaxSize().padding(all = 16.dp)) {
                    CommonJsonShimmer(palette = palette, lineCount = 10)
                }
            } else {
                CommonScrollJumpBox(
                    listState = listState,
                    palette = palette,
                    modifier = Modifier.weight(weight = 1f),
                ) {
                    SelectionContainer(modifier = Modifier.fillMaxSize()) {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(vertical = 8.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            if (parsedJson != null) {
                                itemsIndexed(
                                    items = rows,
                                    key = { _, row -> row.stableKey },
                                ) { idx, row ->
                                    val indent = (row.depth * 14).dp
                                    val isActiveMatchRow = idx == activeTargetIndex
                                    when (row) {
                                        is PrefTreeRow.ContainerStart -> {
                                            val isEmpty = row.count == 0
                                            val openBrace = if (row.isObject) "{" else "["
                                            val closeBrace = if (row.isObject) "}" else "]"
                                            val comma = if (row.isLast) "" else ","
                                            val summary = if (row.isObject) {
                                                "${row.count} keys"
                                            } else {
                                                "${row.count} items"
                                            }
                                            val text = remember(row, searchQuery, palette, isActiveMatchRow) {
                                                buildAnnotatedString {
                                                    if (row.keyName != null) {
                                                        appendHighlighted(
                                                            text = "\"${row.keyName}\"",
                                                            baseColor = palette.primary,
                                                            query = searchQuery,
                                                            palette = palette,
                                                            bold = true,
                                                            isActiveMatch = isActiveMatchRow,
                                                        )
                                                        append(": ")
                                                    }
                                                    append(openBrace)
                                                    if (isEmpty) {
                                                        append("$closeBrace$comma")
                                                    } else if (row.isCollapsed) {
                                                        append(" … $summary $closeBrace$comma")
                                                    }
                                                }
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .then(
                                                        other = if (!isEmpty) {
                                                            Modifier.clickable {
                                                                collapsedNodes[row.path] = !row.isCollapsed
                                                                treeVersion++
                                                            }
                                                        } else {
                                                            Modifier
                                                        },
                                                    )
                                                    .padding(
                                                        start = 16.dp + indent,
                                                        end = 16.dp,
                                                        top = 1.dp,
                                                        bottom = 1.dp,
                                                    ),
                                            ) {
                                                if (!isEmpty) {
                                                    Icon(
                                                        imageVector = if (row.isCollapsed) {
                                                            Icons.AutoMirrored.Rounded.KeyboardArrowRight
                                                        } else {
                                                            Icons.Rounded.KeyboardArrowDown
                                                        },
                                                        contentDescription = null,
                                                        tint = palette.onSurfaceVariant,
                                                        modifier = Modifier.size(size = 14.dp),
                                                    )
                                                }
                                                Text(
                                                    text = text,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 13.sp,
                                                    lineHeight = 20.sp,
                                                    color = palette.onSurfaceVariant,
                                                    modifier = if (isEmpty) Modifier.padding(start = 14.dp) else Modifier,
                                                )
                                            }
                                        }
                                        is PrefTreeRow.ContainerEnd -> {
                                            val closeBrace = if (row.isObject) "}" else "]"
                                            val comma = if (row.isLast) "" else ","
                                            Text(
                                                text = "$closeBrace$comma",
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 13.sp,
                                                lineHeight = 20.sp,
                                                color = palette.onSurfaceVariant,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 16.dp + indent + 14.dp, end = 16.dp),
                                            )
                                        }
                                        is PrefTreeRow.Primitive -> {
                                            val comma = if (row.isLast) "" else ","
                                            val valColor = when {
                                                row.element is JsonNull -> palette.error
                                                row.element.isString -> palette.success
                                                row.element.content == "true" || row.element.content == "false" -> palette.error
                                                else -> palette.warning
                                            }
                                            val text = remember(row, searchQuery, palette, isActiveMatchRow) {
                                                buildAnnotatedString {
                                                    if (row.keyName != null) {
                                                        appendHighlighted(
                                                            text = "\"${row.keyName}\"",
                                                            baseColor = palette.primary,
                                                            query = searchQuery,
                                                            palette = palette,
                                                            bold = true,
                                                            isActiveMatch = isActiveMatchRow,
                                                        )
                                                        append(": ")
                                                    }
                                                    appendHighlighted(
                                                        text = row.formattedValue,
                                                        baseColor = valColor,
                                                        query = searchQuery,
                                                        palette = palette,
                                                        bold = row.element is JsonNull,
                                                        isActiveMatch = isActiveMatchRow,
                                                    )
                                                    append(comma)
                                                }
                                            }
                                            Text(
                                                text = text,
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 13.sp,
                                                lineHeight = 20.sp,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(
                                                        start = 16.dp + indent + 14.dp,
                                                        end = 16.dp,
                                                        top = 1.dp,
                                                        bottom = 1.dp,
                                                    ),
                                            )
                                        }
                                    }
                                }
                            } else {
                                itemsIndexed(items = textLines) { idx, line ->
                                    val isActiveMatchRow = idx == activeTargetIndex
                                    val text = remember(line, searchQuery, palette, isActiveMatchRow) {
                                        buildAnnotatedString {
                                            appendHighlighted(
                                                text = line.ifEmpty { " " },
                                                baseColor = palette.onSurface,
                                                query = searchQuery,
                                                palette = palette,
                                                isActiveMatch = isActiveMatchRow,
                                            )
                                        }
                                    }
                                    Text(
                                        text = text,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 13.sp,
                                        lineHeight = 20.sp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 1.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "PreferenceValueDetail — Light", showBackground = true, widthDp = 390, heightDp = 760)
@Composable
private fun PreferenceValueDetailLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        PreferenceValueDetailScreen(
            storeName = "app_prefs.xml",
            prefKey = "cached_profile",
            prefValue = """{"user":{"id":"BD2000","name":"Aman","roles":["admin","qa"]},"enabled":true,"version":3}""",
            valueType = "String",
            palette = LocalAppTracePalette.current,
            onBack = {},
            onIntent = {},
        )
    }
}
