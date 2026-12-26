package com.apptrace.feature.detail.network.ui

import com.apptrace.core.common.constants.AppTraceConstants

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.extensions.countMatchesIgnoreCase
import com.apptrace.core.format.AppTraceFormat
import com.apptrace.core.network.NetworkReplayClient
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.AppTraceMessageBus
import com.apptrace.core.ui.common.CommonScaffold
import com.apptrace.core.ui.common.CommonSearchField
import com.apptrace.core.ui.common.CommonShareSheet
import com.apptrace.core.ui.common.CommonTabBar
import com.apptrace.core.ui.common.CommonTabItem
import com.apptrace.core.ui.components.MockConflictBottomSheet
import com.apptrace.core.ui.components.MockRuleGroupCard
import com.apptrace.core.ui.components.findConflictingActiveMocks
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.export.HarFormatter
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.MockRule
import com.apptrace.domain.model.NetworkLog
import com.apptrace.feature.detail.network.composable.DetailFetchProgressBar
import com.apptrace.feature.detail.network.composable.DetailMockHeaderCard
import com.apptrace.feature.detail.network.composable.DetailMockSaveBar
import com.apptrace.feature.detail.network.composable.DetailMockTabContent
import com.apptrace.feature.detail.network.composable.PayloadTabScreen
import com.apptrace.feature.detail.network.composable.ReplayTabContent
import com.apptrace.feature.detail.network.composable.overviewTabContent
import com.apptrace.feature.detail.network.contract.NetworkDetailEvent
import com.apptrace.feature.detail.network.contract.NetworkDetailState
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.utils.PreviewSampleData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Pure stateless UI for the Network Detail screen.
 * Receives immutable [NetworkDetailState] and emits [NetworkDetailEvent] / [InspectorIntent].
 */
