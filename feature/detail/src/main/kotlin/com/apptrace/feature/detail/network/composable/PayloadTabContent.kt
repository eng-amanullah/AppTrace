package com.apptrace.feature.detail.network.composable

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowDown
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import com.apptrace.core.ui.R
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.extensions.containsIgnoreCase
import com.apptrace.core.format.AppTraceFormat
import com.apptrace.core.ui.R as CoreUiR
import com.apptrace.core.ui.components.CommonJsonShimmer
import com.apptrace.core.ui.components.rememberAsyncJsonState
import com.apptrace.core.ui.common.CommonScrollJumpControls
import com.apptrace.core.ui.common.verticalLazyScrollbar
import com.apptrace.core.ui.common.verticalScrollScrollbar
import com.apptrace.core.ui.common.verticalScrollScrollbar
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.inspector.mvi.InspectorIntent
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Full-height Request / Response tab layout so the JSON card stretches down to the bottom bar
 * with `16.dp` bottom padding and only the JSON content scrolls inside the card.
 */
@Composable
fun PayloadTabScreen(
    label: String,
    headers: Map<String, String>,
    body: String?,
    error: String?,
    searchQuery: String,
    palette: AppTracePalette,
    onIntent: (InspectorIntent) -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToTab: ((Int) -> Unit)? = null,
    rawVisibleCharCount: Int = 6_000,
    onRawPaginationChange: ((shown: Int, total: Int) -> Unit)? = null,
    activeMatchIndex: Int = 0,
    matchNavNonce: Int = 0,
    onLoadingChange: ((Boolean) -> Unit)? = null,
    onTreeMatchCountChange: ((Int?) -> Unit)? = null,
    onTreePaginationChange: ((shown: Int, total: Int) -> Unit)? = null,
    treeLoadMoreTrigger: Int = 0,
    treeExpandAllTrigger: Int = 0,
    autoPaginate: Boolean = false,
    onViewModeChange: ((isTree: Boolean) -> Unit)? = null,
    isHydratingBody: Boolean = false,
) {
    val isResponse = label.equals(other = "Response", ignoreCase = true)
    Column(
        verticalArrangement = Arrangement.spacedBy(space = 12.dp),
        modifier = modifier
            .fillMaxSize()
            .padding(top = 8.dp),
    ) {
        if (!error.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(size = 8.dp),
                color = palette.errorSoft,
                border = BorderStroke(
                    width = 1.dp,
                    color = palette.error.copy(alpha = 0.45f),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(all = 12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = palette.error,
                        modifier = Modifier.size(size = 18.dp),
                    )
                    Text(
                        text = error,
                        color = palette.error,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                    )
                }
            }
        }
        val hasBody = !body.isNullOrBlank() || isHydratingBody
        MinimalHeadersSection(
            label = label,
            headers = headers,
            searchQuery = searchQuery,
            collapsible = true,
            defaultExpanded = !hasBody,
            maxExpandedHeight = if (hasBody) 240.dp else 420.dp,
            palette = palette,
            onCopySingle = { k, v ->
                onIntent(InspectorIntent.CopyText(label = k, text = v))
            },
        )
        MinimalBodySection(
            label = label,
            rawBody = body,
            searchQuery = searchQuery,
            palette = palette,
            onCopy = { text ->
                onIntent(InspectorIntent.CopyText(label = "$label Body", text = text))
            },
            onNavigateToTab = onNavigateToTab,
            rawVisibleCharCount = rawVisibleCharCount,
            onRawPaginationChange = onRawPaginationChange,
            activeMatchIndex = activeMatchIndex,
            matchNavNonce = matchNavNonce,
            onLoadingChange = onLoadingChange,
            onTreeMatchCountChange = onTreeMatchCountChange,
            onTreePaginationChange = onTreePaginationChange,
            treeLoadMoreTrigger = treeLoadMoreTrigger,
            treeExpandAllTrigger = treeExpandAllTrigger,
            autoPaginate = autoPaginate,
            onViewModeChange = onViewModeChange,
            isHydratingBody = isHydratingBody,
            fillAvailableHeight = true,
            modifier = Modifier.weight(weight = 1f),
        )
    }
}

