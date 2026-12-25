package com.apptrace.feature.detail.network.composable

import android.annotation.SuppressLint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.format.AppTraceFormat
import com.apptrace.core.ui.common.CommonFormatPillRow
import com.apptrace.core.ui.common.CommonPagedBodyEditor
import com.apptrace.core.ui.components.CommonJsonShimmer
import com.apptrace.core.ui.components.rememberAsyncJsonState
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.MockRule
import com.apptrace.domain.model.NetworkLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import java.util.UUID
import kotlin.math.abs

/**
 * Compact inline endpoint Mock editor tab matching `code copy 4.html` 1:1.
 * Save & Delete actions are rendered in the pinned bottom bar of [Network Detail Content].
 */
@Composable
fun DetailMockTabContent(
    log: NetworkLog,
    endpointPath: String,
    existingRule: MockRule?,
    endpointMocks: List<MockRule> = listOfNotNull(existingRule),
    palette: AppTracePalette,
    onDraftChanged: (MockRule) -> Unit,
    onEnabledChanged: (Boolean) -> Unit = {},
    onToggleExisting: ((String) -> Unit)? = null,
    onRequestToggleRule: ((MockRule, Boolean) -> Unit)? = null,
    onEditRule: ((MockRule) -> Unit)? = null,
    onAddAnotherMock: (() -> Unit)? = null,
    @SuppressLint("ModifierParameter") modifier: Modifier = Modifier,
) {
    val hasExistingMocks = endpointMocks.isNotEmpty()
    val anyExistingEnabled = endpointMocks.any { it.enabled }
    val ruleId = remember(key1 = existingRule?.id, key2 = endpointPath) {
        existingRule?.id ?: UUID.randomUUID().toString()
    }
    var enabled by remember(key1 = ruleId, key2 = existingRule?.enabled, key3 = hasExistingMocks) {
        mutableStateOf(value = hasExistingMocks && anyExistingEnabled)
    }
    LaunchedEffect(key1 = enabled, key2 = hasExistingMocks) {
        onEnabledChanged(!hasExistingMocks && enabled)
    }
    var statusText by remember(key1 = ruleId) {
        mutableStateOf(value = (existingRule?.statusCode ?: log.statusCode ?: 200).toString())
    }
    var delayText by remember(key1 = ruleId) {
        mutableStateOf(value = (existingRule?.delayMs ?: 0L).toString())
    }
    var bodyText by remember(key1 = ruleId) {
        val raw = existingRule?.responseBody
            ?: log.responseBody?.takeIf { it.isNotBlank() }
            ?: "{}"
        mutableStateOf(value = raw)
    }
    var bodyFormat by remember(key1 = ruleId) {
        val initial = bodyText.trimStart()
        mutableStateOf(
            value = when {
                initial.isBlank() -> DetailMockBodyFormat.EMPTY
                initial.startsWith('{') || initial.startsWith('[') -> DetailMockBodyFormat.JSON
                initial.startsWith("<!DOCTYPE html", ignoreCase = true) ||
                    initial.startsWith("<html", ignoreCase = true) -> DetailMockBodyFormat.HTML
                initial.startsWith('<') -> DetailMockBodyFormat.XML
                else -> DetailMockBodyFormat.TEXT
            },
        )
    }
    var lastNonEmptyBody by remember(key1 = ruleId) {
        mutableStateOf(value = bodyText)
    }
    var lastNonEmptyStatus by remember(key1 = ruleId) {
        mutableStateOf(value = statusText.takeIf { it != "204" } ?: "200")
    }
    // Prefill with the lazily hydrated response body once it finishes loading from disk.
    LaunchedEffect(key1 = ruleId, key2 = log.responseBody?.length) {
        if (existingRule != null) return@LaunchedEffect
        val hydrated = log.responseBody?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        if (bodyText.isBlank() || bodyText == "{}") {
            bodyText = if (hydrated.length <= 50_000) {
                withContext(context = Dispatchers.Default) {
                    formatPrettyJsonOrRaw(raw = hydrated)
                }
            } else {
                hydrated
            }
        }
    }
    val isLargeMockBody = bodyText.length > 50_000
    val mockJsonState = rememberAsyncJsonState(raw = bodyText)
    val parsedBodyJson = mockJsonState.parsed
    val scope = rememberCoroutineScope()
    var showTreeView by remember(key1 = ruleId) {
        mutableStateOf(value = false)
    }
    val collapsedNodes = remember(key1 = ruleId) {
        mutableStateMapOf<String, Boolean>()
    }
    val allContainerPaths by produceState(
        initialValue = emptyList<String>(),
        key1 = parsedBodyJson,
        key2 = showTreeView,
    ) {
        val root = parsedBodyJson
        if (!showTreeView || root == null) {
            value = emptyList()
            return@produceState
        }
        value = withContext(context = Dispatchers.Default) {
            val list = mutableListOf<String>()
            collectContainerPaths(element = root, path = "$", out = list)
            list
        }
    }
    val anyCollapsed = collapsedNodes.values.any { it }
    val headerRows = remember(key1 = ruleId) {
        val initial = existingRule?.responseHeaders?.entries?.map { it.key to it.value }
            ?: listOf(
                "Content-Type" to (log.contentType ?: "application/json"),
                "X-AppTrace-Mock" to "true",
            )
        mutableStateListOf<Pair<String, String>>().apply { addAll(elements = initial) }
    }

    val headersSnapshot = headerRows.toList()
    LaunchedEffect(
        ruleId,
        enabled,
        statusText,
        delayText,
        bodyText,
        headersSnapshot,
    ) {
        val headersMap = headersSnapshot
            .filter { (k, _) -> k.isNotBlank() }
            .associate { (k, v) -> k.trim() to v.trim() }
        onDraftChanged(
            MockRule(
                id = ruleId,
                method = log.method,
                pathPattern = endpointPath,
                statusCode = statusText.toIntOrNull() ?: 200,
                delayMs = delayText.toLongOrNull() ?: 0L,
                responseBody = bodyText.ifBlank { "{}" },
                responseHeaders = headersMap,
                enabled = enabled,
            ),
        )
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(space = 14.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        // Enable toggle row
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 2.dp),
                    modifier = Modifier
                        .weight(weight = 1f)
                        .padding(end = 12.dp),
                ) {
                    Text(
                        text = "Mock This Endpoint",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onSurface,
                    )
                    Text(
                        text = if (endpointMocks.isEmpty()) {
                            "Enable to configure a mocked response for this endpoint"
                        } else {
                            val active = endpointMocks.count { it.enabled }
                            "$active active • ${endpointMocks.size} mock(s) for this endpoint"
                        },
                        fontSize = 12.sp,
                        color = palette.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = if (hasExistingMocks) anyExistingEnabled else enabled,
                    onCheckedChange = { checked ->
                        if (hasExistingMocks) {
                            val target = if (checked) {
                                endpointMocks.firstOrNull { !it.enabled } ?: endpointMocks.first()
                            } else {
                                endpointMocks.firstOrNull { it.enabled } ?: endpointMocks.first()
                            }
                            if (onRequestToggleRule != null) {
                                onRequestToggleRule(target, checked)
                            } else {
                                onToggleExisting?.invoke(target.id)
                            }
                        } else {
                            enabled = checked
                        }
                    },
                )
            }
            HorizontalDivider(
                thickness = 1.dp,
                color = palette.outlineVariant.copy(alpha = 0.6f),
            )
        }

        // Saved mocks list for this endpoint (supports multiple mocks, 1 active at a time)
        if (endpointMocks.isNotEmpty()) {
            Column(
                verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Mocks for this endpoint (${endpointMocks.size})",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onSurfaceVariant,
                    )
                    if (onAddAnotherMock != null) {
                        TextButton(
                            onClick = onAddAnotherMock,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = palette.primary,
                                modifier = Modifier
                                    .padding(end = 4.dp)
                                    .size(size = 14.dp),
                            )
                            Text(
                                text = "New mock",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.primary,
                            )
                        }
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    endpointMocks.forEach { rule ->
                        val statusColor = if (!rule.enabled) {
                            palette.onSurfaceVariant
                        } else {
                            when {
                                rule.statusCode in 200..299 -> palette.success
                                rule.statusCode in 400..499 -> palette.warning
                                rule.statusCode >= 500 -> palette.error
                                else -> palette.onSurfaceVariant
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(size = 8.dp),
                            color = if (rule.enabled) palette.surface else palette.surfaceContainerLow,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (rule.enabled) {
                                    palette.primary.copy(alpha = 0.5f)
                                } else {
                                    palette.outlineVariant.copy(alpha = 0.6f)
                                },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = onEditRule != null) {
                                    onEditRule?.invoke(rule)
                                },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(space = 10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = rule.statusCode.toString(),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = statusColor,
                                    modifier = Modifier.width(width = 36.dp),
                                )
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(space = 2.dp),
                                    modifier = Modifier.weight(weight = 1f),
                                ) {
                                    Text(
                                        text = "${rule.method} ${rule.pathPattern}",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "Delay ${rule.delayMs} ms • ${
                                            AppTraceFormat.bytes(
                                                size = rule.responseBody.length.toLong()
                                            )
                                        } • ${if (rule.enabled) "Active" else "Paused"}",
                                        fontSize = 11.sp,
                                        color = palette.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = rule.enabled,
                                    onCheckedChange = { wantEnabled ->
                                        if (onRequestToggleRule != null) {
                                            onRequestToggleRule(rule, wantEnabled)
                                        } else {
                                            onToggleExisting?.invoke(rule.id)
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        // Inline prefilled editor shown only when NO mocks exist yet and the switch is enabled
        AnimatedVisibility(
            visible = !hasExistingMocks && enabled,
            modifier = Modifier
                .fillMaxWidth()
                .weight(weight = 1f),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(space = 14.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                val sectionLabels = listOf("Match", "Headers", "Body")
                var activeSection by remember(key1 = log.id) { mutableIntStateOf(value = 0) }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    sectionLabels.forEachIndexed { idx, label ->
                        val selected = activeSection == idx
                        Surface(
                            shape = RoundedCornerShape(size = 8.dp),
                            color = if (selected) palette.primary else palette.surfaceContainerLow,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) palette.primary else palette.outlineVariant,
                            ),
                            modifier = Modifier
                                .clip(shape = RoundedCornerShape(size = 8.dp))
                                .clickable { activeSection = idx },
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) palette.onPrimary else palette.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                if (activeSection == 0) {
                // Matched Path
                Column(verticalArrangement = Arrangement.spacedBy(space = 4.dp)) {
                    Text(
                        text = "Matched Path",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onSurfaceVariant,
                    )
                    Text(
                        text = "${log.method} $endpointPath",
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        color = palette.onSurface,
                    )
                }

                // Compact Status Code & Delay row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                        modifier = Modifier.weight(weight = 1f),
                    ) {
                        Text(
                            text = "HTTP Status",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.onSurfaceVariant,
                        )
                        CompactMockInput(
                            value = statusText,
                            onValueChange = {
                                statusText = it.filter { ch -> ch.isDigit() }.take(n = 3)
                            },
                            placeholder = "200",
                            palette = palette,
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                        modifier = Modifier.weight(weight = 1f),
                    ) {
                        Text(
                            text = "Delay (ms)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.onSurfaceVariant,
                        )
                        CompactMockInput(
                            value = delayText,
                            onValueChange = {
                                delayText = it.filter { ch -> ch.isDigit() }.take(n = 6)
                            },
                            placeholder = "0",
                            palette = palette,
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                }

                if (activeSection == 1) {
                // Compact Editable Response Headers
                Column(verticalArrangement = Arrangement.spacedBy(space = 8.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Mock Response Headers",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.onSurfaceVariant,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clickable { headerRows.add("" to "") }
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = palette.primary,
                                modifier = Modifier.size(size = 16.dp),
                            )
                            Text(
                                text = "Add header",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.primary,
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(space = 6.dp)) {
                        headerRows.forEachIndexed { index, pair ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(intrinsicSize = IntrinsicSize.Min),
                            ) {
                                CompactMockInput(
                                    value = pair.first,
                                    onValueChange = { headerRows[index] = it to pair.second },
                                    placeholder = "Header-Name",
                                    palette = palette,
                                    singleLine = false,
                                    modifier = Modifier
                                        .weight(weight = 1f)
                                        .fillMaxHeight(),
                                )
                                CompactMockInput(
                                    value = pair.second,
                                    onValueChange = { headerRows[index] = pair.first to it },
                                    placeholder = "Value",
                                    palette = palette,
                                    singleLine = false,
                                    modifier = Modifier
                                        .weight(weight = 1f)
                                        .fillMaxHeight(),
                                )
                                IconButton(
                                    onClick = { headerRows.removeAt(index = index) },
                                    modifier = Modifier.size(size = 28.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Remove header",
                                        tint = palette.onSurfaceVariant,
                                        modifier = Modifier.size(size = 16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                }

                if (activeSection == 2) {
                // Editable Mock JSON Body (always editable + Format button + full-height scrollable card)
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(weight = 1f),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = when (bodyFormat) {
                                DetailMockBodyFormat.JSON -> "application/json"
                                DetailMockBodyFormat.TEXT -> "text/plain"
                                DetailMockBodyFormat.XML -> "application/xml"
                                DetailMockBodyFormat.HTML -> "text/html"
                                DetailMockBodyFormat.EMPTY -> "No Content"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.onSurface,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(space = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val formattedBody = remember(key1 = bodyText) {
                                if (bodyFormat == DetailMockBodyFormat.JSON && !isLargeMockBody && bodyText.isNotBlank()) {
                                    formatPrettyJsonOrRaw(raw = bodyText).takeIf { it != bodyText }
                                } else {
                                    null
                                }
                            }
                            if (bodyFormat == DetailMockBodyFormat.JSON && parsedBodyJson != null && !isLargeMockBody) {
                                val canFormat = formattedBody != null
                                Text(
                                    text = "Format",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (canFormat) {
                                        palette.primary
                                    } else {
                                        palette.onSurfaceVariant.copy(alpha = 0.4f)
                                    },
                                    modifier = Modifier
                                        .clip(shape = RoundedCornerShape(size = 6.dp))
                                        .clickable(enabled = canFormat) {
                                            if (formattedBody != null) {
                                                bodyText = formattedBody
                                            }
                                        }
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }

                    CommonFormatPillRow(
                        items = DetailMockBodyFormat.entries,
                        selected = bodyFormat,
                        labelOf = { it.label },
                        palette = palette,
                        onSelect = { fmt ->
                            val previousFormat = bodyFormat
                            if (fmt == DetailMockBodyFormat.EMPTY) {
                                if (previousFormat != DetailMockBodyFormat.EMPTY) {
                                    if (bodyText.isNotBlank()) {
                                        lastNonEmptyBody = bodyText
                                    }
                                    if (statusText.isNotBlank() && statusText != "204") {
                                        lastNonEmptyStatus = statusText
                                    }
                                }
                                bodyText = ""
                                statusText = "204"
                            } else {
                                val restoredBody =
                                    if (previousFormat == DetailMockBodyFormat.EMPTY && bodyText.isBlank()) {
                                        if (statusText == "204") {
                                            statusText = lastNonEmptyStatus
                                        }
                                        lastNonEmptyBody
                                    } else {
                                        bodyText
                                    }
                                bodyText = if (fmt == DetailMockBodyFormat.JSON && restoredBody.length <= 50_000) {
                                    formatPrettyJsonOrRaw(raw = restoredBody)
                                        .ifBlank { "{}" }
                                } else {
                                    restoredBody
                                }
                            }
                            bodyFormat = fmt
                        },
                    )

                    CommonPagedBodyEditor(
                        value = bodyText,
                        onValueChange = { incoming ->
                            if (bodyFormat == DetailMockBodyFormat.EMPTY && incoming.isNotEmpty()) {
                                bodyFormat = DetailMockBodyFormat.TEXT
                            }
                            bodyText = incoming
                        },
                        palette = palette,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(weight = 1f),
                    )
                }
                }
            }
        }
    }
}

private enum class DetailMockBodyFormat(val label: String) {
    JSON(label = "JSON"),
    TEXT(label = "Text"),
    XML(label = "XML"),
    HTML(label = "HTML"),
    EMPTY(label = "Empty"),
}

private fun formatPrettyJsonOrRaw(raw: String): String {
    if (raw.length > 50_000) return raw
    val parsed = parseJsonIfValid(raw = raw) ?: return raw
    return prettyJsonFormatter.encodeToString(
        serializer = JsonElement.serializer(),
        value = parsed,
    )
}

@Composable
private fun CompactMockInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
) {
    Surface(
        shape = RoundedCornerShape(size = 8.dp),
        color = palette.surface,
        border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
        modifier = if (singleLine) modifier.height(height = 36.dp) else modifier.heightIn(min = 36.dp),
    ) {
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = if (singleLine) 0.dp else 8.dp),
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    color = palette.onSurfaceVariant.copy(alpha = 0.6f),
                    maxLines = 1,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = singleLine,
                textStyle = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = palette.onSurface,
                ),
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                cursorBrush = SolidColor(value = palette.primary),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private val previewMockLog = NetworkLog(
    id = "mock-preview-1",
    method = "POST",
    url = "https://apigw.example.com/oauth2/token",
    requestTimeMillis = 1_797_901_700_000L,
    statusCode = 200,
    contentType = "application/json",
    responseBody = """{"status":true,"token_type":"Bearer","expires_in":3600}""",
)

@Preview(name = "Mock — New Rule (Light)", showBackground = true, widthDp = 390, heightDp = 560)
@Composable
private fun DetailMockNewRuleLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        Box(
            modifier = Modifier
                .background(color = LocalAppTracePalette.current.surface)
                .padding(all = 16.dp),
        ) {
            DetailMockTabContent(
                log = previewMockLog,
                endpointPath = "/oauth2/token",
                existingRule = null,
                palette = LocalAppTracePalette.current,
                onDraftChanged = {},
            )
        }
    }
}

@Preview(name = "Mock — Existing Rule (Dark)", showBackground = true, widthDp = 390, heightDp = 560)
@Composable
private fun DetailMockExistingRuleDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        Box(
            modifier = Modifier
                .background(color = LocalAppTracePalette.current.surface)
                .padding(all = 16.dp),
        ) {
            DetailMockTabContent(
                log = previewMockLog,
                endpointPath = "/oauth2/token",
                existingRule = MockRule(
                    id = "r1",
                    method = "POST",
                    pathPattern = "/oauth2/token",
                    statusCode = 406,
                    delayMs = 150L,
                    responseBody = """{"status":false,"message":"Mocked"}""",
                ),
                palette = LocalAppTracePalette.current,
                onDraftChanged = {},
                onToggleExisting = {},
            )
        }
    }
}

@Preview(
    name = "Mock — Empty Body & No Headers (Light)",
    showBackground = true,
    widthDp = 390,
    heightDp = 520
)
@Composable
private fun DetailMockEmptyLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        Box(
            modifier = Modifier
                .background(color = LocalAppTracePalette.current.surface)
                .padding(all = 16.dp),
        ) {
            DetailMockTabContent(
                log = previewMockLog.copy(responseBody = null),
                endpointPath = "/session",
                existingRule = MockRule(
                    id = "r-empty",
                    method = "DELETE",
                    pathPattern = "/session",
                    statusCode = 204,
                    delayMs = 0L,
                    responseBody = "",
                    responseHeaders = emptyMap(),
                    enabled = false,
                ),
                palette = LocalAppTracePalette.current,
                onDraftChanged = {},
                onToggleExisting = {},
            )
        }
    }
}

@Preview(
    name = "Mock — Large JSON Response (Dark)",
    showBackground = true,
    widthDp = 390,
    heightDp = 620
)
@Composable
private fun DetailMockLargeJsonDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        Box(
            modifier = Modifier
                .background(color = LocalAppTracePalette.current.surface)
                .padding(all = 16.dp),
        ) {
            DetailMockTabContent(
                log = previewMockLog.copy(
                    responseBody = """{"status":true,"totalCount":3,"items":[{"id":"POQ-1","name":"4G Unlimited","price":499},{"id":"POQ-2","name":"Voice Combo","price":149},{"id":"POQ-3","name":"Roaming Pack","price":999}]}""",
                ),
                endpointPath = "/catalog",
                existingRule = null,
                palette = LocalAppTracePalette.current,
                onDraftChanged = {},
            )
        }
    }
}
