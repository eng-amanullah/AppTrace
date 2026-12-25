package com.apptrace.feature.detail.network.composable

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.selection.SelectionContainer
import com.apptrace.core.ui.components.CommonJsonShimmer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.common.verticalLazyScrollbar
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
            val count = element.size
            val defaultCollapsed = count > 20
            val isCollapsed = collapsedNodes[path] ?: defaultCollapsed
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
                val pageSize = 50
                var visibleCount by remember(key1 = path, key2 = count) {
                    mutableIntStateOf(value = pageSize)
                }
                val effectiveCount = visibleCount.coerceAtMost(maximumValue = count)
                val entries = remember(key1 = element, key2 = effectiveCount) {
                    element.entries.take(n = effectiveCount)
                }
                entries.forEachIndexed { idx, (k, v) ->
                    JsonTreeNode(
                        keyName = k,
                        element = v,
                        path = "$path.$k",
                        depth = depth + 1,
                        isLast = idx == count - 1,
                        collapsedNodes = collapsedNodes,
                        searchQuery = searchQuery,
                        palette = palette,
                    )
                }
                if (effectiveCount < count) {
                    Text(
                        text = "… Show more keys ($effectiveCount / $count)",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = palette.primary,
                        modifier = Modifier
                            .clickable { visibleCount += pageSize }
                            .padding(start = indent + 18.dp, top = 4.dp, bottom = 4.dp),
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
            val count = element.size
            val defaultCollapsed = count > 20
            val isCollapsed = collapsedNodes[path] ?: defaultCollapsed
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
                val pageSize = 50
                var visibleCount by remember(key1 = path, key2 = count) {
                    mutableIntStateOf(value = pageSize)
                }
                val effectiveCount = visibleCount.coerceAtMost(maximumValue = count)
                for (idx in 0 until effectiveCount) {
                    JsonTreeNode(
                        keyName = null,
                        element = element[idx],
                        path = "$path[$idx]",
                        depth = depth + 1,
                        isLast = idx == count - 1,
                        collapsedNodes = collapsedNodes,
                        searchQuery = searchQuery,
                        palette = palette,
                    )
                }
                if (effectiveCount < count) {
                    Text(
                        text = "… Show more items ($effectiveCount / $count)",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = palette.primary,
                        modifier = Modifier
                            .clickable { visibleCount += pageSize }
                            .padding(start = indent + 18.dp, top = 4.dp, bottom = 4.dp),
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

private const val TREE_PAGE_SIZE = 50

private sealed class JsonTreeRow(val stableKey: String, val depth: Int, val contentType: Int) {
    class ContainerStart(
        val path: String,
        val keyName: String?,
        val isObject: Boolean,
        val count: Int,
        val isCollapsed: Boolean,
        val isLast: Boolean,
        depth: Int,
    ) : JsonTreeRow(stableKey = "s:$path", depth = depth, contentType = 0)

    class ContainerEnd(
        val path: String,
        val isObject: Boolean,
        val isLast: Boolean,
        depth: Int,
    ) : JsonTreeRow(stableKey = "e:$path", depth = depth, contentType = 1)

    class Primitive(
        val path: String,
        val keyName: String?,
        val element: JsonPrimitive,
        val isLast: Boolean,
        depth: Int,
    ) : JsonTreeRow(stableKey = "p:$path", depth = depth, contentType = 2)

    class ShowMore(
        val path: String,
        val shown: Int,
        val total: Int,
        val isObject: Boolean,
        depth: Int,
    ) : JsonTreeRow(stableKey = "m:$path", depth = depth, contentType = 3)
}

private fun flattenJsonTree(
    keyName: String?,
    element: JsonElement,
    path: String,
    depth: Int,
    isLast: Boolean,
    collapsedNodes: Map<String, Boolean>,
    pageLimits: Map<String, Int>,
    out: MutableList<JsonTreeRow>,
) {
    when (element) {
        is JsonObject -> {
            val count = element.size
            val isCollapsed = collapsedNodes[path] ?: false
            out.add(
                JsonTreeRow.ContainerStart(
                    path = path,
                    keyName = keyName,
                    isObject = true,
                    count = count,
                    isCollapsed = isCollapsed,
                    isLast = isLast,
                    depth = depth,
                ),
            )
            if (count > 0 && !isCollapsed) {
                val limit = (pageLimits[path] ?: TREE_PAGE_SIZE).coerceAtMost(maximumValue = count)
                var idx = 0
                for ((k, v) in element.entries) {
                    if (idx >= limit) break
                    flattenJsonTree(
                        keyName = k,
                        element = v,
                        path = "$path.$k",
                        depth = depth + 1,
                        isLast = idx == count - 1,
                        collapsedNodes = collapsedNodes,
                        pageLimits = pageLimits,
                        out = out,
                    )
                    idx++
                }
                if (limit < count) {
                    out.add(
                        JsonTreeRow.ShowMore(
                            path = path,
                            shown = limit,
                            total = count,
                            isObject = true,
                            depth = depth,
                        ),
                    )
                }
                out.add(
                    JsonTreeRow.ContainerEnd(
                        path = path,
                        isObject = true,
                        isLast = isLast,
                        depth = depth,
                    ),
                )
            }
        }

        is JsonArray -> {
            val count = element.size
            val isCollapsed = collapsedNodes[path] ?: false
            out.add(
                JsonTreeRow.ContainerStart(
                    path = path,
                    keyName = keyName,
                    isObject = false,
                    count = count,
                    isCollapsed = isCollapsed,
                    isLast = isLast,
                    depth = depth,
                ),
            )
            if (count > 0 && !isCollapsed) {
                val limit = (pageLimits[path] ?: TREE_PAGE_SIZE).coerceAtMost(maximumValue = count)
                for (idx in 0 until limit) {
                    flattenJsonTree(
                        keyName = null,
                        element = element[idx],
                        path = "$path[$idx]",
                        depth = depth + 1,
                        isLast = idx == count - 1,
                        collapsedNodes = collapsedNodes,
                        pageLimits = pageLimits,
                        out = out,
                    )
                }
                if (limit < count) {
                    out.add(
                        JsonTreeRow.ShowMore(
                            path = path,
                            shown = limit,
                            total = count,
                            isObject = false,
                            depth = depth,
                        ),
                    )
                }
                out.add(
                    JsonTreeRow.ContainerEnd(
                        path = path,
                        isObject = false,
                        isLast = isLast,
                        depth = depth,
                    ),
                )
            }
        }

        is JsonPrimitive -> {
            out.add(
                JsonTreeRow.Primitive(
                    path = path,
                    keyName = keyName,
                    element = element,
                    isLast = isLast,
                    depth = depth,
                ),
            )
        }
    }
}

/**
 * Virtualized, crash-free JSON tree viewer backed by a flat [LazyColumn].
 * Only visible rows are composed even when hundreds or thousands of items are expanded.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun JsonTreeLazyList(
    element: JsonElement,
    collapsedNodes: MutableMap<String, Boolean>,
    searchQuery: String,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
    useMaxHeightCap: Boolean = true,
    listState: LazyListState = rememberLazyListState(),
    activeMatchIndex: Int = 0,
    matchNavNonce: Int = 0,
    loadMoreTrigger: Int = 0,
    expandAllTrigger: Int = 0,
    autoPaginate: Boolean = false,
    onPaginationChange: ((shown: Int, total: Int) -> Unit)? = null,
    onMatchCountChange: ((Int) -> Unit)? = null,
    onCopyNode: ((String) -> Unit)? = null,
) {
    val pageLimits = remember(key1 = element) { mutableStateMapOf<String, Int>() }
    var treeVersion by remember(key1 = element) { mutableIntStateOf(value = 0) }
    var isFlattening by remember(key1 = element) { mutableStateOf(value = false) }
    val rows by produceState<List<JsonTreeRow>>(
        initialValue = emptyList(),
        key1 = element,
        key2 = treeVersion,
    ) {
        isFlattening = true
        val collapsedSnapshot = collapsedNodes.toMap()
        val limitsSnapshot = pageLimits.toMap()
        val computed = withContext(context = Dispatchers.Default) {
            ArrayList<JsonTreeRow>(128).also { list ->
                flattenJsonTree(
                    keyName = null,
                    element = element,
                    path = "$",
                    depth = 0,
                    isLast = true,
                    collapsedNodes = collapsedSnapshot,
                    pageLimits = limitsSnapshot,
                    out = list,
                )
            }
        }
        value = computed
        isFlattening = false
    }
    val pendingShowMore = remember(key1 = rows) {
        rows.filterIsInstance<JsonTreeRow.ShowMore>()
    }
    LaunchedEffect(key1 = pendingShowMore, key2 = rows.size, key3 = isFlattening) {
        if (isFlattening || rows.isEmpty()) return@LaunchedEffect
        if (pendingShowMore.isEmpty()) {
            onPaginationChange?.invoke(rows.size, rows.size)
        } else {
            onPaginationChange?.invoke(
                pendingShowMore.sumOf { it.shown },
                pendingShowMore.sumOf { it.total },
            )
        }
    }
    // Continuously auto-paginate in the background whenever not mid-swipe.
    LaunchedEffect(key1 = element, key2 = pendingShowMore, key3 = autoPaginate) {
        if (!autoPaginate) return@LaunchedEffect
        val next = pendingShowMore.firstOrNull() ?: return@LaunchedEffect
        kotlinx.coroutines.delay(timeMillis = 200L)
        pageLimits[next.path] = (next.shown + TREE_PAGE_SIZE).coerceAtMost(maximumValue = next.total)
        treeVersion++
    }
    LaunchedEffect(key1 = loadMoreTrigger) {
        if (loadMoreTrigger <= 0) return@LaunchedEffect
        val next = pendingShowMore.firstOrNull() ?: return@LaunchedEffect
        pageLimits[next.path] = (next.shown + TREE_PAGE_SIZE * 2).coerceAtMost(maximumValue = next.total)
        treeVersion++
    }
    LaunchedEffect(key1 = expandAllTrigger) {
        if (expandAllTrigger <= 0) return@LaunchedEffect
        if (pendingShowMore.isEmpty()) return@LaunchedEffect
        pendingShowMore.forEach { row ->
            pageLimits[row.path] = row.total
        }
        treeVersion++
    }
    val cleanQuery = searchQuery.trim()
    val matchingRowIndices = remember(key1 = rows, key2 = cleanQuery) {
        if (cleanQuery.isEmpty()) {
            emptyList()
        } else {
            val out = ArrayList<Int>(32)
            for (i in rows.indices) {
                val r = rows[i]
                val matched = when (r) {
                    is JsonTreeRow.ContainerStart ->
                        r.keyName?.contains(other = cleanQuery, ignoreCase = true) == true
                    is JsonTreeRow.Primitive ->
                        r.keyName?.contains(other = cleanQuery, ignoreCase = true) == true ||
                            r.element.content.contains(other = cleanQuery, ignoreCase = true)
                    else -> false
                }
                if (matched) out.add(i)
            }
            out
        }
    }
    LaunchedEffect(key1 = matchingRowIndices.size, key2 = cleanQuery) {
        onMatchCountChange?.invoke(matchingRowIndices.size)
    }
    val activeMatchedRowIndex = if (matchingRowIndices.isNotEmpty()) {
        matchingRowIndices[activeMatchIndex.coerceAtLeast(minimumValue = 0) % matchingRowIndices.size]
    } else {
        -1
    }
    LaunchedEffect(
        matchNavNonce,
        activeMatchedRowIndex,
        cleanQuery,
        rows.size,
    ) {
        if (cleanQuery.isNotEmpty() && activeMatchedRowIndex in rows.indices) {
            listState.scrollToItem(index = activeMatchedRowIndex, scrollOffset = -80)
        }
    }
    Box(modifier = modifier.fillMaxWidth()) {
        SelectionContainer(modifier = Modifier.fillMaxWidth()) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(other = if (useMaxHeightCap) Modifier.heightIn(max = 520.dp) else Modifier)
                    .verticalLazyScrollbar(
                        state = listState,
                        color = palette.primary,
                        alignEnd = true,
                    ),
            ) {
        items(
            items = rows,
            key = { it.stableKey },
            contentType = { it.contentType },
        ) { row ->
            val indent = (row.depth * 14).dp
            val isActiveMatchRow = activeMatchedRowIndex >= 0 &&
                rows[activeMatchedRowIndex].stableKey == row.stableKey
            when (row) {
                is JsonTreeRow.ContainerStart -> {
                    val isEmpty = row.count == 0
                    val trailingComma = if (row.isLast) "" else ","
                    val openBrace = if (row.isObject) "{" else "["
                    val closeBrace = if (row.isObject) "}" else "]"
                    val summary = if (row.isObject) {
                        if (row.count == 1) "1 key" else "${row.count} keys"
                    } else {
                        if (row.count == 1) "1 item" else "${row.count} items"
                    }
                    val startText = remember(
                        row.stableKey,
                        row.isCollapsed,
                        searchQuery,
                        palette,
                        isActiveMatchRow,
                    ) {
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
                                append(text = ": ")
                            }
                            append(text = openBrace)
                            if (isEmpty) {
                                append(text = "$closeBrace$trailingComma")
                            } else if (row.isCollapsed) {
                                append(text = " … $summary $closeBrace$trailingComma")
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
                                contentDescription = if (row.isCollapsed) "Expand" else "Collapse",
                                tint = palette.onSurfaceVariant,
                                modifier = Modifier.size(size = 14.dp),
                            )
                        }
                        Text(
                            text = startText,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 14.sp,
                            lineHeight = 22.sp,
                            color = palette.onSurfaceVariant,
                            modifier = if (isEmpty) Modifier.padding(start = 14.dp) else Modifier,
                        )
                    }
                }

                is JsonTreeRow.ContainerEnd -> {
                    val closeBrace = if (row.isObject) "}" else "]"
                    val trailingComma = if (row.isLast) "" else ","
                    Text(
                        text = "$closeBrace$trailingComma",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 14.sp,
                        lineHeight = 22.sp,
                        color = palette.onSurfaceVariant,
                        modifier = Modifier.padding(start = 16.dp + indent + 14.dp, end = 16.dp),
                    )
                }

                is JsonTreeRow.ShowMore -> {
                    val kind = if (row.isObject) "keys" else "items"
                    Text(
                        text = "… Fetching $kind… (${row.shown} / ${row.total})",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = palette.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = 16.dp + indent + 18.dp,
                                end = 16.dp,
                                top = 6.dp,
                                bottom = 6.dp,
                            ),
                    )
                }

                is JsonTreeRow.Primitive -> {
                    val trailingComma = if (row.isLast) "" else ","
                    val valueColor = when {
                        row.element is JsonNull -> palette.error
                        row.element.isString -> palette.success
                        row.element.content == "true" || row.element.content == "false" -> palette.error
                        else -> palette.warning
                    }
                    val boldVal = row.element is JsonNull ||
                        (!row.element.isString && (row.element.content == "true" || row.element.content == "false"))
                    val valueText = if (row.element.isString) "\"${row.element.content}\"" else row.element.content
                    val primitiveText = remember(
                        row.stableKey,
                        searchQuery,
                        palette,
                        isActiveMatchRow,
                    ) {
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
                                append(text = ": ")
                            }
                            appendHighlighted(
                                text = valueText,
                                baseColor = valueColor,
                                query = searchQuery,
                                palette = palette,
                                bold = boldVal,
                                isActiveMatch = isActiveMatchRow,
                            )
                            append(text = trailingComma)
                        }
                    }
                    Text(
                        text = primitiveText,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 14.sp,
                        lineHeight = 22.sp,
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
        if (isFlattening) {
            item(key = "tree_flattening_shimmer") {
                CommonJsonShimmer(
                    palette = palette,
                    lineCount = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                )
            }
        }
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