/**
 * Minimal Request / Response tab content matching `code copy 6.html` (Request)
 * and `code copy 5.html` (Response) 1:1.
 */
fun LazyListScope.payloadTabContent(
    label: String,
    headers: Map<String, String>,
    body: String?,
    error: String?,
    searchQuery: String,
    palette: AppTracePalette,
    onIntent: (InspectorIntent) -> Unit,
    classicMode: Boolean = false,
    onNavigateToTab: ((Int) -> Unit)? = null,
    rawVisibleCharCount: Int = 6_000,
    onRawPaginationChange: ((shown: Int, total: Int) -> Unit)? = null,
    activeMatchIndex: Int = 0,
    matchNavNonce: Int = 0,
    fillAvailableHeight: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val isResponse = label.equals(other = "Response", ignoreCase = true)

    if (!error.isNullOrBlank()) {
        item(key = "${label}_error") {
            Surface(
                shape = RoundedCornerShape(size = 8.dp),
                color = palette.errorSoft,
                border = BorderStroke(
                    width = 1.dp,
                    color = palette.error.copy(alpha = 0.45f),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(all = 12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = palette.error,
                        modifier = Modifier.size(size = 18.dp),
                    )
                    Text(
                        text = error,
                        color = palette.error,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                    )
                }
            }
        }
    }

    item(key = "${label}_headers") {
        MinimalHeadersSection(
            label = label,
            headers = headers,
            searchQuery = searchQuery,
            collapsible = true,
            defaultExpanded = body.isNullOrBlank(),
            palette = palette,
            onCopySingle = { k, v ->
                onIntent(InspectorIntent.CopyText(label = k, text = v))
            },
        )
    }

    item(key = "${label}_body") {
        MinimalBodySection(
            label = label,
            rawBody = body,
            searchQuery = searchQuery,
            palette = palette,
            onCopy = { text ->
                onIntent(InspectorIntent.CopyText(label = "$label Body", text = text))
            },
            onNavigateToTab = onNavigateToTab,
            rawVisibleCharCount = rawVisibleCharCount,
            onRawPaginationChange = onRawPaginationChange,
            activeMatchIndex = activeMatchIndex,
            matchNavNonce = matchNavNonce,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MinimalHeadersSection(
    label: String,
    headers: Map<String, String>,
    searchQuery: String,
    collapsible: Boolean,
    defaultExpanded: Boolean,
    palette: AppTracePalette,
    onCopySingle: (String, String) -> Unit,
    maxExpandedHeight: Dp? = null,
) {
    var expanded by remember(key1 = label, key2 = defaultExpanded) {
        mutableStateOf(value = defaultExpanded)
    }
    val expandedKeys = remember(key1 = label) {
        mutableStateMapOf<String, Boolean>()
    }
    val filtered = remember(key1 = headers, key2 = searchQuery) {
        if (searchQuery.isBlank()) headers.entries.toList()
        else headers.entries.filter {
            it.key.containsIgnoreCase(other = searchQuery) ||
                it.value.containsIgnoreCase(other = searchQuery)
        }
    }

    val isEmptyHeaders = headers.isEmpty()

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    other = if (collapsible && !isEmptyHeaders) {
                        Modifier.clickable { expanded = !expanded }
                    } else {
                        Modifier
                    },
                )
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Text(
                text = if (collapsible) "$label Headers (${headers.size})" else "Headers (${headers.size})",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (collapsible && !isEmptyHeaders) palette.onSurface else palette.onSurfaceVariant,
            )
            if (collapsible && !isEmptyHeaders) {
                Icon(
                    imageVector = if (expanded) {
                        Icons.Rounded.KeyboardArrowUp
                    } else {
                        Icons.Rounded.KeyboardArrowDown
                    },
                    contentDescription = stringResource(
                        id = if (expanded) {
                            R.string.apptrace_payload_headers_tap_collapse
                        } else {
                            R.string.apptrace_payload_headers_tap_expand
                        },
                    ),
                    tint = palette.primary,
                    modifier = Modifier.size(size = 20.dp),
                )
            } else {
                Text(
                    text = when {
                        isEmptyHeaders && collapsible -> stringResource(id = R.string.apptrace_payload_headers_none_returned)
                        isEmptyHeaders -> stringResource(id = R.string.apptrace_payload_headers_none_attached)
                        else -> stringResource(id = R.string.apptrace_payload_headers_long_press_copy)
                    },
                    fontSize = 12.sp,
                    color = palette.onSurfaceVariant,
                )
            }
        }

        HorizontalDivider(
            thickness = 1.dp,
            color = palette.outlineVariant.copy(alpha = 0.6f),
        )

        if (isEmptyHeaders) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = palette.onSurfaceVariant,
                    modifier = Modifier.size(size = 18.dp),
                )
                Text(
                    text = stringResource(
                        id = if (collapsible) {
                            R.string.apptrace_payload_no_response_headers
                        } else {
                            R.string.apptrace_payload_no_request_headers
                        },
                    ),
                    fontSize = 12.sp,
                    color = palette.onSurfaceVariant,
                )
            }
        } else {
            AnimatedVisibility(visible = expanded) {
                if (filtered.isEmpty()) {
                    Text(
                        text = stringResource(id = R.string.apptrace_payload_no_matching_headers),
                        fontSize = 12.sp,
                        color = palette.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                } else {
                    val headerScrollState = rememberScrollState()
                    val listModifier = if (maxExpandedHeight != null) {
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = maxExpandedHeight)
                            .verticalScrollScrollbar(
                                state = headerScrollState,
                                color = palette.primary,
                            )
                            .verticalScroll(state = headerScrollState)
                    } else {
                        Modifier.fillMaxWidth()
                    }
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = listModifier) {
                    filtered.forEachIndexed { idx, (k, v) ->
                        if (idx > 0) {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = palette.outlineVariant.copy(alpha = 0.4f),
                            )
                        }
                        val isLong = v.length > 48
                        val isRowExpanded = expandedKeys[k] == true
                        if (isLong) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .combinedClickable(
                                        onClick = { expandedKeys[k] = !isRowExpanded },
                                        onLongClick = { onCopySingle(k, v) },
                                    )
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = k,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.onSurface,
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "${v.length} chars",
                                            fontSize = 12.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = palette.onSurfaceVariant,
                                        )
                                        Text(
                                            text = if (isRowExpanded) "Collapse" else "Show full",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.primary
                                        )
                                    }
                                }
                                Text(
                                    text = v,
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = palette.onSurfaceVariant,
                                    maxLines = if (isRowExpanded) Int.MAX_VALUE else 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        } else {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .combinedClickable(
                                        onClick = {},
                                        onLongClick = { onCopySingle(k, v) },
                                    )
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = k,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.onSurface,
                                    modifier = Modifier.padding(end = 12.dp),
                                )
                                Text(
                                    text = v,
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = palette.onSurfaceVariant,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(weight = 1f),
                                )
                            }
                            }
                        }
                    }
                        if (maxExpandedHeight != null) {
                            CommonScrollJumpControls(
                                scrollState = headerScrollState,
                                palette = palette,
                                modifier = Modifier
                                    .align(alignment = Alignment.CenterEnd)
                                    .padding(end = 10.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MinimalBodySection(
    label: String,
    rawBody: String?,
    searchQuery: String,
    palette: AppTracePalette,
    onCopy: (String) -> Unit,
    onNavigateToTab: ((Int) -> Unit)? = null,
    rawVisibleCharCount: Int = 6_000,
    onRawPaginationChange: ((shown: Int, total: Int) -> Unit)? = null,
    activeMatchIndex: Int = 0,
    matchNavNonce: Int = 0,
    onLoadingChange: ((Boolean) -> Unit)? = null,
    onTreeMatchCountChange: ((Int?) -> Unit)? = null,
    onTreePaginationChange: ((shown: Int, total: Int) -> Unit)? = null,
    treeLoadMoreTrigger: Int = 0,
    treeExpandAllTrigger: Int = 0,
    autoPaginate: Boolean = false,
    onViewModeChange: ((isTree: Boolean) -> Unit)? = null,
    isHydratingBody: Boolean = false,
    fillAvailableHeight: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val isResponse = label.equals(other = "Response", ignoreCase = true)
    if (isHydratingBody && rawBody.isNullOrBlank()) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
        ) {
            CommonJsonShimmer(palette = palette)
        }
        return
    }
    if (rawBody.isNullOrBlank()) {
        LaunchedEffect(key1 = label, key2 = rawBody) {
            onRawPaginationChange?.invoke(0, 0)
            onTreePaginationChange?.invoke(0, 0)
            onLoadingChange?.invoke(false)
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
        ) {
            HorizontalDivider(
                thickness = 1.dp,
                color = palette.outlineVariant,
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 48.dp, horizontal = 16.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(size = 48.dp)
                        .clip(shape = CircleShape)
                        .background(color = palette.surfaceContainer),
                ) {
                    Icon(
                        imageVector = if (isResponse) Icons.Rounded.Inbox else Icons.Rounded.DataObject,
                        contentDescription = null,
                        tint = palette.onSurfaceVariant,
                        modifier = Modifier.size(size = 24.dp),
                    )
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                    modifier = Modifier.widthIn(max = 260.dp),
                ) {
                    Text(
                        text = if (isResponse) "No Response Body" else "No Request Body",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = if (isResponse) {
                            "No payload body was returned (0 B). You can still attach a mock payload from the Mock tab."
                        } else {
                            "This request has no payload body (0 B). Check Overview for query parameters."
                        },
                        fontSize = 12.sp,
                        color = palette.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
                if (onNavigateToTab != null) {
                    val targetTab = if (isResponse) 3 else 0
                    val ctaLabel = if (isResponse) "Mock This Endpoint" else "View Overview"
                    Surface(
                        shape = RoundedCornerShape(size = 8.dp),
                        color = palette.surface,
                        border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .clip(shape = RoundedCornerShape(size = 8.dp))
                            .clickable { onNavigateToTab(targetTab) },
                    ) {
                        Text(
                            text = ctaLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.primary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
        return
    }
    val jsonState = rememberAsyncJsonState(raw = rawBody)
    LaunchedEffect(key1 = jsonState.isLoading) {
        onLoadingChange?.invoke(jsonState.isLoading)
    }
    DisposableEffect(key1 = label) {
        onDispose {
            onLoadingChange?.invoke(false)
            onTreeMatchCountChange?.invoke(null)
        }
    }
    val parsedJson = jsonState.parsed
    val prettyJson = jsonState.pretty
    val displayText = when {
        rawBody.isNullOrBlank() -> "[No body]"
        prettyJson != null -> prettyJson
        else -> rawBody
    }
    val bodyKey = rawBody?.length ?: -1
    val byteSize = remember(key1 = bodyKey) {
        rawBody?.length?.toLong() ?: 0L
    }
    val summaryMeta = remember(key1 = parsedJson, key2 = byteSize, key3 = jsonState.isLoading) {
        val sizeStr = AppTraceFormat.bytes(size = byteSize)
        when {
            jsonState.isLoading -> "$sizeStr • Parsing…"
            parsedJson is JsonObject -> "$sizeStr • ${parsedJson.size} keys"
            parsedJson is JsonArray -> "$sizeStr • ${parsedJson.size} objects"
            else -> if (byteSize > 0L) sizeStr else "Empty"
        }
    }
    val isLikelyJson = remember(key1 = bodyKey) {
        val t = rawBody?.trimStart()
        !t.isNullOrEmpty() && (t.startsWith('{') || t.startsWith('['))
    }
    var viewTree by remember(key1 = label, key2 = bodyKey) {
        mutableStateOf(value = isLikelyJson)
    }
    LaunchedEffect(key1 = viewTree, key2 = parsedJson != null) {
        onViewModeChange?.invoke(viewTree && parsedJson != null)
    }
    val collapsedNodes = remember(key1 = bodyKey) {
        mutableStateMapOf<String, Boolean>()
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(space = 10.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) {
            Column(modifier = Modifier.weight(weight = 1f)) {
                Text(
                    text = summaryMeta,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.onSurface,
                )
                if (parsedJson != null || (jsonState.isLoading && isLikelyJson)) {
                    Text(
                        text = stringResource(id = R.string.apptrace_payload_select_hint),
                        fontSize = 12.sp,
                        color = palette.onSurfaceVariant,
                    )
                }
            }

            if (!rawBody.isNullOrBlank()) {
                val copyEnabled = !jsonState.isLoading
                TextButton(
                    onClick = { onCopy(displayText) },
                    enabled = copyEnabled,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .size(size = 16.dp),
                    )
                    Text(
                        text = stringResource(id = R.string.apptrace_payload_copy_all),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        if (jsonState.isLoading) {
            LaunchedEffect(key1 = label) {
                onRawPaginationChange?.invoke(0, 0)
            }
            CommonJsonShimmer(palette = palette)
        } else if (parsedJson != null) {
            LaunchedEffect(key1 = label) {
                onRawPaginationChange?.invoke(0, 0)
                onViewModeChange?.invoke(true)
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(space = 6.dp),
                modifier = if (fillAvailableHeight) {
                    Modifier.fillMaxWidth().weight(weight = 1f)
                } else {
                    Modifier.fillMaxWidth()
                },
            ) {
                val treeListState = rememberLazyListState()
                val treeScope = rememberCoroutineScope()
                val showTreeJumpFab by remember(key1 = treeListState) {
                    derivedStateOf {
                        treeListState.canScrollForward || treeListState.canScrollBackward
                    }
                }
                val treeScrolledDown by remember(key1 = treeListState) {
                    derivedStateOf {
                        treeListState.firstVisibleItemIndex > 0 ||
                            treeListState.firstVisibleItemScrollOffset > 120
                    }
                }
                Box(
                    modifier = if (fillAvailableHeight) {
                        Modifier.fillMaxWidth().weight(weight = 1f)
                    } else {
                        Modifier.fillMaxWidth()
                    },
                ) {
                    JsonTreeLazyList(
                        element = parsedJson,
                        collapsedNodes = collapsedNodes,
                        searchQuery = searchQuery,
                        palette = palette,
                        useMaxHeightCap = !fillAvailableHeight,
                        listState = treeListState,
                        activeMatchIndex = activeMatchIndex,
                        matchNavNonce = matchNavNonce,
                        loadMoreTrigger = treeLoadMoreTrigger,
                        expandAllTrigger = treeExpandAllTrigger,
                        autoPaginate = autoPaginate,
                        onPaginationChange = onTreePaginationChange,
                        modifier = Modifier.fillMaxSize(),
                        onMatchCountChange = { count -> onTreeMatchCountChange?.invoke(count) },
                        onCopyNode = onCopy,
                    )
                    CommonScrollJumpControls(
                        listState = treeListState,
                        palette = palette,
                        modifier = Modifier
                            .align(alignment = Alignment.CenterEnd)
                            .padding(end = 10.dp),
                    )
                }
            }
        } else {
            LaunchedEffect(key1 = label, key2 = viewTree) {
                onTreeMatchCountChange?.invoke(null)
                onTreePaginationChange?.invoke(0, 0)
            }
            val isPaginated = displayText.length > rawVisibleCharCount
            val actualTotal = rawBody?.length ?: displayText.length
            LaunchedEffect(key1 = displayText.length, key2 = rawVisibleCharCount, key3 = isPaginated) {
                if (isPaginated && displayText.isNotEmpty()) {
                    val actualShown = ((rawVisibleCharCount.toDouble() / displayText.length) * actualTotal)
                        .toInt()
                        .coerceIn(minimumValue = 0, maximumValue = actualTotal)
                    onRawPaginationChange?.invoke(actualShown, actualTotal)
                } else {
                    onRawPaginationChange?.invoke(0, 0)
                }
            }
            val visibleText = remember(key1 = displayText.length, key2 = rawVisibleCharCount, key3 = isPaginated) {
                if (isPaginated) {
                    displayText.substring(startIndex = 0, endIndex = rawVisibleCharCount)
                } else {
                    displayText
                }
            }
            val rawChunks by produceState(
                initialValue = emptyList<Pair<Int, String>>(),
                key1 = visibleText,
            ) {
                value = if (visibleText.length <= 600) {
                    listOf(0 to visibleText)
                } else {
                    withContext(context = Dispatchers.Default) {
                        val out = ArrayList<Pair<Int, String>>(visibleText.length / 450 + 1)
                        var start = 0
                        val len = visibleText.length
                        while (start < len) {
                            val targetEnd = (start + 450).coerceAtMost(maximumValue = len)
                            val end = if (targetEnd < len) {
                                val nl = visibleText.indexOf(char = '\n', startIndex = targetEnd)
                                if (nl in targetEnd..(targetEnd + 160)) nl + 1 else targetEnd
                            } else {
                                len
                            }
                            out.add(start to visibleText.substring(startIndex = start, endIndex = end))
                            start = end
                        }
                        out
                    }
                }
            }
            val rawListState = rememberLazyListState()
            val matchOffsets by produceState(
                initialValue = IntArray(0),
                key1 = visibleText,
                key2 = searchQuery,
            ) {
                if (searchQuery.isBlank()) {
                    value = IntArray(0)
                    return@produceState
                }
                value = if (visibleText.length <= 24_000) {
                    findAllMatchOffsets(text = visibleText, query = searchQuery)
                } else {
                    withContext(context = Dispatchers.Default) {
                        findAllMatchOffsets(text = visibleText, query = searchQuery)
                    }
                }
            }
            val activeGlobalOffset = remember(key1 = matchOffsets, key2 = activeMatchIndex) {
                if (matchOffsets.isNotEmpty() && activeMatchIndex in matchOffsets.indices) {
                    matchOffsets[activeMatchIndex]
                } else {
                    -1
                }
            }
            LaunchedEffect(
                matchNavNonce,
                activeGlobalOffset,
                rawChunks,
                searchQuery,
            ) {
                if (searchQuery.isBlank() || activeGlobalOffset < 0 || rawChunks.isEmpty()) {
                    return@LaunchedEffect
                }
                var lo = 0
                var hi = rawChunks.lastIndex
                var chunkIdx = -1
                while (lo <= hi) {
                    val mid = (lo + hi) ushr 1
                    val (start, text) = rawChunks[mid]
                    when {
                        activeGlobalOffset < start -> hi = mid - 1
                        activeGlobalOffset >= start + text.length -> lo = mid + 1
                        else -> {
                            chunkIdx = mid
                            break
                        }
                    }
                }
                if (chunkIdx in rawChunks.indices) {
                    rawListState.scrollToItem(index = chunkIdx)
                }
            }
            val rawScope = rememberCoroutineScope()
            val showRawJumpFab by remember(key1 = rawListState) {
                derivedStateOf {
                    rawListState.canScrollForward || rawListState.canScrollBackward
                }
            }
            val rawScrolledDown by remember(key1 = rawListState) {
                derivedStateOf {
                    rawListState.firstVisibleItemIndex > 0 ||
                        rawListState.firstVisibleItemScrollOffset > 120
                }
            }
            Surface(
                shape = RoundedCornerShape(size = 8.dp),
                color = palette.surfaceContainerLow,
                modifier = if (fillAvailableHeight) {
                    Modifier.fillMaxWidth().weight(weight = 1f)
                } else {
                    Modifier.fillMaxWidth().heightIn(max = 520.dp)
                },
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        state = rawListState,
                        contentPadding = PaddingValues(all = 12.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalLazyScrollbar(
                                state = rawListState,
                                color = palette.primary,
                                alignEnd = true,
                            ),
                    ) {
                        itemsIndexed(
                            items = rawChunks,
                            key = { index, _ -> index },
                        ) { _, (chunkStart, chunk) ->
                            val localActiveOffset = if (
                                activeGlobalOffset >= chunkStart &&
                                activeGlobalOffset < chunkStart + chunk.length
                            ) {
                                activeGlobalOffset - chunkStart
                            } else {
                                -1
                            }
                            val annotatedChunk = remember(
                                chunk,
                                searchQuery,
                                palette,
                                localActiveOffset,
                            ) {
                                highlightSearch(
                                    text = chunk,
                                    query = searchQuery,
                                    palette = palette,
                                    activeCharOffset = localActiveOffset,
                                )
                            }
                            Text(
                                text = annotatedChunk,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                color = palette.onSurface,
                            )
                        }
                    }
                    CommonScrollJumpControls(
                        listState = rawListState,
                        palette = palette,
                        modifier = Modifier
                            .align(alignment = Alignment.CenterEnd)
                            .padding(end = 10.dp),
                    )
                }
            }
        }
    }
}

@Preview(name = "Request — Headers & Body (Light)", showBackground = true, widthDp = 390, heightDp = 520)
@Composable
private fun RequestHeadersAndBodyLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        val palette = LocalAppTracePalette.current
        LazyColumn(
            contentPadding = PaddingValues(all = 16.dp),
            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
        ) {
            payloadTabContent(
                label = "Request",
                headers = mapOf(
                    "Authorization" to "Bearer eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9.very-long-sample-token-value-1234567890",
                    "X-Transaction-ID" to "46628681830876872",
                    "X-App-Version" to "5.0.23-stage",
                ),
                body = """{"appVersion":"5.0.23-stage","channel":{"id":"376a7dab"}}""",
                error = null,
                searchQuery = "",
                palette = palette,
                onIntent = {},
                onNavigateToTab = {},
            )
        }
    }
}

@Preview(name = "Request — No Headers, Has Body (Light)", showBackground = true, widthDp = 390, heightDp = 420)
@Composable
private fun RequestNoHeadersHasBodyLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        val palette = LocalAppTracePalette.current
        LazyColumn(
            contentPadding = PaddingValues(all = 16.dp),
            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
        ) {
            payloadTabContent(
                label = "Request",
                headers = emptyMap(),
                body = """{"deviceId":"c8a91f02","platform":"ANDROID","timestamp":1798014104}""",
                error = null,
                searchQuery = "",
                palette = palette,
                onIntent = {},
                onNavigateToTab = {},
            )
        }
    }
}

@Preview(name = "Request — No Headers & No Body (Light)", showBackground = true, widthDp = 390, heightDp = 460)
@Composable
private fun RequestEmptyLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        val palette = LocalAppTracePalette.current
        LazyColumn(
            contentPadding = PaddingValues(all = 16.dp),
            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
        ) {
            payloadTabContent(
                label = "Request",
                headers = emptyMap(),
                body = null,
                error = null,
                searchQuery = "",
                palette = palette,
                onIntent = {},
                onNavigateToTab = {},
            )
        }
    }
}

@Preview(name = "Request — No Headers & No Body (Dark)", showBackground = true, widthDp = 390, heightDp = 460)
@Composable
private fun RequestEmptyDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        val palette = LocalAppTracePalette.current
        LazyColumn(
            contentPadding = PaddingValues(all = 16.dp),
            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
        ) {
            payloadTabContent(
                label = "Request",
                headers = emptyMap(),
                body = "",
                error = null,
                searchQuery = "",
                palette = palette,
                onIntent = {},
                onNavigateToTab = {},
            )
        }
    }
}

@Preview(name = "Response — Headers & Body (Dark)", showBackground = true, widthDp = 390, heightDp = 520)
@Composable
private fun ResponseHeadersAndBodyDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        val palette = LocalAppTracePalette.current
        LazyColumn(
            contentPadding = PaddingValues(all = 16.dp),
            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
        ) {
            payloadTabContent(
                label = "Response",
                headers = mapOf(
                    "Content-Type" to "application/json;charset=UTF-8",
                    "Cache-Control" to "no-cache, no-store",
                ),
                body = """{"status":true,"totalCount":2,"items":[{"id":"POQ-1","price":499},{"id":"POQ-2","price":149}]}""",
                error = null,
                searchQuery = "",
                palette = palette,
                onIntent = {},
                onNavigateToTab = {},
            )
        }
    }
}

