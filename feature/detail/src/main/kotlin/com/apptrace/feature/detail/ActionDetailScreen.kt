package com.apptrace.feature.detail

import com.apptrace.core.ui.components.AppTraceMethodBadge
import com.apptrace.core.ui.components.AppTraceToneBadge
import com.apptrace.feature.inspector.ui.MockRuleEditorSheet
import com.apptrace.feature.inspector.ui.MockRuleGroupCard

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.format.AppTraceFormat
import com.apptrace.domain.export.HarFormatter
import com.apptrace.domain.model.MockRule
import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.model.TraceEvent
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTone
import com.apptrace.core.ui.common.CommonButton
import com.apptrace.core.ui.common.CommonCard
import com.apptrace.core.ui.common.CommonOutlinedButton
import com.apptrace.core.ui.common.CommonScaffold
import com.apptrace.core.ui.common.CommonSearchField
import com.apptrace.core.ui.common.CommonShareSheet
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.util.UUID

@Composable
fun NetworkDetailScreen(
    log: NetworkLog,
    mockRules: List<MockRule>,
    palette: AppTracePalette,
    onIntent: (InspectorIntent) -> Unit,
) {
    BackHandler { onIntent(InspectorIntent.CloseDetail) }

    val tabs = listOf(
        "Overview",
        "Request",
        "Response",
        "cURL",
        if (mockRules.isNotEmpty()) "Mock (${mockRules.size})" else "Mock",
    )
    val pagerState = rememberPagerState(pageCount = { tabs.size })
    val scope = rememberCoroutineScope()
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showShareSheet by remember { mutableStateOf(false) }
    var editingMockRule by remember { mutableStateOf<MockRule?>(null) }
    val shareText = remember(log) { log.toShareText() }
    val canShare = shareText.isNotBlank()

    CommonScaffold(
        title = "${log.method} ${log.path}",
        subtitle = log.host,
        palette = palette,
        subtitleLeading = {
            Icon(
                imageVector = if (log.isHttps) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                contentDescription = null,
                tint = if (log.isHttps) palette.success else palette.warning,
                modifier = Modifier.size(11.dp),
            )
        },
        onBackClick = { onIntent(InspectorIntent.CloseDetail) },
        actions = {
            IconButton(onClick = {
                showSearch = !showSearch
                if (!showSearch) searchQuery = ""
            }) {
                Icon(if (showSearch) Icons.Rounded.Close else Icons.Rounded.Search, contentDescription = "Search", tint = palette.onSurface)
            }
            IconButton(onClick = { onIntent(InspectorIntent.CopyText("cURL", log.toCurl())) }) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy cURL", tint = palette.onSurface)
            }
            IconButton(
                onClick = { showShareSheet = true },
                enabled = canShare,
            ) {
                Icon(
                    Icons.Rounded.Share,
                    contentDescription = "Share",
                    tint = palette.onSurface.copy(alpha = if (canShare) 1f else 0.35f),
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.background)
                .padding(innerPadding),
        ) {
            AnimatedVisibility(visible = showSearch) {
                CommonSearchField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = "Search headers, URL, body...",
                    palette = palette,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                )
            }

            ScrollableTabRow(
                selectedTabIndex = pagerState.currentPage,
                containerColor = palette.surface,
                contentColor = palette.primary,
                edgePadding = 12.dp,
            ) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = pagerState.currentPage == idx,
                        onClick = { scope.launch { pagerState.animateScrollToPage(idx) } },
                        text = { Text(label, fontWeight = FontWeight.SemiBold, fontSize = 13.sp) },
                    )
                }
            }

            HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { page ->
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    when (page) {
                        0 -> overviewTabContent(log, palette, onIntent, canShare = canShare, onOpenShare = { showShareSheet = true })
                        1 -> payloadTabContent(
                            label = "Request",
                            headers = log.requestHeaders,
                            body = log.requestBody,
                            error = null,
                            searchQuery = searchQuery,
                            palette = palette,
                            onIntent = onIntent,
                        )
                        2 -> payloadTabContent(
                            label = "Response",
                            headers = log.responseHeaders,
                            body = log.responseBody,
                            error = log.error,
                            searchQuery = searchQuery,
                            palette = palette,
                            onIntent = onIntent,
                        )
                        3 -> item {
                            val curl = remember(log) { log.toCurl() }
                            CommonCard(
                                title = "cURL Command",
                                palette = palette,
                                trailing = {
                                    Row {
                                        TextButton(onClick = { onIntent(InspectorIntent.CopyText("cURL", curl)) }) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Copy", fontSize = 12.sp)
                                        }
                                        TextButton(
                                            onClick = { onIntent(InspectorIntent.ShareText("cURL ${log.method}", curl)) },
                                            enabled = curl.isNotBlank(),
                                        ) {
                                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Share", fontSize = 12.sp)
                                        }
                                    }
                                },
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = palette.surfaceContainerLow,
                                    border = BorderStroke(1.dp, palette.outlineVariant.copy(alpha = 0.6f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    SelectionContainer {
                                        Text(
                                            text = curl,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 11.sp,
                                            lineHeight = 16.sp,
                                            color = palette.onSurface,
                                            modifier = Modifier.padding(12.dp),
                                        )
                                    }
                                }
                            }
                        }
                        4 -> {
                            val grouped = mockRules
                                .groupBy { it.pathPattern.trim().lowercase() }
                                .values
                                .sortedByDescending { group ->
                                    group.any { it.matches(log.method, log.url) }
                                }
                            item {
                                val matchingCount = mockRules.count { it.matches(log.method, log.url) }
                                CommonCard(title = "Mock Rules (${mockRules.size} total · $matchingCount matching)", palette = palette) {
                                    Text(
                                        "Create an active mock rule pre-filled from this response, or edit, toggle, and delete any existing mock below.",
                                        fontSize = 12.sp,
                                        color = palette.onSurfaceVariant,
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    CommonButton(
                                        text = "Create Mock Rule from Response",
                                        icon = Icons.Rounded.DataObject,
                                        palette = palette,
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = {
                                            onIntent(
                                                InspectorIntent.AddMockRule(
                                                    MockRule(
                                                        id = UUID.randomUUID().toString(),
                                                        method = log.method,
                                                        pathPattern = log.path.substringBefore("?"),
                                                        statusCode = log.statusCode ?: 200,
                                                        responseBody = log.responseBody ?: "{}",
                                                    ),
                                                ),
                                            )
                                        },
                                    )
                                }
                            }
                            grouped.forEach { rules ->
                                val matchesThisRequest = rules.any { it.matches(log.method, log.url) }
                                item(key = "mock_group_${rules.first().pathPattern.trim().lowercase()}") {
                                    MockRuleGroupCard(
                                        rules = rules,
                                        palette = palette,
                                        highlightMatch = matchesThisRequest,
                                        onEdit = { editingMockRule = it },
                                        onToggle = { id -> onIntent(InspectorIntent.ToggleMockRule(id)) },
                                        onDelete = { id -> onIntent(InspectorIntent.RemoveMockRule(id)) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (editingMockRule != null) {
        MockRuleEditorSheet(
            existingRule = editingMockRule,
            newRuleTitle = "New Rule",
            palette = palette,
            onDismiss = { editingMockRule = null },
            onSave = { updated ->
                onIntent(InspectorIntent.AddMockRule(updated))
                editingMockRule = null
            },
        )
    }

    if (showShareSheet) {
        CommonShareSheet(
            subtitle = "${log.method} ${log.path}",
            palette = palette,
            onDismissRequest = { showShareSheet = false },
            onShareText = {
                onIntent(InspectorIntent.ShareText("${log.method} ${log.path}", log.toShareText()))
            },
            onShareCurl = {
                onIntent(InspectorIntent.ShareText("cURL ${log.method} ${log.path}", log.toCurl()))
            },
            onShareFile = {
                onIntent(
                    InspectorIntent.ShareFile(
                        subject = "${log.method} ${log.path}",
                        fileName = "apptrace_${log.method.lowercase()}_${log.requestTimeMillis}.txt",
                        mimeType = "text/plain",
                        content = log.toShareText(),
                    ),
                )
            },
            onShareHar = {
                onIntent(
                    InspectorIntent.ShareFile(
                        subject = "${log.method} ${log.path} (.har)",
                        fileName = "apptrace_${log.method.lowercase()}_${log.requestTimeMillis}.har",
                        mimeType = "application/json",
                        content = HarFormatter.toHar(listOf(log)),
                    ),
                )
            },
        )
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.overviewTabContent(
    log: NetworkLog,
    palette: AppTracePalette,
    onIntent: (InspectorIntent) -> Unit,
    canShare: Boolean,
    onOpenShare: () -> Unit,
) {
    val tone = when {
        log.isServerOrNetworkError -> AppTraceTone.ERROR
        log.isClientError -> AppTraceTone.WARNING
        log.isSuccess -> AppTraceTone.SUCCESS
        else -> AppTraceTone.INFO
    }

    item {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = palette.toneBg(tone),
            border = BorderStroke(1.dp, palette.toneFg(tone).copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AppTraceToneBadge(log.statusCode?.toString() ?: "ERR", tone, palette)
                    AppTraceMethodBadge(log.method, palette)
                    AppTraceToneBadge(if (log.isHttps) "HTTPS" else "HTTP", if (log.isHttps) AppTraceTone.SUCCESS else AppTraceTone.WARNING, palette)
                    if (log.isMocked) {
                        AppTraceToneBadge("MOCKED", AppTraceTone.INFO, palette)
                    }
                }

                if (!log.statusMessage.isNullOrBlank() || !log.error.isNullOrBlank()) {
                    Text(
                        text = log.error ?: log.statusMessage.orEmpty(),
                        color = palette.toneFg(tone),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                    )
                }

                // Latency progress indicator (scaled up to 2000ms)
                val duration = log.durationMs ?: 0L
                val progress = (duration.toFloat() / 2_000f).coerceIn(0.03f, 1f)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Latency", fontSize = 11.sp, color = palette.onSurfaceVariant)
                        Text(
                            text = AppTraceFormat.duration(log.durationMs),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = if (duration >= 1_000L) palette.warning else palette.toneFg(tone),
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        color = if (duration >= 1_000L) palette.warning else palette.toneFg(tone),
                        trackColor = palette.outlineVariant.copy(alpha = 0.35f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(999.dp)),
                    )
                }
            }
        }
    }

    item {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            CommonOutlinedButton(
                text = "URL",
                icon = Icons.Rounded.ContentCopy,
                palette = palette,
                onClick = { onIntent(InspectorIntent.CopyText("URL", log.url)) },
                modifier = Modifier.weight(1f),
            )
            CommonOutlinedButton(
                text = "cURL",
                icon = Icons.Rounded.Terminal,
                palette = palette,
                onClick = { onIntent(InspectorIntent.CopyText("cURL", log.toCurl())) },
                modifier = Modifier.weight(1f),
            )
            CommonOutlinedButton(
                text = "Share",
                icon = Icons.Rounded.Share,
                palette = palette,
                enabled = canShare,
                onClick = onOpenShare,
                modifier = Modifier.weight(1f),
            )
        }
    }

    item {
        val correlationKeys = setOf(
            "x-request-id",
            "x-transaction-id",
            "x-trace-id",
            "x-correlation-id",
            "traceparent",
        )
        val traceHeaders = (log.requestHeaders.entries + log.responseHeaders.entries)
            .filter { it.key.lowercase() in correlationKeys }
            .distinctBy { it.key.lowercase() to it.value }

        CommonCard(title = "Connection & Details", palette = palette) {
            InfoRow("URL", log.url, palette, onCopy = { onIntent(InspectorIntent.CopyText("URL", log.url)) })
            InfoRow("Method", log.method, palette)
            InfoRow("Protocol", log.protocol ?: "—", palette)
            InfoRow("Status", if (log.error != null) "Failed" else "Complete", palette)
            InfoRow(
                "Response",
                listOfNotNull(log.statusCode?.toString(), log.statusMessage).joinToString(" ").ifEmpty { "—" },
                palette,
            )
            log.contentType?.let { InfoRow("Content-Type", it, palette) }
            traceHeaders.forEach { (k, v) ->
                InfoRow(k, v, palette, onCopy = { onIntent(InspectorIntent.CopyText(k, v)) })
            }
        }
    }

    item {
        CommonCard(title = "Security (TLS / SSL)", palette = palette) {
            InfoRow("SSL", if (log.isHttps) "Yes" else "No", palette)
            InfoRow("TLS Version", log.tlsVersion ?: if (log.isHttps) "Unknown" else "—", palette)
            InfoRow("Cipher Suite", log.cipherSuite ?: if (log.isHttps) "Unknown" else "—", palette)
        }
    }

    item {
        CommonCard(title = "Timing & Size", palette = palette) {
            InfoRow("Request time", AppTraceFormat.fullDateTime(log.requestTimeMillis), palette)
            InfoRow("Response time", log.responseTimeMillis?.let { AppTraceFormat.fullDateTime(it) } ?: "—", palette)
            InfoRow("Duration", AppTraceFormat.duration(log.durationMs), palette)
            InfoRow("Request size", AppTraceFormat.bytes(log.requestSizeBytes), palette)
            InfoRow("Response size", AppTraceFormat.bytes(log.responseSizeBytes), palette)
            InfoRow("Total size", AppTraceFormat.bytes(log.totalSizeBytes), palette)
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.payloadTabContent(
    label: String,
    headers: Map<String, String>,
    body: String?,
    error: String?,
    searchQuery: String,
    palette: AppTracePalette,
    onIntent: (InspectorIntent) -> Unit,
) {
    if (!error.isNullOrBlank()) {
        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.errorSoft,
                border = BorderStroke(1.dp, palette.error.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(12.dp),
                ) {
                    Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = palette.error, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(error, color = palette.error, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                }
            }
        }
    }

    item {
        CollapsibleHeadersCard(
            title = "$label Headers (${headers.size})",
            headers = headers,
            searchQuery = searchQuery,
            palette = palette,
            onCopyAll = {
                val text = headers.entries.joinToString("\n") { "${it.key}: ${it.value}" }
                onIntent(InspectorIntent.CopyText("$label Headers", text))
            },
            onCopySingle = { k, v -> onIntent(InspectorIntent.CopyText(k, v)) },
        )
    }

    item {
        PayloadBodyCard(
            title = "$label Body",
            rawBody = body,
            searchQuery = searchQuery,
            palette = palette,
            onCopy = { text -> onIntent(InspectorIntent.CopyText("$label Body", text)) },
        )
    }
}

@Composable
private fun CollapsibleHeadersCard(
    title: String,
    headers: Map<String, String>,
    searchQuery: String,
    palette: AppTracePalette,
    onCopyAll: () -> Unit,
    onCopySingle: (String, String) -> Unit,
) {
    var expanded by remember { mutableStateOf(true) }
    val filtered = remember(headers, searchQuery) {
        if (searchQuery.isBlank()) headers.entries.toList()
        else headers.entries.filter {
            it.key.contains(searchQuery, true) || it.value.contains(searchQuery, true)
        }
    }

    CommonCard(
        title = title,
        palette = palette,
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (headers.isNotEmpty()) {
                    IconButton(onClick = onCopyAll, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy headers", tint = palette.primary, modifier = Modifier.size(15.dp))
                    }
                }
                IconButton(onClick = { expanded = !expanded }, modifier = Modifier.size(28.dp)) {
                    Icon(
                        if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = "Toggle headers",
                        tint = palette.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        },
    ) {
        AnimatedVisibility(visible = expanded) {
            if (filtered.isEmpty()) {
                Text(
                    text = if (headers.isEmpty()) "[No headers]" else "[No matching headers]",
                    fontSize = 12.sp,
                    color = palette.onSurfaceVariant,
                )
            } else {
                Column {
                    filtered.forEachIndexed { idx, (k, v) ->
                        if (idx > 0) {
                            HorizontalDivider(color = palette.outlineVariant.copy(alpha = 0.45f))
                        }
                        Row(
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onCopySingle(k, v) }
                                .padding(vertical = 6.dp),
                        ) {
                            Text(
                                text = k,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp,
                                color = palette.primary,
                                modifier = Modifier.weight(0.38f),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = v,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = palette.onSurface,
                                modifier = Modifier.weight(0.62f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PayloadBodyCard(
    title: String,
    rawBody: String?,
    searchQuery: String,
    palette: AppTracePalette,
    onCopy: (String) -> Unit,
) {
    val parsedJson = remember(rawBody) { parseJsonIfValid(rawBody) }
    val prettyJson = remember(parsedJson) {
        parsedJson?.let { prettyJsonFormatter.encodeToString(JsonElement.serializer(), it) }
    }
    val displayText = when {
        rawBody.isNullOrBlank() -> "[No body]"
        prettyJson != null -> prettyJson
        else -> rawBody
    }
    val matchCount = remember(displayText, searchQuery) {
        if (searchQuery.isBlank()) 0
        else Regex(Regex.escape(searchQuery), RegexOption.IGNORE_CASE).findAll(displayText).count()
    }
    val collapsedNodes = remember(rawBody) { mutableStateMapOf<String, Boolean>() }
    val allContainerPaths = remember(parsedJson) {
        val list = mutableListOf<String>()
        if (parsedJson != null) collectContainerPaths(parsedJson, "$", list)
        list
    }
    val anyCollapsed = collapsedNodes.values.any { it }

    CommonCard(
        title = if (searchQuery.isNotBlank()) "$title · $matchCount match(es)" else title,
        palette = palette,
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                if (parsedJson != null && allContainerPaths.size > 1) {
                    IconButton(
                        onClick = {
                            if (anyCollapsed) {
                                collapsedNodes.clear()
                            } else {
                                allContainerPaths.forEach { path ->
                                    if (path != "$") collapsedNodes[path] = true
                                }
                            }
                        },
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            imageVector = if (anyCollapsed) Icons.Rounded.UnfoldMore else Icons.Rounded.UnfoldLess,
                            contentDescription = if (anyCollapsed) "Expand all" else "Collapse all",
                            tint = palette.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                if (!rawBody.isNullOrBlank()) {
                    IconButton(onClick = { onCopy(displayText) }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy body", tint = palette.primary, modifier = Modifier.size(15.dp))
                    }
                }
            }
        },
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = palette.surfaceContainerLow,
            border = BorderStroke(1.dp, palette.outlineVariant.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (parsedJson != null) {
                Column(modifier = Modifier.padding(10.dp)) {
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
                val annotated = remember(displayText, searchQuery, palette) {
                    highlightSearch(displayText, searchQuery, palette)
                }
                SelectionContainer {
                    Text(
                        text = annotated,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = palette.onSurface,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun JsonTreeNode(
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
                        if (!isEmpty) Modifier.clickable { collapsedNodes[path] = !isCollapsed }
                        else Modifier,
                    )
                    .padding(start = indent, top = 1.dp, bottom = 1.dp),
            ) {
                if (!isEmpty) {
                    Icon(
                        imageVector = if (isCollapsed) Icons.Rounded.KeyboardArrowRight else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = if (isCollapsed) "Expand" else "Collapse",
                        tint = palette.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                } else {
                    Spacer(Modifier.width(14.dp))
                }
                Text(
                    text = buildAnnotatedString {
                        if (keyName != null) {
                            appendHighlighted("\"$keyName\"", palette.primary, searchQuery, palette, bold = true)
                            append(": ")
                        }
                        append("{")
                        if (isEmpty) {
                            append("}$trailingComma")
                        } else if (isCollapsed) {
                            append(" … $summary }$trailingComma")
                        }
                    },
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    color = palette.onSurfaceVariant,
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
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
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
                        if (!isEmpty) Modifier.clickable { collapsedNodes[path] = !isCollapsed }
                        else Modifier,
                    )
                    .padding(start = indent, top = 1.dp, bottom = 1.dp),
            ) {
                if (!isEmpty) {
                    Icon(
                        imageVector = if (isCollapsed) Icons.Rounded.KeyboardArrowRight else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = if (isCollapsed) "Expand" else "Collapse",
                        tint = palette.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                } else {
                    Spacer(Modifier.width(14.dp))
                }
                Text(
                    text = buildAnnotatedString {
                        if (keyName != null) {
                            appendHighlighted("\"$keyName\"", palette.primary, searchQuery, palette, bold = true)
                            append(": ")
                        }
                        append("[")
                        if (isEmpty) {
                            append("]$trailingComma")
                        } else if (isCollapsed) {
                            append(" … $summary ]$trailingComma")
                        }
                    },
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    color = palette.onSurfaceVariant,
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
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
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
            val boldVal = element is JsonNull || (!element.isString && (element.content == "true" || element.content == "false"))
            val valueText = if (element.isString) "\"${element.content}\"" else element.content

            SelectionContainer {
                Text(
                    text = buildAnnotatedString {
                        if (keyName != null) {
                            appendHighlighted("\"$keyName\"", palette.primary, searchQuery, palette, bold = true)
                            append(": ")
                        }
                        appendHighlighted(valueText, valueColor, searchQuery, palette, bold = boldVal)
                        append(trailingComma)
                    },
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    modifier = Modifier.padding(start = indent + 14.dp, top = 1.dp, bottom = 1.dp),
                )
            }
        }
    }
}

private fun AnnotatedString.Builder.appendHighlighted(
    text: String,
    baseColor: Color,
    query: String,
    palette: AppTracePalette,
    bold: Boolean = false,
) {
    val start = length
    append(text)
    addStyle(
        SpanStyle(
            color = baseColor,
            fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
        ),
        start,
        length,
    )
    if (query.isNotBlank()) {
        val highlightBg = palette.warning.copy(alpha = 0.35f)
        Regex(Regex.escape(query), RegexOption.IGNORE_CASE).findAll(text).forEach { match ->
            addStyle(
                SpanStyle(background = highlightBg, color = Color.Black),
                start + match.range.first,
                start + match.range.last + 1,
            )
        }
    }
}

private fun collectContainerPaths(element: JsonElement, path: String, out: MutableList<String>) {
    when (element) {
        is JsonObject -> {
            if (element.isNotEmpty()) {
                out.add(path)
                element.forEach { (k, v) -> collectContainerPaths(v, "$path.$k", out) }
            }
        }
        is JsonArray -> {
            if (element.isNotEmpty()) {
                out.add(path)
                element.forEachIndexed { i, v -> collectContainerPaths(v, "$path[$i]", out) }
            }
        }
        else -> Unit
    }
}

private fun parseJsonIfValid(raw: String?): JsonElement? {
    if (raw.isNullOrBlank()) return null
    val trimmed = raw.trim()
    if (!(trimmed.startsWith("{") || trimmed.startsWith("["))) return null
    return runCatching {
        prettyJsonFormatter.decodeFromString(JsonElement.serializer(), trimmed)
    }.getOrNull()
}

@Composable
private fun InfoRow(
    label: String,
    value: String,
    palette: AppTracePalette,
    onCopy: (() -> Unit)? = null,
) {
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onCopy != null) Modifier.clickable(onClick = onCopy) else Modifier)
            .padding(vertical = 4.dp),
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.onSurfaceVariant,
            modifier = Modifier.weight(0.36f),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = value,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            color = palette.onSurface,
            modifier = Modifier.weight(0.64f),
        )
    }
}

@Composable
fun EventDetailScreen(
    event: TraceEvent,
    palette: AppTracePalette,
    onIntent: (InspectorIntent) -> Unit,
) {
    BackHandler { onIntent(InspectorIntent.CloseDetail) }
    val shareText = remember(event) { event.toShareText() }
    val canShare = shareText.isNotBlank()

    CommonScaffold(
        title = event.type.badgeLabel,
        subtitle = event.meta.takeIf { it.isNotBlank() },
        palette = palette,
        onBackClick = { onIntent(InspectorIntent.CloseDetail) },
        actions = {
            IconButton(
                onClick = { onIntent(InspectorIntent.ShareText(event.title, shareText)) },
                enabled = canShare,
            ) {
                Icon(
                    Icons.Rounded.Share,
                    contentDescription = "Share",
                    tint = palette.onSurface.copy(alpha = if (canShare) 1f else 0.35f),
                )
            }
        },
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxSize()
                .background(palette.background)
                .padding(innerPadding),
        ) {
            item {
                CommonCard(title = "Summary", palette = palette) {
                    Text(event.title, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = palette.onSurface)
                    if (event.subtitle.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text(event.subtitle, fontSize = 12.sp, color = palette.onSurfaceVariant)
                    }
                    if (event.blockedMs != null) {
                        Spacer(Modifier.height(4.dp))
                        Text("Blocked: ${event.blockedMs} ms", fontSize = 12.sp, color = palette.warning, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            if (!event.details.isNullOrBlank()) {
                item {
                    CommonCard(title = "Details", palette = palette) {
                        PlainCodeBlock(event.details.orEmpty(), palette)
                    }
                }
            }
            if (!event.stackTrace.isNullOrBlank()) {
                item {
                    CommonCard(
                        title = "Stack Trace",
                        palette = palette,
                        trailing = {
                            IconButton(
                                onClick = { onIntent(InspectorIntent.CopyText("Stack Trace", event.stackTrace.orEmpty())) },
                                modifier = Modifier.size(28.dp),
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = palette.primary, modifier = Modifier.size(15.dp))
                            }
                        },
                    ) {
                        PlainCodeBlock(event.stackTrace.orEmpty(), palette)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlainCodeBlock(text: String, palette: AppTracePalette) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = palette.surfaceContainerLow,
        border = BorderStroke(1.dp, palette.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        SelectionContainer {
            Text(
                text = text,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                lineHeight = 16.sp,
                color = palette.onSurface,
                modifier = Modifier.padding(12.dp),
            )
        }
    }
}

private val prettyJsonFormatter = Json { prettyPrint = true }

private fun formatJsonIfValid(raw: String?): String? {
    if (raw.isNullOrBlank()) return null
    val trimmed = raw.trim()
    if (!(trimmed.startsWith("{") || trimmed.startsWith("["))) return null
    return runCatching {
        val el = prettyJsonFormatter.decodeFromString(JsonElement.serializer(), trimmed)
        prettyJsonFormatter.encodeToString(JsonElement.serializer(), el)
    }.getOrNull()
}

private val jsonKeyRegex = Regex(""""(\\.|[^"\\])*"\s*:""")
private val jsonStringRegex = Regex(""""(\\.|[^"\\])*"""")
private val jsonNumberRegex = Regex("""-?\d+(\.\d+)?([eE][+-]?\d+)?""")
private val jsonBoolNullRegex = Regex("""\b(true|false|null)\b""")

private fun highlightJson(text: String, query: String, palette: AppTracePalette): AnnotatedString {
    val keyColor = palette.primary
    val strColor = palette.success
    val numColor = palette.warning
    val boolColor = palette.error
    val highlightBg = palette.warning.copy(alpha = 0.35f)

    return buildAnnotatedString {
        append(text)
        jsonStringRegex.findAll(text).forEach { match ->
            addStyle(SpanStyle(color = strColor), match.range.first, match.range.last + 1)
        }
        jsonKeyRegex.findAll(text).forEach { match ->
            val colonIdx = match.value.lastIndexOf(':')
            addStyle(SpanStyle(color = keyColor, fontWeight = FontWeight.SemiBold), match.range.first, match.range.first + colonIdx)
        }
        jsonNumberRegex.findAll(text).forEach { match ->
            val prev = text.getOrNull(match.range.first - 1)
            if (prev == ':' || prev == ' ' || prev == '[' || prev == ',' || prev == '\n') {
                addStyle(SpanStyle(color = numColor), match.range.first, match.range.last + 1)
            }
        }
        jsonBoolNullRegex.findAll(text).forEach { match ->
            addStyle(SpanStyle(color = boolColor, fontWeight = FontWeight.SemiBold), match.range.first, match.range.last + 1)
        }
        if (query.isNotBlank()) {
            Regex(Regex.escape(query), RegexOption.IGNORE_CASE).findAll(text).forEach { match ->
                addStyle(SpanStyle(background = highlightBg, color = Color.Black), match.range.first, match.range.last + 1)
            }
        }
    }
}

private fun highlightSearch(text: String, query: String, palette: AppTracePalette): AnnotatedString {
    if (query.isBlank()) return AnnotatedString(text)
    val highlightBg = palette.warning.copy(alpha = 0.35f)
    return buildAnnotatedString {
        append(text)
        Regex(Regex.escape(query), RegexOption.IGNORE_CASE).findAll(text).forEach { match ->
            addStyle(SpanStyle(background = highlightBg, color = Color.Black), match.range.first, match.range.last + 1)
        }
    }
}

@Preview(name = "Network Detail (406) — Dark", showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun NetworkDetailErrorDarkPreview() {
    com.apptrace.core.ui.theme.AppTraceTheme(themeMode = com.apptrace.domain.model.AppTraceThemeMode.DARK) {
        NetworkDetailScreen(
            log = com.apptrace.feature.inspector.ui.PreviewSampleData.errorLog,
            mockRules = com.apptrace.feature.inspector.ui.PreviewSampleData.sampleMockRules,
            palette = com.apptrace.core.ui.theme.LocalAppTracePalette.current,
            onIntent = {},
        )
    }
}

@Preview(name = "Event Detail (Crash) — Dark", showBackground = true, widthDp = 412, heightDp = 760)
@Composable
private fun EventDetailCrashDarkPreview() {
    com.apptrace.core.ui.theme.AppTraceTheme(themeMode = com.apptrace.domain.model.AppTraceThemeMode.DARK) {
        EventDetailScreen(
            event = com.apptrace.feature.inspector.ui.PreviewSampleData.crashEvent,
            palette = com.apptrace.core.ui.theme.LocalAppTracePalette.current,
            onIntent = {},
        )
    }
}