@Composable
fun NetworkDetailContent(
    log: NetworkLog,
    state: NetworkDetailState,
    initialTabIndex: Int = 0,
    endpointPath: String,
    endpointMocks: List<MockRule>,
    groupedMocks: List<List<MockRule>>,
    activeMockCount: Int,
    shareText: String,
    isLoadingBodies: Boolean = false,
    palette: AppTracePalette,
    onTabChanged: (index: Int) -> Unit = {},
    onEvent: (event: NetworkDetailEvent) -> Unit,
    onIntent: (intent: InspectorIntent) -> Unit,
) {
    val canShare = true
    val tabs = listOf(
        stringResource(id = R.string.apptrace_detail_tab_overview),
        stringResource(id = R.string.apptrace_detail_tab_request),
        stringResource(id = R.string.apptrace_detail_tab_response),
        if (endpointMocks.isNotEmpty()) {
            "${stringResource(id = R.string.apptrace_detail_tab_mock)} (${endpointMocks.size})"
        } else {
            stringResource(id = R.string.apptrace_detail_tab_mock)
        },
        "Replay",
    )
    val resBodyKey = log.responseBody?.length ?: -1
    var responsePayloadLoading by remember(key1 = log.id, key2 = resBodyKey) {
        mutableStateOf(
            value = (log.responseBody == null && isLoadingBodies) ||
                (log.responseBody?.length ?: 0) > 2_048,
        )
    }
    val responseLikelyHasBody = (log.responseBody?.isNotBlank() == true) ||
        (log.responseBody == null && isLoadingBodies)
    var responseTreePagination by remember(key1 = log.id, key2 = resBodyKey) {
        mutableStateOf(value = if (responseLikelyHasBody) -1 to -1 else 0 to 0)
    }
    val isResponsePaginating = responseTreePagination.second < 0 ||
        (responseTreePagination.second > 0 && responseTreePagination.first < responseTreePagination.second)
    val isMockTabLocked = (isLoadingBodies && log.responseBody == null) ||
        responsePayloadLoading ||
        isResponsePaginating
    val reqBodyKey = log.requestBody?.length ?: -1
    var requestPayloadLoading by remember(key1 = log.id, key2 = reqBodyKey) {
        mutableStateOf(value = false)
    }
    var requestTreePagination by remember(key1 = log.id, key2 = reqBodyKey) {
        mutableStateOf(value = 0 to 0)
    }
    var requestRawPagination by remember(key1 = log.id, key2 = reqBodyKey) {
        mutableStateOf(value = 0 to 0)
    }
    val isRequestPaginating =
        (requestTreePagination.second > 0 && requestTreePagination.first < requestTreePagination.second) ||
            (requestRawPagination.second > 0 && requestRawPagination.first < requestRawPagination.second)
    val isReplayTabLocked = (isLoadingBodies && log.requestBody == null) ||
        requestPayloadLoading ||
        isRequestPaginating
    val enabledTabIndices = remember(key1 = isMockTabLocked, key2 = isReplayTabLocked) {
        buildList {
            add(0)
            add(1)
            add(2)
            if (!isMockTabLocked) add(3)
            if (!isReplayTabLocked) add(4)
        }
    }
    val initialPagerPage = enabledTabIndices.indexOf(initialTabIndex).takeIf { it >= 0 } ?: 0
    val pagerState = rememberPagerState(
        initialPage = initialPagerPage,
        pageCount = { enabledTabIndices.size },
    )
    val currentTabIndex = enabledTabIndices.getOrElse(pagerState.currentPage) { 0 }
    var lastShownTabIndex by remember(key1 = log.id) { mutableIntStateOf(value = currentTabIndex) }
    // When a newly unlocked tab (e.g. Mock) is inserted before Replay, keep the user on the same logical tab.
    LaunchedEffect(key1 = enabledTabIndices) {
        val targetPage = enabledTabIndices.indexOf(lastShownTabIndex)
        if (targetPage >= 0 && targetPage != pagerState.currentPage && !pagerState.isScrollInProgress) {
            pagerState.scrollToPage(page = targetPage)
        }
    }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    LaunchedEffect(key1 = currentTabIndex) {
        lastShownTabIndex = currentTabIndex
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        onTabChanged(currentTabIndex)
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
    val rawCharStep = 6_000
    var requestRawVisibleChars by remember(key1 = log.id, key2 = reqBodyKey) {
        mutableIntStateOf(value = rawCharStep)
    }
    var responseRawVisibleChars by remember(key1 = log.id, key2 = resBodyKey) {
        mutableIntStateOf(value = rawCharStep)
    }
    var responseRawPagination by remember(key1 = log.id, key2 = resBodyKey) {
        mutableStateOf(value = 0 to 0)
    }
    var requestTreeLoadMoreTrigger by remember(key1 = log.id, key2 = reqBodyKey) {
        mutableIntStateOf(value = 0)
    }
    var responseTreeLoadMoreTrigger by remember(key1 = log.id, key2 = resBodyKey) {
        mutableIntStateOf(value = 0)
    }
    var requestTreeExpandAllTrigger by remember(key1 = log.id, key2 = reqBodyKey) {
        mutableIntStateOf(value = 0)
    }
    var responseTreeExpandAllTrigger by remember(key1 = log.id, key2 = resBodyKey) {
        mutableIntStateOf(value = 0)
    }
    var requestIsTreeMode by remember(key1 = log.id, key2 = reqBodyKey) {
        mutableStateOf(value = true)
    }
    var responseIsTreeMode by remember(key1 = log.id, key2 = resBodyKey) {
        mutableStateOf(value = true)
    }
    // Continuously auto-paginate BOTH Request and Response immediately when opening Details,
    // pausing only during the swipe gesture so tab switches stay 60fps butter smooth.
    val canAutoPaginate = !pagerState.isScrollInProgress
    LaunchedEffect(
        key1 = requestRawPagination,
        key2 = requestPayloadLoading,
        key3 = canAutoPaginate,
    ) {
        if (!canAutoPaginate) return@LaunchedEffect
        val (shown, total) = requestRawPagination
        if (!requestPayloadLoading && total > shown && total > 0) {
            delay(timeMillis = 150L)
            requestRawVisibleChars = (requestRawVisibleChars + rawCharStep * 4)
                .coerceAtLeast(minimumValue = rawCharStep)
        }
    }
    LaunchedEffect(
        key1 = responseRawPagination,
        key2 = responsePayloadLoading,
        key3 = canAutoPaginate,
    ) {
        if (!canAutoPaginate) return@LaunchedEffect
        val (shown, total) = responseRawPagination
        if (!responsePayloadLoading && total > shown && total > 0) {
            delay(timeMillis = 150L)
            responseRawVisibleChars = (responseRawVisibleChars + rawCharStep * 4)
                .coerceAtLeast(minimumValue = rawCharStep)
        }
    }
    var requestTreeMatchCount by remember(key1 = log.id, key2 = reqBodyKey) {
        mutableStateOf<Int?>(value = null)
    }
    var responseTreeMatchCount by remember(key1 = log.id, key2 = resBodyKey) {
        mutableStateOf<Int?>(value = null)
    }
    val isTabLocked = requestPayloadLoading || responsePayloadLoading
    val effectiveSearchQuery by produceState(
        initialValue = state.searchQuery,
        key1 = state.searchQuery,
    ) {
        if (state.searchQuery.isBlank()) {
            value = ""
        } else {
            delay(timeMillis = 200L)
            value = state.searchQuery
        }
    }
    var activeMatchIndex by remember(
        key1 = effectiveSearchQuery.trim(),
        key2 = pagerState.currentPage
    ) {
        mutableIntStateOf(value = 0)
    }
    var matchNavNonce by remember(
        key1 = effectiveSearchQuery.trim(),
        key2 = pagerState.currentPage
    ) {
        mutableIntStateOf(value = 0)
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
            val actionTint = if (isTabLocked) headerIconTint.copy(alpha = 0.4f) else headerIconTint
            IconButton(
                onClick = { onEvent(NetworkDetailEvent.ToggleSearch) },
                enabled = !isTabLocked,
                modifier = Modifier.size(size = 40.dp),
            ) {
                Icon(
                    imageVector = if (state.showSearch) Icons.Rounded.Close else Icons.Rounded.Search,
                    contentDescription = stringResource(id = R.string.apptrace_action_search),
                    tint = actionTint,
                    modifier = Modifier.size(size = 20.dp),
                )
            }
            IconButton(
                onClick = { onEvent(NetworkDetailEvent.CopyCurl(log = log, onIntent = onIntent)) },
                enabled = !isTabLocked,
                modifier = Modifier.size(size = 40.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = stringResource(id = R.string.apptrace_action_copy_curl),
                    tint = actionTint,
                    modifier = Modifier.size(size = 20.dp),
                )
            }
            IconButton(
                onClick = { onEvent(NetworkDetailEvent.OpenShareSheet) },
                enabled = !isTabLocked && canShare,
                modifier = Modifier.size(size = 40.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = stringResource(id = R.string.apptrace_action_share),
                    tint = if (!isTabLocked && canShare) headerIconTint else headerIconTint.copy(alpha = 0.4f),
                    modifier = Modifier.size(size = 20.dp),
                )
            }
        },
        headerBottomContent = {
            CommonTabBar(
                tabs = tabs.mapIndexed { idx, label ->
                    CommonTabItem(
                        label = label,
                        enabled = when (idx) {
                            3 -> !isMockTabLocked
                            4 -> !isReplayTabLocked
                            else -> true
                        },
                    )
                },
                selectedIndex = currentTabIndex,
                palette = palette,
                onTabSelected = { idx ->
                    val targetPage = enabledTabIndices.indexOf(idx)
                    if (targetPage < 0) return@CommonTabBar
                    scope.launch { pagerState.scrollToPage(page = targetPage) }
                },
            )
        },
        bottomBar = {
            if (currentTabIndex == 3 && endpointMocks.isEmpty() && inlineMockEnabled) {
                val canSave = mockDraft?.let { rule ->
                    rule.pathPattern.isNotBlank() &&
                        rule.method.isNotBlank() &&
                        rule.statusCode in 100..599 &&
                        rule.delayMs >= 0L
                } == true
                DetailMockSaveBar(
                    enabled = canSave,
                    palette = palette,
                    onSaveClick = {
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
                )
            } else if (currentTabIndex == 1 || currentTabIndex == 2) {
                val isRequest = currentTabIndex == 1
                val isTree = if (isRequest) requestIsTreeMode else responseIsTreeMode
                val (shown, total) = if (isTree) {
                    if (isRequest) requestTreePagination else responseTreePagination
                } else {
                    if (isRequest) requestRawPagination else responseRawPagination
                }
                if (total > shown && total > 0) {
                    val shownLabel = if (isTree) "$shown" else AppTraceFormat.bytes(size = shown.toLong())
                    val totalLabel = if (isTree) "$total items" else AppTraceFormat.bytes(size = total.toLong())
                    val progress = (shown.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                    DetailFetchProgressBar(
                        progress = progress,
                        shownLabel = shownLabel,
                        totalLabel = totalLabel,
                        palette = palette,
                    )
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
            if (state.showSearch) {
                val trimmedQuery = effectiveSearchQuery.trim()
                val activeVisibleCharCap = when (currentTabIndex) {
                    1 -> requestRawVisibleChars
                    2 -> responseRawVisibleChars
                    else -> Int.MAX_VALUE
                }
                val matchCount by produceState<Int?>(
                    initialValue = if (trimmedQuery.isEmpty()) 0 else null,
                    key1 = log,
                    key2 = currentTabIndex,
                    key3 = Pair(trimmedQuery, activeVisibleCharCap),
                ) {
                    if (trimmedQuery.isEmpty()) {
                        value = 0
                        return@produceState
                    }
                    value = null
                    val compactQuery =
                        trimmedQuery.replace(Regex(pattern = "\\s*:\\s*"), replacement = ":")
                    value = withContext(context = Dispatchers.Default) {
                        fun String.countFlexible(): Int {
                            val exact = countMatchesIgnoreCase(query = trimmedQuery)
                            if (exact > 0 || compactQuery == trimmedQuery) return exact
                            return countMatchesIgnoreCase(query = compactQuery)
                        }

                        fun String?.scoped(): String {
                            if (this.isNullOrEmpty()) return ""
                            return if (length > activeVisibleCharCap) {
                                substring(startIndex = 0, endIndex = activeVisibleCharCap)
                            } else {
                                this
                            }
                        }
                        when (currentTabIndex) {
                            1 -> {
                                var total = 0
                                log.requestHeaders.forEach { (k, v) ->
                                    total += k.countFlexible()
                                    total += v.countFlexible()
                                }
                                total += log.requestBody.scoped().countFlexible()
                                total
                            }

                            2 -> {
                                var total = 0
                                log.responseHeaders.forEach { (k, v) ->
                                    total += k.countFlexible()
                                    total += v.countFlexible()
                                }
                                total += log.responseBody.scoped().countFlexible()
                                total += log.error?.countFlexible() ?: 0
                                total
                            }

                            else -> log.toShareText().countFlexible()
                        }
                    }
                }
                val resolvedMatchCount = when {
                    currentTabIndex == 1 && requestTreeMatchCount != null -> requestTreeMatchCount
                        ?: 0

                    currentTabIndex == 2 && responseTreeMatchCount != null -> responseTreeMatchCount
                        ?: 0

                    else -> matchCount ?: 0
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
                                text = when {
                                    matchCount == null || state.searchQuery.trim() != trimmedQuery -> "Searching…"
                                    resolvedMatchCount > 0 -> "${
                                        activeMatchIndex.coerceAtMost(
                                            resolvedMatchCount - 1
                                        ) + 1
                                    } / $resolvedMatchCount matches"

                                    else -> "0 matches"
                                },
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (resolvedMatchCount > 0) palette.primary else palette.onSurfaceVariant,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
                            ) {
                                IconButton(
                                    onClick = {
                                        if (resolvedMatchCount > 0) {
                                            activeMatchIndex =
                                                (activeMatchIndex - 1 + resolvedMatchCount) % resolvedMatchCount
                                            matchNavNonce++
                                        }
                                    },
                                    enabled = resolvedMatchCount > 0,
                                    modifier = Modifier.size(size = 32.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowUp,
                                        contentDescription = "Previous match",
                                        tint = if (resolvedMatchCount > 0) {
                                            palette.onSurface
                                        } else {
                                            palette.onSurfaceVariant.copy(alpha = 0.4f)
                                        },
                                        modifier = Modifier.size(size = 20.dp),
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (resolvedMatchCount > 0) {
                                            activeMatchIndex =
                                                (activeMatchIndex + 1) % resolvedMatchCount
                                            matchNavNonce++
                                        }
                                    },
                                    enabled = resolvedMatchCount > 0,
                                    modifier = Modifier.size(size = 32.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "Next match",
                                        tint = if (resolvedMatchCount > 0) {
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
                userScrollEnabled = true,
                beyondViewportPageCount = (pagerState.pageCount - 1).coerceAtLeast(minimumValue = 0),
                modifier = Modifier.weight(weight = 1f),
            ) { pagerPage ->
                val page = enabledTabIndices.getOrElse(pagerPage) { 0 }
                if (page == 1 || page == 2) {
                    val isRequest = page == 1
                    PayloadTabScreen(
                        label = if (isRequest) "Request" else "Response",
                        headers = if (isRequest) log.requestHeaders else log.responseHeaders,
                        body = if (isRequest) log.requestBody else log.responseBody,
                        error = if (isRequest) null else log.error,
                        searchQuery = effectiveSearchQuery,
                        palette = palette,
                        onIntent = onIntent,
                        onNavigateToTab = { idx ->
                            scope.launch { pagerState.scrollToPage(page = idx) }
                        },
                        isHydratingBody = isLoadingBodies && (if (isRequest) log.requestBody == null else log.responseBody == null),
                        rawVisibleCharCount = if (isRequest) requestRawVisibleChars else responseRawVisibleChars,
                        onRawPaginationChange = { shown, total ->
                            if (isRequest) {
                                requestRawPagination = shown to total
                            } else {
                                responseRawPagination = shown to total
                            }
                        },
                        activeMatchIndex = activeMatchIndex,
                        matchNavNonce = matchNavNonce,
                        onLoadingChange = { loading ->
                            if (isRequest) {
                                requestPayloadLoading = loading
                            } else {
                                responsePayloadLoading = loading
                            }
                        },
                        onTreeMatchCountChange = { count ->
                            if (isRequest) {
                                requestTreeMatchCount = count
                            } else {
                                responseTreeMatchCount = count
                            }
                        },
                        onTreePaginationChange = { shown, total ->
                            if (isRequest) {
                                requestTreePagination = shown to total
                            } else if (total > 0 || (!isLoadingBodies && !responsePayloadLoading)) {
                                responseTreePagination = shown to total
                            }
                        },
                        treeLoadMoreTrigger = if (isRequest) requestTreeLoadMoreTrigger else responseTreeLoadMoreTrigger,
                        treeExpandAllTrigger = if (isRequest) requestTreeExpandAllTrigger else responseTreeExpandAllTrigger,
                        autoPaginate = canAutoPaginate,
                        onViewModeChange = { isTree ->
                            if (isRequest) {
                                requestIsTreeMode = isTree
                            } else {
                                responseIsTreeMode = isTree
                            }
                        },
                    )
                    return@HorizontalPager
                }

                val pageListState = rememberLazyListState()
                Box(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        state = pageListState,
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
                                classicMode = false,
                            )

                            3 -> {
                                if (!isMockTabLocked) {
                                    item(key = "detail_mock_editor") {
                                        DetailMockTabContent(
                                        log = log,
                                        endpointPath = endpointPath,
                                        existingRule = existingEndpointRule,
                                        endpointMocks = endpointMocks,
                                        palette = palette,
                                        modifier = Modifier.fillParentMaxHeight(),
                                        onDraftChanged = { draft -> mockDraft = draft },
                                        onEnabledChanged = { enabled ->
                                            inlineMockEnabled = enabled
                                        },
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
                                                    pendingMockConflict =
                                                        Triple(rule, conflicts, false)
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
                                            onEvent(
                                                NetworkDetailEvent.EditMock(
                                                    rule = rule,
                                                    onIntent = onIntent
                                                )
                                            )
                                        },
                                        onAddAnotherMock = {
                                            onEvent(
                                                NetworkDetailEvent.CreateMockFromResponse(
                                                    log = log,
                                                    onIntent = onIntent
                                                )
                                            )
                                        },
                                    )
                                }
                                }
                            }

                            4 -> {
                                if (!isReplayTabLocked) {
                                    item(key = "detail_replay_tab") {
                                        ReplayTabContent(
                                            log = log,
                                            palette = palette,
                                            modifier = Modifier.fillParentMaxHeight(),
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

    if (state.showShareSheet) {
        CommonShareSheet(
            subtitle = "${log.method} ${log.path}",
            palette = palette,
            onDismissRequest = { onEvent(NetworkDetailEvent.DismissShareSheet) },
            onShareText = {
                onIntent(
                    InspectorIntent.ShareText(
                        subject = "${log.method} ${log.path}",
                        text = shareText
                    )
                )
            },
            onShareCurl = {
                onEvent(NetworkDetailEvent.ShareCurl(log = log, onIntent = onIntent))
            },
            onShareFile = {
                onIntent(
                    InspectorIntent.ShareFile(
                        subject = "${log.method} ${log.path}",
                        fileName = AppTraceFormat.safeFilename(
                            prefix = log.method,
                            extension = "txt"
                        ),
                        mimeType = "text/plain",
                        content = shareText,
                    ),
                )
            },
            onShareHar = {
                onIntent(
                    InspectorIntent.ShareFile(
                        subject = "${log.method} ${log.path} (HAR)",
                        fileName = AppTraceFormat.safeFilename(
                            prefix = log.method,
                            extension = "har"
                        ),
                        mimeType = AppTraceConstants.MIME_JSON,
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

@Preview(
    name = "NetworkDetailContent — AppTrace",
    showBackground = true,
    widthDp = 412,
    heightDp = 760
)
@Composable
private fun NetworkDetailContentAppTracePreview() {
    val log = PreviewSampleData.errorLog
    val mocks = PreviewSampleData.sampleMockRules
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        NetworkDetailContent(
            log = log,
            state = NetworkDetailState(),
            endpointPath = log.path.substringBefore(delimiter = "?").trim(),
            endpointMocks = mocks,
            groupedMocks = mocks.groupBy { it.pathPattern }.values.toList(),
            activeMockCount = mocks.count { it.enabled },
            shareText = log.toShareText(),
            palette = LocalAppTracePalette.current,
            onEvent = {},
            onIntent = {},
        )
    }
}

@Preview(
    name = "NetworkDetailContent — Chucker Classic",
    showBackground = true,
    widthDp = 412,
    heightDp = 760
)
@Composable
private fun NetworkDetailContentChuckerClassicPreview() {
    val log = PreviewSampleData.errorLog
    val mocks = PreviewSampleData.sampleMockRules
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        NetworkDetailContent(
            log = log,
            state = NetworkDetailState(showSearch = true, searchQuery = "error"),
            endpointPath = log.path.substringBefore(delimiter = "?").trim(),
            endpointMocks = mocks,
            groupedMocks = mocks.groupBy { it.pathPattern }.values.toList(),
            activeMockCount = mocks.count { it.enabled },
            shareText = log.toShareText(),
            palette = LocalAppTracePalette.current,
            onEvent = {},
            onIntent = {},
        )
    }
}
