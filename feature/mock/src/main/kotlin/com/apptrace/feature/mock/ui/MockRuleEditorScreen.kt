package com.apptrace.feature.mock.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Http
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.format.AppTraceFormat
import com.apptrace.core.ui.common.CommonEmptyState
import com.apptrace.core.ui.common.CommonScaffold
import com.apptrace.core.ui.common.HeaderUnderlineTabBar
import com.apptrace.core.ui.components.CommonJsonModeToggle
import com.apptrace.core.ui.components.CommonJsonTreeView
import com.apptrace.core.ui.components.MockConflictBottomSheet
import com.apptrace.core.ui.components.MockRuleEditorActions
import com.apptrace.core.ui.components.MockRuleHeaderInput
import com.apptrace.core.ui.components.findConflictingActiveMocks
import com.apptrace.core.ui.components.parseCommonJsonIfValid
import com.apptrace.core.ui.components.rememberMockRuleEditorFormState
import com.apptrace.core.ui.components.tryFormatCommonPrettyJson
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceInterfaceMode
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.MockRule
import kotlinx.coroutines.launch
import kotlin.math.abs

private enum class MockBodyFormat(val label: String) {
    JSON(label = "JSON"),
    PLAIN_TEXT(label = "Plain Text"),
    EMPTY(label = "Empty (204)"),
}

private fun tryBeautifyJson(raw: String): String? =
    tryFormatCommonPrettyJson(raw = raw)

/**
 * Full-screen Mock Rule editor matching `code copy 2.html` (Rule),
 * HTML 19 (Headers), and HTML 20 (Body) 1:1.
 */
