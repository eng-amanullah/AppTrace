package com.apptrace.feature.detail.network.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.extensions.countMatchesIgnoreCase
import com.apptrace.core.format.AppTraceFormat
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonScaffold
import com.apptrace.core.ui.common.CommonSearchField
import com.apptrace.core.ui.common.CommonShareSheet
import com.apptrace.core.ui.common.HeaderUnderlineTabBar
import com.apptrace.core.ui.components.MockConflictBottomSheet
import com.apptrace.core.ui.components.MockRuleGroupCard
import com.apptrace.core.ui.components.findConflictingActiveMocks
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.export.HarFormatter
import com.apptrace.domain.model.AppTraceInterfaceMode
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.MockRule
import com.apptrace.domain.model.NetworkLog
import com.apptrace.feature.detail.network.composable.CurlTabContent
import com.apptrace.feature.detail.network.composable.DetailMockHeaderCard
import com.apptrace.feature.detail.network.composable.DetailMockTabContent
import com.apptrace.feature.detail.network.composable.overviewTabContent
import com.apptrace.feature.detail.network.composable.payloadTabContent
import com.apptrace.feature.detail.network.contract.NetworkDetailState
import com.apptrace.feature.detail.network.contract.NetworkDetailEvent
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.utils.PreviewSampleData
import kotlinx.coroutines.launch

/**
 * Pure stateless UI for the Network Detail screen.
 * Receives immutable [NetworkDetailState] and emits [NetworkDetailEvent] / [InspectorIntent].
 */
