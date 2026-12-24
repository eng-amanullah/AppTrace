package com.apptrace.feature.detail.network.composable

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.MockRule
import com.apptrace.domain.model.NetworkLog
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import java.util.UUID
import kotlin.math.abs

/**
 * Compact inline endpoint Mock editor tab matching `code copy 4.html` 1:1.
 * Save & Delete actions are rendered in the pinned bottom bar of [NetworkDetailContent].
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
    modifier: Modifier = Modifier,
) {
    val hasExistingMocks = endpointMocks.isNotEmpty()
    val anyExistingEnabled = endpointMocks.any { it.enabled }
    val ruleId = remember(key1 = existingRule?.id, key2 = endpointPath) {
        existingRule?.id ?: UUID.randomUUID().toString()
    }
    var enabled by remember(key1 = ruleId, key2 = existingRule?.enabled, key3 = hasExistingMocks) {
        mutableStateOf(value = if (hasExistingMocks) anyExistingEnabled else false)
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
        mutableStateOf(value = formatPrettyJsonOrRaw(raw = raw))
    }
    val parsedBodyJson = remember(key1 = bodyText) {
        parseJsonIfValid(raw = bodyText)
    }
    var showTreeView by remember(key1 = ruleId) {
        mutableStateOf(value = false)
    }
    val collapsedNodes = remember(key1 = ruleId) {
        mutableStateMapOf<String, Boolean>()
    }
    val allContainerPaths = remember(key1 = parsedBodyJson) {
        val list = mutableListOf<String>()
        if (parsedBodyJson != null) {
            collectContainerPaths(element = parsedBodyJson, path = "$", out = list)
        }
        list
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
                                        text = "Delay ${rule.delayMs} ms • ${AppTraceFormat.bytes(size = rule.responseBody.toByteArray().size.toLong())} • ${if (rule.enabled) "Active" else "Paused"}",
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
        AnimatedVisibility(visible = !hasExistingMocks && enabled) {
            Column(
                verticalArrangement = Arrangement.spacedBy(space = 14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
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
                    onValueChange = { statusText = it.filter { ch -> ch.isDigit() }.take(n = 3) },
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
                    onValueChange = { delayText = it.filter { ch -> ch.isDigit() }.take(n = 6) },
                    placeholder = "0",
                    palette = palette,
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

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
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        CompactMockInput(
                            value = pair.first,
                            onValueChange = { headerRows[index] = it to pair.second },
                            placeholder = "Header-Name",
                            palette = palette,
                            modifier = Modifier.weight(weight = 1f),
                        )
                        CompactMockInput(
                            value = pair.second,
                            onValueChange = { headerRows[index] = pair.first to it },
                            placeholder = "Value",
                            palette = palette,
                            modifier = Modifier.weight(weight = 1f),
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

        // Editable Mock JSON Body (pretty JSON + auto-pretty on paste + Tree/Edit toggle)
        Column(verticalArrangement = Arrangement.spacedBy(space = 8.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Mock JSON Body",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.onSurfaceVariant,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(space = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (parsedBodyJson != null) {
                        Text(
                            text = if (showTreeView) {
                                if (anyCollapsed) "Expand all" else "Collapse all"
                            } else {
                                "Format"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.primary,
                            modifier = Modifier.clickable {
                                if (showTreeView) {
                                    if (anyCollapsed) {
                                        collapsedNodes.clear()
                                    } else {
                                        allContainerPaths.forEach { path ->
                                            if (path != "$") collapsedNodes[path] = true
                                        }
                                    }
                                } else {
                                    bodyText = formatPrettyJsonOrRaw(raw = bodyText)
                                }
                            },
                        )
                        Row(
                            modifier = Modifier.clip(shape = RoundedCornerShape(size = 8.dp)),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(
                                    topStart = 8.dp,
                                    bottomStart = 8.dp,
                                    topEnd = 0.dp,
                                    bottomEnd = 0.dp,
                                ),
                                color = if (!showTreeView) palette.primary else palette.surface,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (!showTreeView) palette.primary else palette.outlineVariant,
                                ),
                                modifier = Modifier.clickable { showTreeView = false },
                            ) {
                                Text(
                                    text = "Edit",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (!showTreeView) palette.onPrimary else palette.onSurfaceVariant,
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
                                color = if (showTreeView) palette.primary else palette.surface,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (showTreeView) palette.primary else palette.outlineVariant,
                                ),
                                modifier = Modifier.clickable { showTreeView = true },
                            ) {
                                Text(
                                    text = "Tree",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (showTreeView) palette.onPrimary else palette.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (showTreeView && parsedBodyJson != null) {
                Surface(
                    shape = RoundedCornerShape(size = 8.dp),
                    color = palette.surfaceContainerLow,
                    border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(all = 12.dp),
                    ) {
                        val rootSummary = when (parsedBodyJson) {
                            is JsonObject -> "{ ${parsedBodyJson.size} keys }"
                            is JsonArray -> "[ ${parsedBodyJson.size} objects ]"
                            else -> ""
                        }
                        if (rootSummary.isNotEmpty()) {
                            Text(
                                text = rootSummary,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                color = palette.onSurfaceVariant,
                            )
                        }
                        JsonTreeNode(
                            keyName = null,
                            element = parsedBodyJson,
                            path = "$",
                            depth = 0,
                            isLast = true,
                            collapsedNodes = collapsedNodes,
                            searchQuery = "",
                            palette = palette,
                        )
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(size = 8.dp),
                    color = palette.surfaceContainerLow,
                    border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    BasicTextField(
                        value = bodyText,
                        onValueChange = { incoming ->
                            // Auto-prettify pasted JSON payloads immediately.
                            bodyText = if (abs(n = incoming.length - bodyText.length) > 1) {
                                formatPrettyJsonOrRaw(raw = incoming)
                            } else {
                                incoming
                            }
                        },
                        textStyle = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            color = palette.onSurface,
                        ),
                        cursorBrush = SolidColor(value = palette.primary),
                        minLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(all = 12.dp),
                    )
                }
            }
        }
            }
        }
    }
}

private fun formatPrettyJsonOrRaw(raw: String): String {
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
) {
    Surface(
        shape = RoundedCornerShape(size = 8.dp),
        color = palette.surface,
        border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
        modifier = modifier.height(height = 36.dp),
    ) {
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp),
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
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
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

@Preview(name = "Mock — Empty Body & No Headers (Light)", showBackground = true, widthDp = 390, heightDp = 520)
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

@Preview(name = "Mock — Large JSON Response (Dark)", showBackground = true, widthDp = 390, heightDp = 620)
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