@Composable
fun MockRuleEditorScreen(
    editingRule: MockRule?,
    palette: AppTracePalette,
    onDismiss: () -> Unit,
    onSave: (MockRule) -> Unit,
    onDelete: ((MockRule) -> Unit)? = null,
    onDisableRule: ((String) -> Unit)? = null,
    allRules: List<MockRule> = emptyList(),
    draft: MockRule? = null,
    interfaceMode: AppTraceInterfaceMode = AppTraceInterfaceMode.APPTRACE,
) {
    val state = rememberMockRuleEditorFormState(existingRule = editingRule, draft = draft)
    val pagerState = rememberPagerState(pageCount = { 3 })
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val tabs = listOf("Rule", "Headers", "Body")
    var enabled by remember(key1 = editingRule?.id) {
        mutableStateOf(value = editingRule?.enabled ?: false)
    }
    var pendingConflict by remember { mutableStateOf<Pair<MockRule, List<MockRule>>?>(value = null) }
    var stripRealHeaders by remember(key1 = editingRule?.id) {
        mutableStateOf(value = true)
    }
    var bodyFormat by remember(key1 = editingRule?.id) {
        mutableStateOf(
            value = when {
                state.body.value.isBlank() -> MockBodyFormat.EMPTY
                tryBeautifyJson(raw = state.body.value) != null -> MockBodyFormat.JSON
                else -> MockBodyFormat.PLAIN_TEXT
            },
        )
    }
    var lastNonEmptyBody by remember(key1 = editingRule?.id) {
        mutableStateOf(value = state.body.value)
    }
    var lastNonEmptyStatus by remember(key1 = editingRule?.id) {
        mutableStateOf(value = state.status.value.takeIf { it != "204" } ?: "200")
    }
    var showTreeView by remember(key1 = editingRule?.id) {
        mutableStateOf(value = false)
    }
    val collapsedNodes = remember(key1 = editingRule?.id) {
        mutableStateMapOf<String, Boolean>()
    }
    val parsedJsonElement = remember(key1 = state.body.value) {
        parseCommonJsonIfValid(raw = state.body.value)
    }

    val headerIconTint = if (palette.isDark) palette.onSurface else palette.onPrimary
    CommonScaffold(
        title = if (state.pattern.value.isBlank()) {
            "NEW MOCK • ${state.method.value}"
        } else {
            "MOCK • ${state.method.value} ${state.pattern.value}"
        },
        palette = palette,
        onBackClick = onDismiss,
        actions = {
            IconButton(
                onClick = {
                    if (editingRule != null) {
                        onDelete?.invoke(editingRule)
                    } else {
                        onDismiss()
                    }
                },
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = if (editingRule != null) "Delete mock rule" else "Discard draft",
                    tint = headerIconTint,
                    modifier = Modifier.size(size = 20.dp),
                )
            }
        },
        headerBottomContent = {
            HeaderUnderlineTabBar(
                tabs = tabs,
                selectedIndex = pagerState.currentPage,
                palette = palette,
                onTabSelected = { index ->
                    scope.launch { pagerState.animateScrollToPage(page = index) }
                },
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(color = palette.surface)
                    .navigationBarsPadding()
                    .imePadding(),
            ) {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = palette.outlineVariant,
                )
                MockRuleEditorActions(
                    existingRule = editingRule,
                    palette = palette,
                    state = state,
                    onDismiss = onDismiss,
                    onSave = { saved ->
                        val ruleToSave = saved.copy(enabled = enabled)
                        if (enabled) {
                            val conflicts = findConflictingActiveMocks(
                                target = ruleToSave,
                                allRules = allRules,
                            )
                            if (conflicts.isNotEmpty()) {
                                pendingConflict = ruleToSave to conflicts
                            } else {
                                onSave(ruleToSave)
                            }
                        } else {
                            onSave(ruleToSave)
                        }
                    },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }
        },
    ) { innerPadding ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .background(color = palette.surface)
                .padding(paddingValues = innerPadding),
        ) { page ->
            LazyColumn(
                contentPadding = PaddingValues(all = 16.dp),
                verticalArrangement = Arrangement.spacedBy(space = 16.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                when (page) {
                    // RULE TAB (code copy 2.html)
                    0 -> {
                        item(key = "rule_toggle") {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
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
                                            text = "Rule Enabled",
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.sp,
                                            color = palette.onSurface,
                                        )
                                        Text(
                                            text = "Intercept matching requests locally",
                                            fontSize = 12.sp,
                                            color = palette.onSurfaceVariant,
                                        )
                                    }
                                    Switch(
                                        checked = enabled,
                                        onCheckedChange = { enabled = it },
                                    )
                                }
                                HorizontalDivider(
                                    thickness = 1.dp,
                                    color = palette.outlineVariant.copy(alpha = 0.6f),
                                )
                            }
                        }

                        item(key = "rule_fields") {
                            Column(verticalArrangement = Arrangement.spacedBy(space = 12.dp)) {
                                Column(verticalArrangement = Arrangement.spacedBy(space = 6.dp)) {
                                    Text(
                                        text = "Method",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.onSurfaceVariant,
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(state = rememberScrollState()),
                                    ) {
                                        AppTraceConstants.MOCK_HTTP_METHODS.forEach { method ->
                                            val selected = state.method.value.equals(
                                                other = method,
                                                ignoreCase = true,
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(size = 8.dp),
                                                color = if (selected) palette.primary else palette.surfaceContainer,
                                                border = BorderStroke(
                                                    width = 1.dp,
                                                    color = if (selected) palette.primary else palette.outlineVariant,
                                                ),
                                                modifier = Modifier
                                                    .clip(shape = RoundedCornerShape(size = 8.dp))
                                                    .clickable { state.method.value = method },
                                            ) {
                                                Text(
                                                    text = method,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (selected) {
                                                        palette.onPrimary
                                                    } else {
                                                        palette.onSurfaceVariant
                                                    },
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                                LabeledCompactInput(
                                    label = "Path Pattern",
                                    value = state.pattern.value,
                                    onValueChange = { state.pattern.value = it },
                                    placeholder = "/api/v1/...",
                                    palette = palette,
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    LabeledCompactInput(
                                        label = "Status Code",
                                        value = state.status.value,
                                        onValueChange = { state.status.value = it.filter { ch -> ch.isDigit() }.take(n = 3) },
                                        placeholder = "200",
                                        palette = palette,
                                        keyboardType = KeyboardType.Number,
                                        modifier = Modifier.weight(weight = 1f),
                                    )
                                    LabeledCompactInput(
                                        label = "Latency Delay (ms)",
                                        value = state.delay.value,
                                        onValueChange = { state.delay.value = it.filter { ch -> ch.isDigit() }.take(n = 6) },
                                        placeholder = "0",
                                        palette = palette,
                                        keyboardType = KeyboardType.Number,
                                        modifier = Modifier.weight(weight = 1f),
                                    )
                                }
                            }
                        }
                    }

                    // HEADERS TAB (HTML 19)
                    1 -> {
                        item(key = "headers_bar") {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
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
                                            text = "Mocked Response Headers (${state.headers.size})",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.onSurface,
                                        )
                                        Text(
                                            text = "Overrides or appends headers on intercept",
                                            fontSize = 12.sp,
                                            color = palette.onSurfaceVariant,
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(size = 8.dp),
                                        color = palette.primary,
                                        modifier = Modifier
                                            .clip(shape = RoundedCornerShape(size = 8.dp))
                                            .clickable {
                                                state.headers.add(
                                                    MockRuleHeaderInput(key = "", value = ""),
                                                )
                                            },
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Add,
                                                contentDescription = null,
                                                tint = palette.onPrimary,
                                                modifier = Modifier.size(size = 16.dp),
                                            )
                                            Text(
                                                text = "Add",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = palette.onPrimary,
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(
                                    thickness = 1.dp,
                                    color = palette.outlineVariant.copy(alpha = 0.6f),
                                )
                            }
                        }

                        item(key = "headers_list") {
                            Column(verticalArrangement = Arrangement.spacedBy(space = 8.dp)) {
                                if (state.headers.isEmpty()) {
                                    CommonEmptyState(
                                        icon = Icons.Rounded.Http,
                                        title = "No Mocked Headers",
                                        subtitle = "Tap + Add above to override or append response headers.",
                                        palette = palette,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 16.dp),
                                    )
                                } else {
                                    state.headers.forEachIndexed { index, header ->
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            CompactEditorInput(
                                                value = header.key,
                                                onValueChange = {
                                                    state.headers[index] = header.copy(key = it)
                                                },
                                                placeholder = "Header-Name",
                                                palette = palette,
                                                modifier = Modifier.weight(weight = 1f),
                                            )
                                            CompactEditorInput(
                                                value = header.value,
                                                onValueChange = {
                                                    state.headers[index] = header.copy(value = it)
                                                },
                                                placeholder = "value",
                                                palette = palette,
                                                modifier = Modifier.weight(weight = 1f),
                                            )
                                            IconButton(
                                                onClick = { state.headers.removeAt(index = index) },
                                                modifier = Modifier.size(size = 28.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = "Remove header",
                                                    tint = palette.onSurfaceVariant,
                                                    modifier = Modifier.size(size = 18.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "headers_behavior") {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                HorizontalDivider(
                                    thickness = 1.dp,
                                    color = palette.outlineVariant.copy(alpha = 0.6f),
                                )
                                Text(
                                    text = "HEADER BEHAVIOR",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.4.sp,
                                    color = palette.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(space = 2.dp),
                                        modifier = Modifier
                                            .weight(weight = 1f)
                                            .padding(end = 12.dp),
                                    ) {
                                        Text(
                                            text = "Strip Real Server Headers",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.onSurface,
                                        )
                                        Text(
                                            text = "Return only the mocked headers listed above",
                                            fontSize = 12.sp,
                                            color = palette.onSurfaceVariant,
                                        )
                                    }
                                    Switch(
                                        checked = stripRealHeaders,
                                        onCheckedChange = { stripRealHeaders = it },
                                    )
                                }
                            }
                        }
                    }

                    // BODY TAB (HTML 20)
                    2 -> {
                        item(key = "body_tab_content") {
                            val currentBody = state.body.value
                            val isValidJson = remember(key1 = currentBody) {
                                tryBeautifyJson(raw = currentBody) != null
                            }
                            val byteSize = remember(key1 = currentBody) {
                                currentBody.toByteArray().size.toLong()
                            }

                            Column(
                                verticalArrangement = Arrangement.spacedBy(space = 12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                // Content-Type & Payload Meta Bar
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                                    ) {
                                        Text(
                                            text = when (bodyFormat) {
                                                MockBodyFormat.JSON -> "application/json"
                                                MockBodyFormat.PLAIN_TEXT -> "text/plain"
                                                MockBodyFormat.EMPTY -> "No Content"
                                            },
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.onSurface,
                                        )
                                        if (bodyFormat == MockBodyFormat.JSON) {
                                            Text(
                                                text = if (isValidJson) "• Valid JSON" else "• Invalid JSON",
                                                fontSize = 12.sp,
                                                fontFamily = FontFamily.Monospace,
                                                color = if (isValidJson) palette.success else palette.error,
                                            )
                                        }
                                    }
                                    Text(
                                        text = AppTraceFormat.bytes(size = byteSize),
                                        fontSize = 12.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = palette.onSurfaceVariant,
                                    )
                                }

                                // Format Selector Pills
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    MockBodyFormat.entries.forEach { fmt ->
                                        val selected = bodyFormat == fmt
                                        Surface(
                                            shape = CircleShape,
                                            color = if (selected) palette.primary else palette.surfaceContainer,
                                            modifier = Modifier
                                                .clip(shape = CircleShape)
                                                .clickable {
                                                    val previousFormat = bodyFormat
                                                    if (fmt == MockBodyFormat.EMPTY) {
                                                        if (previousFormat != MockBodyFormat.EMPTY) {
                                                            if (state.body.value.isNotBlank()) {
                                                                lastNonEmptyBody = state.body.value
                                                            }
                                                            if (state.status.value.isNotBlank() && state.status.value != "204") {
                                                                lastNonEmptyStatus = state.status.value
                                                            }
                                                        }
                                                        state.body.value = ""
                                                        state.status.value = "204"
                                                    } else {
                                                        val restoredBody = if (previousFormat == MockBodyFormat.EMPTY && state.body.value.isBlank()) {
                                                            if (state.status.value == "204") {
                                                                state.status.value = lastNonEmptyStatus
                                                            }
                                                            lastNonEmptyBody
                                                        } else {
                                                            state.body.value
                                                        }
                                                        state.body.value = if (fmt == MockBodyFormat.JSON) {
                                                            tryBeautifyJson(raw = restoredBody)
                                                                ?: restoredBody.ifBlank { "{}" }
                                                        } else {
                                                            restoredBody
                                                        }
                                                    }
                                                    bodyFormat = fmt
                                                },
                                        ) {
                                            Text(
                                                text = fmt.label,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (selected) palette.onPrimary else palette.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            )
                                        }
                                    }
                                }

                                // Editable Payload Header + Editor
                                Column(verticalArrangement = Arrangement.spacedBy(space = 6.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = "Mock Response Payload",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.onSurfaceVariant,
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                                        ) {
                                            if (parsedJsonElement != null) {
                                                CommonJsonModeToggle(
                                                    showTree = showTreeView,
                                                    palette = palette,
                                                    rawLabel = "Raw",
                                                    treeLabel = "Tree",
                                                    onSelectTree = { wantTree ->
                                                        showTreeView = wantTree
                                                        if (!wantTree) {
                                                            tryBeautifyJson(raw = state.body.value)?.let {
                                                                state.body.value = it
                                                            }
                                                        }
                                                    },
                                                )
                                            }
                                            TextButton(
                                                onClick = {
                                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                    cm?.setPrimaryClip(
                                                        ClipData.newPlainText("Mock Payload", state.body.value),
                                                    )
                                                    Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
                                                },
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.ContentCopy,
                                                    contentDescription = "Copy",
                                                    tint = palette.primary,
                                                    modifier = Modifier
                                                        .padding(end = 4.dp)
                                                        .size(size = 16.dp),
                                                )
                                                Text(
                                                    text = "Copy",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = palette.primary,
                                                )
                                            }
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(size = 8.dp),
                                        color = palette.surfaceContainerLow,
                                        border = BorderStroke(
                                            width = 1.dp,
                                            color = palette.outlineVariant,
                                        ),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        if (showTreeView && parsedJsonElement != null) {
                                            CommonJsonTreeView(
                                                element = parsedJsonElement,
                                                collapsedNodes = collapsedNodes,
                                                palette = palette,
                                                modifier = Modifier.padding(all = 12.dp),
                                            )
                                        } else {
                                            BasicTextField(
                                                value = state.body.value,
                                                onValueChange = { incoming ->
                                                    if (bodyFormat == MockBodyFormat.EMPTY && incoming.isNotEmpty()) {
                                                        bodyFormat = MockBodyFormat.PLAIN_TEXT
                                                    }
                                                    state.body.value = if (
                                                        bodyFormat == MockBodyFormat.JSON &&
                                                        abs(n = incoming.length - state.body.value.length) > 1
                                                    ) {
                                                        tryBeautifyJson(raw = incoming) ?: incoming
                                                    } else {
                                                        incoming
                                                    }
                                                    if (state.body.value.isNotBlank()) {
                                                        lastNonEmptyBody = state.body.value
                                                    }
                                                },
                                                textStyle = TextStyle(
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 12.sp,
                                                    lineHeight = 18.sp,
                                                    color = palette.onSurface,
                                                ),
                                                cursorBrush = SolidColor(value = palette.primary),
                                                minLines = 9,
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
            }
        }
    }

    pendingConflict?.let { (ruleToSave, conflicts) ->
        MockConflictBottomSheet(
            targetRule = ruleToSave,
            conflictingRules = conflicts,
            palette = palette,
            onSwitchToTarget = {
                conflicts.forEach { active ->
                    onDisableRule?.invoke(active.id)
                }
                onSave(ruleToSave)
            },
            onDismissRequest = { pendingConflict = null },
        )
    }
}

@Composable
private fun LabeledCompactInput(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(space = 4.dp),
        modifier = modifier,
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.onSurfaceVariant,
        )
        CompactEditorInput(
            value = value,
            onValueChange = onValueChange,
            placeholder = placeholder,
            palette = palette,
            keyboardType = keyboardType,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun CompactEditorInput(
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

@Preview(name = "MockRuleEditor — Light", showBackground = true, widthDp = 390, heightDp = 760)
@Composable
private fun MockRuleEditorLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        MockRuleEditorScreen(
            editingRule = MockRule(
                id = "m1",
                method = "POST",
                pathPattern = "/oauth2/token",
                statusCode = 406,
                delayMs = 320L,
                responseHeaders = mapOf(
                    "Content-Type" to "application/json;charset=UTF-8",
                    "X-AppTrace-Mock" to "true",
                ),
                responseBody = """{"status":false,"code":"406.101.002","message":"Invalid password"}""",
            ),
            palette = LocalAppTracePalette.current,
            onDismiss = {},
            onSave = {},
        )
    }
}

@Preview(name = "MockRuleEditor — Dark", showBackground = true, widthDp = 390, heightDp = 760)
@Composable
private fun MockRuleEditorDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        MockRuleEditorScreen(
            editingRule = null,
            palette = LocalAppTracePalette.current,
            onDismiss = {},
            onSave = {},
        )
    }
}