@Composable
fun NetworkDetailContent(
    log: NetworkLog,
    state: NetworkDetailState,
    initialTabIndex: Int = 0,
    interfaceMode: AppTraceInterfaceMode,
    endpointPath: String,
    endpointMocks: List<MockRule>,
    groupedMocks: List<List<MockRule>>,
    activeMockCount: Int,
    shareText: String,
    curl: String,
    palette: AppTracePalette,
    onTabChanged: (Int) -> Unit = {},
    onEvent: (NetworkDetailEvent) -> Unit,
    onIntent: (InspectorIntent) -> Unit,
) {
    val classicModeEnabled = false
    val canShare = shareText.isNotBlank()
    val tabs = listOf(
        stringResource(id = R.string.apptrace_detail_tab_overview),
        stringResource(id = R.string.apptrace_detail_tab_request),
        stringResource(id = R.string.apptrace_detail_tab_response),
        if (endpointMocks.isNotEmpty()) {
            "${stringResource(id = R.string.apptrace_detail_tab_mock)} (${endpointMocks.size})"
        } else {
            stringResource(id = R.string.apptrace_detail_tab_mock)
        },
    )
    val pagerState = rememberPagerState(
        initialPage = initialTabIndex.coerceIn(minimumValue = 0, maximumValue = tabs.lastIndex),
        pageCount = { tabs.size },
    )
    LaunchedEffect(key1 = pagerState.currentPage) {
        onTabChanged(pagerState.currentPage)
    }
    val scope = rememberCoroutineScope()
    val existingEndpointRule = remember(key1 = endpointMocks) {
        endpointMocks.firstOrNull { it.enabled } ?: endpointMocks.firstOrNull()
    }
    var mockDraft by remember(key1 = existingEndpointRule?.id, key2 = endpointPath) {
        mutableStateOf<MockRule?>(value = existingEndpointRule)
    }
    var inlineMockEnabled by remember(key1 = existingEndpointRule?.id, key2 = endpointPath) {
        mutableStateOf(value = existingEndpointRule?.enabled ?: false)
    }
    var pendingMockConflict by remember {
        mutableStateOf<Triple<MockRule, List<MockRule>, Boolean>?>(value = null)
    }

    val headerIconTint = if (palette.isDark) palette.onSurface else palette.onPrimary
    CommonScaffold(
        title = "${log.method} ${log.path}",
        subtitle = log.host,
        palette = palette,
        subtitleLeading = {
            Icon(
                imageVector = if (log.isHttps) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                contentDescription = null,
                tint = if (log.isHttps) {
                    if (palette.isDark) palette.success else palette.onPrimary
                } else {
                    palette.warning
                },
                modifier = Modifier.size(size = 12.dp),
            )
        },
        onBackClick = { onIntent(InspectorIntent.PopRoute) },
        actions = {
            var showMoreMenu by remember { mutableStateOf(value = false) }
            IconButton(
                onClick = { onEvent(NetworkDetailEvent.ToggleSearch) },
                modifier = Modifier.size(size = 40.dp),
            ) {
                Icon(
                    imageVector = if (state.showSearch) Icons.Rounded.Close else Icons.Rounded.Search,
                    contentDescription = stringResource(id = R.string.apptrace_action_search),
                    tint = headerIconTint,
                    modifier = Modifier.size(size = 20.dp),
                )
            }
            IconButton(
                onClick = { showMoreMenu = true },
                modifier = Modifier.size(size = 40.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "More actions",
                    tint = headerIconTint,
                    modifier = Modifier.size(size = 20.dp),
                )
            }
            DropdownMenu(
                expanded = showMoreMenu,
                onDismissRequest = { showMoreMenu = false },
            ) {
                DropdownMenuItem(
                    text = { Text(text = stringResource(id = R.string.apptrace_action_copy_curl)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(size = 18.dp),
                        )
                    },
                    onClick = {
                        showMoreMenu = false
                        onEvent(NetworkDetailEvent.CopyCurl(log = log, onIntent = onIntent))
                    },
                )
                DropdownMenuItem(
                    text = { Text(text = stringResource(id = R.string.apptrace_action_share)) },
                    enabled = canShare,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            modifier = Modifier.size(size = 18.dp),
                        )
                    },
                    onClick = {
                        showMoreMenu = false
                        onEvent(NetworkDetailEvent.OpenShareSheet)
                    },
                )
            }
        },
        headerBottomContent = {
            HeaderUnderlineTabBar(
                tabs = tabs,
                selectedIndex = pagerState.currentPage,
                palette = palette,
                onTabSelected = { idx -> scope.launch { pagerState.animateScrollToPage(page = idx) } },
            )
        },
        bottomBar = {
            if (pagerState.currentPage == 3 && endpointMocks.isEmpty() && inlineMockEnabled) {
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Button(
                            onClick = {
                                mockDraft?.let { rule ->
                                    if (rule.enabled) {
                                        val conflicts = findConflictingActiveMocks(
                                            target = rule,
                                            allRules = endpointMocks,
                                        )
                                        if (conflicts.isNotEmpty()) {
                                            pendingMockConflict = Triple(rule, conflicts, true)
                                        } else {
                                            onIntent(InspectorIntent.AddMockRule(rule = rule))
                                        }
                                    } else {
                                        onIntent(InspectorIntent.AddMockRule(rule = rule))
                                    }
                                }
                            },
                            enabled = mockDraft?.let { rule ->
                                rule.pathPattern.isNotBlank() &&
                                    rule.method.isNotBlank() &&
                                    rule.statusCode in 100..599 &&
                                    rule.delayMs >= 0L
                            } == true,
                            shape = RoundedCornerShape(size = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.primary,
                                contentColor = palette.onPrimary,
                            ),
                            contentPadding = PaddingValues(vertical = 10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(text = stringResource(id = R.string.apptrace_save_rule))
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
            AnimatedVisibility(visible = state.showSearch) {
                var activeMatchIndex by remember(key1 = state.searchQuery, key2 = pagerState.currentPage) {
                    mutableIntStateOf(value = 0)
                }
                val searchableText = remember(key1 = log, key2 = pagerState.currentPage) {
                    when (pagerState.currentPage) {
                        1 -> buildString {
                            log.requestHeaders.forEach { (k, v) -> appendLine("$k: $v") }
                            log.requestBody?.let { append(it) }
                        }
                        2 -> buildString {
                            log.responseHeaders.forEach { (k, v) -> appendLine("$k: $v") }
                            log.responseBody?.let { append(it) }
                            log.error?.let { append(it) }
                        }
                        else -> log.toShareText()
                    }
                }
                val matchCount = remember(key1 = searchableText, key2 = state.searchQuery) {
                    if (state.searchQuery.isBlank()) 0
                    else searchableText.countMatchesIgnoreCase(query = state.searchQuery)
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(color = palette.surface),
                ) {
                    CommonSearchField(
                        value = state.searchQuery,
                        onValueChange = { onEvent(NetworkDetailEvent.UpdateSearchQuery(query = it)) },
                        placeholder = stringResource(id = R.string.apptrace_detail_search_hint),
                        palette = palette,
                        autoFocus = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
                    )
                    if (state.searchQuery.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = if (matchCount > 0) {
                                    "${activeMatchIndex + 1} / $matchCount matches"
                                } else {
                                    "0 matches"
                                },
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (matchCount > 0) palette.primary else palette.onSurfaceVariant,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
                            ) {
                                IconButton(
                                    onClick = {
                                        if (matchCount > 0) {
                                            activeMatchIndex = (activeMatchIndex - 1 + matchCount) % matchCount
                                        }
                                    },
                                    enabled = matchCount > 0,
                                    modifier = Modifier.size(size = 32.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowUp,
                                        contentDescription = "Previous match",
                                        tint = if (matchCount > 0) {
                                            palette.onSurface
                                        } else {
                                            palette.onSurfaceVariant.copy(alpha = 0.4f)
                                        },
                                        modifier = Modifier.size(size = 20.dp),
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (matchCount > 0) {
                                            activeMatchIndex = (activeMatchIndex + 1) % matchCount
                                        }
                                    },
                                    enabled = matchCount > 0,
                                    modifier = Modifier.size(size = 32.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "Next match",
                                        tint = if (matchCount > 0) {
                                            palette.onSurface
                                        } else {
                                            palette.onSurfaceVariant.copy(alpha = 0.4f)
                                        },
                                        modifier = Modifier.size(size = 20.dp),
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = palette.outlineVariant.copy(alpha = 0.6f),
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(weight = 1f),
            ) { page ->
                LazyColumn(
                    contentPadding = PaddingValues(all = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(space = 12.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    when (page) {
                        0 -> overviewTabContent(
                            log = log,
                            palette = palette,
                            onIntent = onIntent,
                            canShare = canShare,
                            onOpenShare = { onEvent(NetworkDetailEvent.OpenShareSheet) },
                            classicMode = classicModeEnabled,
                        )

                        1 -> payloadTabContent(
                            label = "Request",
                            headers = log.requestHeaders,
                            body = log.requestBody,
                            error = null,
                            searchQuery = state.searchQuery,
                            palette = palette,
                            onIntent = onIntent,
                            classicMode = classicModeEnabled,
                            onNavigateToTab = { idx ->
                                scope.launch { pagerState.animateScrollToPage(page = idx) }
                            },
                        )

                        2 -> payloadTabContent(
                            label = "Response",
                            headers = log.responseHeaders,
                            body = log.responseBody,
                            error = log.error,
                            searchQuery = state.searchQuery,
                            palette = palette,
                            onIntent = onIntent,
                            classicMode = classicModeEnabled,
                            onNavigateToTab = { idx ->
                                scope.launch { pagerState.animateScrollToPage(page = idx) }
                            },
                        )

                        3 -> {
                            item(key = "detail_mock_editor") {
                                DetailMockTabContent(
                                    log = log,
                                    endpointPath = endpointPath,
                                    existingRule = existingEndpointRule,
                                    endpointMocks = endpointMocks,
                                    palette = palette,
                                    onDraftChanged = { draft -> mockDraft = draft },
                                    onEnabledChanged = { enabled -> inlineMockEnabled = enabled },
                                    onToggleExisting = { id ->
                                        onEvent(
                                            NetworkDetailEvent.ToggleMock(
                                                id = id,
                                                onIntent = onIntent,
                                            ),
                                        )
                                    },
                                    onRequestToggleRule = { rule, wantEnabled ->
                                        if (wantEnabled) {
                                            val conflicts = findConflictingActiveMocks(
                                                target = rule,
                                                allRules = endpointMocks,
                                            )
                                            if (conflicts.isNotEmpty()) {
                                                pendingMockConflict = Triple(rule, conflicts, false)
                                            } else {
                                                onEvent(
                                                    NetworkDetailEvent.ToggleMock(
                                                        id = rule.id,
                                                        onIntent = onIntent,
                                                    ),
                                                )
                                            }
                                        } else {
                                            onEvent(
                                                NetworkDetailEvent.ToggleMock(
                                                    id = rule.id,
                                                    onIntent = onIntent,
                                                ),
                                            )
                                        }
                                    },
                                    onEditRule = { rule ->
                                        onEvent(NetworkDetailEvent.EditMock(rule = rule, onIntent = onIntent))
                                    },
                                    onAddAnotherMock = {
                                        onEvent(NetworkDetailEvent.CreateMockFromResponse(log = log, onIntent = onIntent))
                                    },
                                )
                            }
                        }

                        4 -> {
                            item {
                                DetailMockHeaderCard(
                                    method = log.method,
                                    endpointPath = endpointPath,
                                    totalCount = endpointMocks.size,
                                    activeCount = activeMockCount,
                                    palette = palette,
                                    onCreateMock = {
                                        onEvent(NetworkDetailEvent.CreateMockFromResponse(log = log, onIntent = onIntent))
                                    },
                                )
                            }
                            groupedMocks.forEach { rules ->
                                val matchesThisRequest = rules.any {
                                    it.matches(requestMethod = log.method, requestUrl = log.url)
                                }
                                item(
                                    key = "mock_group_${rules.first().pathPattern.trim().lowercase()}",
                                ) {
                                    MockRuleGroupCard(
                                        rules = rules,
                                        palette = palette,
                                        highlightMatch = matchesThisRequest,
                                        onEdit = { onEvent(NetworkDetailEvent.EditMock(rule = it, onIntent = onIntent)) },
                                        onToggle = { id -> onEvent(NetworkDetailEvent.ToggleMock(id = id, onIntent = onIntent)) },
                                        onDelete = { id -> onEvent(NetworkDetailEvent.DeleteMock(id = id, onIntent = onIntent)) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.showShareSheet) {
        CommonShareSheet(
            subtitle = "${log.method} ${log.path}",
            palette = palette,
            onDismissRequest = { onEvent(NetworkDetailEvent.DismissShareSheet) },
            onShareText = {
                onIntent(InspectorIntent.ShareText(subject = "${log.method} ${log.path}", text = shareText))
            },
            onShareCurl = {
                onEvent(NetworkDetailEvent.ShareCurl(log = log, onIntent = onIntent))
            },
            onShareFile = {
                onIntent(
                    InspectorIntent.ShareFile(
                        subject = "${log.method} ${log.path}",
                        fileName = AppTraceFormat.safeFilename(prefix = log.method, extension = "txt"),
                        mimeType = "text/plain",
                        content = shareText,
                    ),
                )
            },
            onShareHar = {
                onIntent(
                    InspectorIntent.ShareFile(
                        subject = "${log.method} ${log.path} (HAR)",
                        fileName = AppTraceFormat.safeFilename(prefix = log.method, extension = "har"),
                        mimeType = "application/json",
                        content = HarFormatter.toHar(logs = listOf(log)),
                    ),
                )
            },
        )
    }

    pendingMockConflict?.let { (targetRule, conflicts, isSaveAction) ->
        MockConflictBottomSheet(
            targetRule = targetRule,
            conflictingRules = conflicts,
            palette = palette,
            onSwitchToTarget = {
                conflicts.forEach { active ->
                    onEvent(NetworkDetailEvent.ToggleMock(id = active.id, onIntent = onIntent))
                }
                if (isSaveAction) {
                    onIntent(InspectorIntent.AddMockRule(rule = targetRule))
                } else {
                    onEvent(NetworkDetailEvent.ToggleMock(id = targetRule.id, onIntent = onIntent))
                }
            },
            onDismissRequest = { pendingMockConflict = null },
        )
    }
}

@Preview(name = "NetworkDetailContent — AppTrace", showBackground = true, widthDp = 412, heightDp = 760)
@Composable
private fun NetworkDetailContentAppTracePreview() {
    val log = PreviewSampleData.errorLog
    val mocks = PreviewSampleData.sampleMockRules
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        NetworkDetailContent(
            log = log,
            state = NetworkDetailState(),
            interfaceMode = AppTraceInterfaceMode.APPTRACE,
            endpointPath = log.path.substringBefore(delimiter = "?").trim(),
            endpointMocks = mocks,
            groupedMocks = mocks.groupBy { it.pathPattern }.values.toList(),
            activeMockCount = mocks.count { it.enabled },
            shareText = log.toShareText(),
            curl = log.toCurl(),
            palette = LocalAppTracePalette.current,
            onEvent = {},
            onIntent = {},
        )
    }
}

@Preview(name = "NetworkDetailContent — Chucker Classic", showBackground = true, widthDp = 412, heightDp = 760)
@Composable
private fun NetworkDetailContentChuckerClassicPreview() {
    val log = PreviewSampleData.errorLog
    val mocks = PreviewSampleData.sampleMockRules
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        NetworkDetailContent(
            log = log,
            state = NetworkDetailState(showSearch = true, searchQuery = "error"),
            interfaceMode = AppTraceInterfaceMode.CHUCKER_CLASSIC,
            endpointPath = log.path.substringBefore(delimiter = "?").trim(),
            endpointMocks = mocks,
            groupedMocks = mocks.groupBy { it.pathPattern }.values.toList(),
            activeMockCount = mocks.count { it.enabled },
            shareText = log.toShareText(),
            curl = log.toCurl(),
            palette = LocalAppTracePalette.current,
            onEvent = {},
            onIntent = {},
        )
    }
}