@Preview(name = "Response — No Headers, Has Body (Light)", showBackground = true, widthDp = 390, heightDp = 420)
@Composable
private fun ResponseNoHeadersHasBodyLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        val palette = LocalAppTracePalette.current
        LazyColumn(
            contentPadding = PaddingValues(all = 16.dp),
            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
        ) {
            payloadTabContent(
                label = "Response",
                headers = emptyMap(),
                body = """{"nonce":"9f41b2c8","expiresIn":300,"mocked":true}""",
                error = null,
                searchQuery = "",
                palette = palette,
                onIntent = {},
                onNavigateToTab = {},
            )
        }
    }
}

@Preview(name = "Response — No Headers & No Body (Light)", showBackground = true, widthDp = 390, heightDp = 460)
@Composable
private fun ResponseEmptyLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        val palette = LocalAppTracePalette.current
        LazyColumn(
            contentPadding = PaddingValues(all = 16.dp),
            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
        ) {
            payloadTabContent(
                label = "Response",
                headers = emptyMap(),
                body = null,
                error = null,
                searchQuery = "",
                palette = palette,
                onIntent = {},
                onNavigateToTab = {},
            )
        }
    }
}

@Preview(name = "Response — No Headers & No Body (Dark)", showBackground = true, widthDp = 390, heightDp = 460)
@Composable
private fun ResponseEmptyDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        val palette = LocalAppTracePalette.current
        LazyColumn(
            contentPadding = PaddingValues(all = 16.dp),
            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
        ) {
            payloadTabContent(
                label = "Response",
                headers = emptyMap(),
                body = "",
                error = null,
                searchQuery = "",
                palette = palette,
                onIntent = {},
                onNavigateToTab = {},
            )
        }
    }
}

@Preview(name = "Response — Error State (Light)", showBackground = true, widthDp = 390, heightDp = 460)
@Composable
private fun ResponseErrorLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        val palette = LocalAppTracePalette.current
        LazyColumn(
            contentPadding = PaddingValues(all = 16.dp),
            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
        ) {
            payloadTabContent(
                label = "Response",
                headers = emptyMap(),
                body = null,
                error = "java.net.SocketTimeoutException: timeout",
                searchQuery = "",
                palette = palette,
                onIntent = {},
                onNavigateToTab = {},
            )
        }
    }
}
