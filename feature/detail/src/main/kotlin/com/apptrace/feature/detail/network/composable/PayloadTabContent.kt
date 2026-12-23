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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.extensions.containsIgnoreCase
import com.apptrace.core.format.AppTraceFormat
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.inspector.mvi.InspectorIntent
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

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
            collapsible = isResponse,
            defaultExpanded = !isResponse,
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
            showTreeRawToggle = isResponse,
            palette = palette,
            onCopy = { text ->
                onIntent(InspectorIntent.CopyText(label = "$label Body", text = text))
            },
            onNavigateToTab = onNavigateToTab,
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
) {
    var expanded by remember(key1 = label) {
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
                .padding(vertical = 8.dp),
        ) {
            Text(
                text = if (collapsible) "$label Headers (${headers.size})" else "Headers (${headers.size})",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (collapsible && !isEmptyHeaders) palette.onSurface else palette.onSurfaceVariant,
            )
            Text(
                text = when {
                    isEmptyHeaders && collapsible -> "None returned"
                    isEmptyHeaders -> "None attached"
                    collapsible && expanded -> "Tap to collapse"
                    collapsible -> "Tap to expand"
                    else -> "Long-press any row to copy"
                },
                fontSize = 12.sp,
                color = if (collapsible && !isEmptyHeaders) palette.primary else palette.onSurfaceVariant,
            )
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
                    .padding(vertical = 10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = palette.onSurfaceVariant,
                    modifier = Modifier.size(size = 18.dp),
                )
                Text(
                    text = if (collapsible) {
                        "No response headers were returned from the server."
                    } else {
                        "No request headers were sent with this call."
                    },
                    fontSize = 12.sp,
                    color = palette.onSurfaceVariant,
                )
            }
        } else {
            AnimatedVisibility(visible = expanded) {
                if (filtered.isEmpty()) {
                    Text(
                        text = "[No matching headers]",
                        fontSize = 12.sp,
                        color = palette.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 10.dp),
                    )
                } else {
                Column(modifier = Modifier.fillMaxWidth()) {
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
                                    .padding(vertical = 8.dp),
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
                                            color = palette.primary,
                                            modifier = Modifier.clickable {
                                                expandedKeys[k] = !isRowExpanded
                                            },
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
                                    .padding(vertical = 8.dp),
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
    showTreeRawToggle: Boolean,
    palette: AppTracePalette,
    onCopy: (String) -> Unit,
    onNavigateToTab: ((Int) -> Unit)? = null,
) {
    if (rawBody.isNullOrBlank()) {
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
                        imageVector = if (showTreeRawToggle) Icons.Rounded.Inbox else Icons.Rounded.DataObject,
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
                        text = if (showTreeRawToggle) "No Response Body" else "No Request Body",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = if (showTreeRawToggle) {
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
                    val targetTab = if (showTreeRawToggle) 3 else 0
                    val ctaLabel = if (showTreeRawToggle) "Mock This Endpoint" else "View Overview"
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
    val parsedJson = remember(key1 = rawBody) {
        parseJsonIfValid(raw = rawBody)
    }
    val prettyJson = remember(key1 = parsedJson) {
        parsedJson?.let {
            prettyJsonFormatter.encodeToString(
                serializer = JsonElement.serializer(),
                value = it,
            )
        }
    }
    val displayText = when {
        rawBody.isNullOrBlank() -> "[No body]"
        prettyJson != null -> prettyJson
        else -> rawBody
    }
    val byteSize = remember(key1 = rawBody) {
        rawBody?.toByteArray()?.size?.toLong() ?: 0L
    }
    val summaryMeta = remember(key1 = parsedJson, key2 = byteSize) {
        val sizeStr = AppTraceFormat.bytes(size = byteSize)
        when (parsedJson) {
            is JsonObject -> "$sizeStr • ${parsedJson.size} keys"
            is JsonArray -> "$sizeStr • ${parsedJson.size} objects"
            else -> if (byteSize > 0L) sizeStr else "Empty"
        }
    }
    var viewTree by remember(key1 = label, key2 = parsedJson != null) {
        mutableStateOf(value = showTreeRawToggle && parsedJson != null)
    }
    val collapsedNodes = remember(key1 = rawBody) {
        mutableStateMapOf<String, Boolean>()
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(space = 10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
    ) {
        if (!showTreeRawToggle) {
            HorizontalDivider(
                thickness = 1.dp,
                color = palette.outlineVariant,
            )
        }

        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.weight(weight = 1f)) {
                Text(
                    text = if (showTreeRawToggle) summaryMeta else "Body • $summaryMeta",
                    fontSize = if (showTreeRawToggle) 14.sp else 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (showTreeRawToggle) palette.onSurface else palette.onSurfaceVariant,
                )
                if (showTreeRawToggle && parsedJson != null) {
                    Text(
                        text = "Long-press any node to copy",
                        fontSize = 12.sp,
                        color = palette.onSurfaceVariant,
                    )
                }
            }

            if (showTreeRawToggle && parsedJson != null) {
                Row(
                    modifier = Modifier
                        .clip(shape = RoundedCornerShape(size = 8.dp))
                        .background(color = palette.surface),
                ) {
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = 8.dp,
                            bottomStart = 8.dp,
                            topEnd = 0.dp,
                            bottomEnd = 0.dp,
                        ),
                        color = if (viewTree) palette.primary else palette.surface,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (viewTree) palette.primary else palette.outlineVariant,
                        ),
                        modifier = Modifier.clickable { viewTree = true },
                    ) {
                        Text(
                            text = "Tree",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (viewTree) palette.onPrimary else palette.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = 0.dp,
                            bottomStart = 0.dp,
                            topEnd = 8.dp,
                            bottomEnd = 8.dp,
                        ),
                        color = if (!viewTree) palette.primary else palette.surface,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (!viewTree) palette.primary else palette.outlineVariant,
                        ),
                        modifier = Modifier.clickable { viewTree = false },
                    ) {
                        Text(
                            text = "Raw",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (!viewTree) palette.onPrimary else palette.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            } else if (!rawBody.isNullOrBlank()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(shape = RoundedCornerShape(size = 6.dp))
                        .clickable { onCopy(displayText) }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(size = 16.dp),
                    )
                    Text(
                        text = if (parsedJson != null) "Copy JSON" else "Copy",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primary,
                    )
                }
            }
        }

        if (viewTree && parsedJson != null) {
            Column(
                verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    val rootSummary = when (parsedJson) {
                        is JsonObject -> "{ ${parsedJson.size} keys }"
                        is JsonArray -> "[ ${parsedJson.size} objects ]"
                        else -> ""
                    }
                    Text(
                        text = rootSummary,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        color = palette.onSurfaceVariant,
                    )
                    Text(
                        text = "Copy all",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primary,
                        modifier = Modifier.clickable { onCopy(displayText) },
                    )
                }
                JsonTreeNode(
                    keyName = null,
                    element = parsedJson,
                    path = "$",
                    depth = 0,
                    isLast = true,
                    collapsedNodes = collapsedNodes,
                    searchQuery = searchQuery,
                    palette = palette,
                )
            }
        } else {
            val annotated = remember(
                key1 = displayText,
                key2 = searchQuery,
                key3 = palette,
            ) {
                highlightSearch(
                    text = displayText,
                    query = searchQuery,
                    palette = palette,
                )
            }
            Surface(
                shape = RoundedCornerShape(size = 8.dp),
                color = palette.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                SelectionContainer {
                    Text(
                        text = annotated,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = palette.onSurface,
                        modifier = Modifier.padding(all = 12.dp),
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
