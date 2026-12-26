package com.apptrace.feature.feed.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowDown
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowUp
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonEmptyState
import com.apptrace.core.ui.common.CommonScrollJumpBox
import com.apptrace.core.ui.common.CommonSelectionBar
import com.apptrace.core.ui.common.CommonFeedListShimmer
import com.apptrace.core.ui.common.CommonTabBar
import com.apptrace.core.ui.common.CommonTabItem
import com.apptrace.core.ui.common.DeleteConfirmBottomSheet
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.feed.composable.EventFeedCard
import com.apptrace.feature.feed.composable.EventSourceFilterRow
import com.apptrace.feature.feed.composable.FeedGroupCard
import com.apptrace.feature.feed.composable.FeedMethodFilterRow
import com.apptrace.feature.feed.composable.NetworkFeedCard
import com.apptrace.feature.feed.util.eventSourceCounts
import com.apptrace.feature.feed.util.eventSourceLabel
import com.apptrace.feature.feed.util.groupFeedItems
import com.apptrace.feature.feed.util.hasMultipleEventSources
import com.apptrace.feature.feed.contract.FeedState
import com.apptrace.feature.feed.contract.FeedEvent
import com.apptrace.feature.inspector.mvi.FeedFilter
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.mvi.InspectorState
import com.apptrace.feature.inspector.mvi.UnifiedFeedItem
import com.apptrace.feature.inspector.utils.PreviewSampleData
import kotlinx.coroutines.launch

/**
 * Pure stateless UI for the Feed tab.
 * Receives [FeedState] and emits [FeedEvent] / [InspectorIntent].
 */
@Composable
fun FeedContent(
    state: InspectorState,
    uiState: FeedState,
    palette: AppTracePalette,
    methodCount: (String) -> Int,
    onEvent: (event: FeedEvent) -> Unit,
    onIntent: (intent: InspectorIntent) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val pages = InspectorState.FEED_PAGES
    val pagerState = rememberPagerState(
        initialPage = state.activeFeedPageIndex,
        pageCount = { pages.size },
    )
    val methodChipRowState = rememberLazyListState()
    val eventSourceChipRowState = rememberLazyListState()
    val listStates = remember { pages.map { LazyListState() } }
    val expandedGroups = remember { mutableStateMapOf<String, Boolean>() }
    var activeEventSource by remember { mutableStateOf(value = "ALL") }
    var selectedFeedIds by remember { mutableStateOf(value = emptySet<String>()) }
    val sourceCounts = remember(key1 = state.events) {
        eventSourceCounts(events = state.events)
    }
    val showEventSourceFilter = hasMultipleEventSources(counts = sourceCounts)
    LaunchedEffect(key1 = sourceCounts) {
        if (activeEventSource != "ALL" && activeEventSource !in sourceCounts) {
            activeEventSource = "ALL"
        }
    }
    var showDeleteConfirm by remember { mutableStateOf(value = false) }
    val validFeedIds = remember(key1 = state.logs, key2 = state.events) {
        state.unifiedItems.map { it.id }.toSet()
    }
    LaunchedEffect(key1 = validFeedIds) {
        if (selectedFeedIds.isNotEmpty()) {
            val pruned = selectedFeedIds.intersect(other = validFeedIds)
            if (pruned.size != selectedFeedIds.size) {
                selectedFeedIds = pruned
                if (pruned.isEmpty()) {
                    showDeleteConfirm = false
                }
            }
        }
    }
    val inSelectionMode = selectedFeedIds.isNotEmpty()
    BackHandler(enabled = inSelectionMode) {
        selectedFeedIds = emptySet()
    }
    val currentPageItems = state.filteredItemsFor(spec = pages[pagerState.currentPage])

    LaunchedEffect(key1 = pagerState.settledPage) {
        onIntent(InspectorIntent.SelectFeedPage(pageIndex = pagerState.settledPage))
    }

    LaunchedEffect(key1 = state.activeFeedPageIndex) {
        if (pagerState.settledPage != state.activeFeedPageIndex && !pagerState.isScrollInProgress) {
            pagerState.scrollToPage(page = state.activeFeedPageIndex)
        }
    }

    val currentListState = listStates[pagerState.currentPage]
    val canScroll by remember(key1 = currentListState) {
        derivedStateOf { currentListState.canScrollForward || currentListState.canScrollBackward }
    }
    val atBottom by remember(key1 = currentListState) {
        derivedStateOf { currentListState.canScrollBackward && !currentListState.canScrollForward }
    }
    val totalCount = state.logs.size + state.events.size
    val classicModeEnabled = false

    val chips = listOf(
        Triple(first = FeedFilter.ALL, second = stringResource(id = R.string.apptrace_filter_all), third = totalCount),
        Triple(first = FeedFilter.HTTP, second = stringResource(id = R.string.apptrace_filter_http), third = state.logs.size),
        Triple(first = FeedFilter.CRASH, second = stringResource(id = R.string.apptrace_filter_crashes), third = state.crashCount),
        Triple(first = FeedFilter.ANR, second = stringResource(id = R.string.apptrace_filter_anr), third = state.anrCount),
        Triple(first = FeedFilter.EVENT, second = stringResource(id = R.string.apptrace_filter_events), third = state.eventCount),
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(color = palette.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(color = palette.background),
            verticalArrangement = Arrangement.spacedBy(space = 10.dp),
        ) {
            if (!inSelectionMode) {
                CommonTabBar(
                    tabs = chips.map { (_, label, count) ->
                        CommonTabItem(label = label, count = count)
                    },
                    selectedIndex = state.activeFilter.ordinal,
                    palette = palette,
                    onTabSelected = { ordinal ->
                        val filter = chips[ordinal].first
                        val idx = InspectorState.pageIndexFor(filter = filter)
                        onIntent(InspectorIntent.SelectFeedPage(pageIndex = idx))
                        scope.launch { pagerState.scrollToPage(page = idx) }
                    },
                )
            }

            if (inSelectionMode) {
                val allIds = currentPageItems.map { it.id }.toSet()
                val allSelected = allIds.isNotEmpty() && selectedFeedIds.containsAll(elements = allIds)
                CommonSelectionBar(
                    selectedCount = selectedFeedIds.size,
                    allSelected = allSelected,
                    palette = palette,
                    onToggleSelectAll = {
                        selectedFeedIds = if (allSelected) emptySet() else allIds
                    },
                    onDeleteClick = { showDeleteConfirm = true },
                )
                HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant)
            } else if (state.activeFilter == FeedFilter.HTTP) {
                FeedMethodFilterRow(
                    methods = InspectorState.HTTP_METHODS,
                    activeMethod = state.activeHttpMethod,
                    listState = methodChipRowState,
                    palette = palette,
                    methodCount = methodCount,
                    onSelectMethod = { method ->
                        onIntent(InspectorIntent.SelectHttpMethod(method = method))
                    },
                )
            } else if (state.activeFilter == FeedFilter.EVENT && showEventSourceFilter) {
                val sources = remember(key1 = sourceCounts) {
                    listOf("ALL") + sourceCounts.keys
                }
                EventSourceFilterRow(
                    sources = sources,
                    activeSource = activeEventSource,
                    listState = eventSourceChipRowState,
                    palette = palette,
                    sourceCount = { src ->
                        if (src == "ALL") sourceCounts.values.sum() else sourceCounts[src] ?: 0
                    },
                    onSelectSource = { source -> activeEventSource = source },
                )
            }
        }

        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = (pagerState.pageCount - 1).coerceAtLeast(minimumValue = 0),
            modifier = Modifier
                .fillMaxWidth()
                .weight(weight = 1f),
        ) { pageIndex ->
            val rawItems = state.filteredItemsFor(spec = pages[pageIndex])
            val pageFilter = pages[pageIndex].filter
            val items = remember(rawItems, pageFilter, showEventSourceFilter, activeEventSource) {
                if (pageFilter == FeedFilter.EVENT && showEventSourceFilter && activeEventSource != "ALL") {
                    rawItems.filter { item ->
                        item is UnifiedFeedItem.Event && eventSourceLabel(event = item.event) == activeEventSource
                    }
                } else {
                    rawItems
                }
            }
            val listState = listStates[pageIndex]
            LaunchedEffect(pageIndex, state.feedSearch, state.activeHttpMethod, activeEventSource) {
                onEvent(FeedEvent.ResetPagination(pageIndex = pageIndex))
            }
            val visibleCount = uiState.pageVisibleCounts[pageIndex] ?: FeedViewModel.DEFAULT_PAGE_SIZE
            val pagedItems = remember(key1 = items, key2 = visibleCount) { items.take(n = visibleCount) }
            val firstItemId = pagedItems.firstOrNull()?.id
            var userScrolledAway by remember(key1 = pageIndex) { mutableStateOf(value = false) }
            LaunchedEffect(key1 = listState.isScrollInProgress, key2 = remember { derivedStateOf { listState.firstVisibleItemIndex } }) {
                if (listState.firstVisibleItemIndex == 0) {
                    userScrolledAway = false
                } else if (listState.isScrollInProgress) {
                    userScrolledAway = true
                }
            }
            LaunchedEffect(key1 = firstItemId) {
                if (firstItemId != null && !userScrolledAway) {
                    listState.scrollToItem(index = 0)
                }
            }
            val remainingCount = (items.size - pagedItems.size).coerceAtLeast(minimumValue = 0)
            val shouldLoadMore by remember(key1 = listState, key2 = pagedItems.size, key3 = items.size) {
                derivedStateOf {
                    val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                    pagedItems.size < items.size && lastVisible >= pagedItems.size - 3
                }
            }
            LaunchedEffect(key1 = shouldLoadMore) {
                if (shouldLoadMore) {
                    onEvent(
                        FeedEvent.LoadMore(
                            pageIndex = pageIndex,
                            totalCount = items.size,
                        ),
                    )
                }
            }

            if (items.isEmpty() && state.isFeedLoading) {
                CommonFeedListShimmer(palette = palette)
            } else if (items.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(color = palette.surface)
                        .padding(all = 24.dp),
                ) {
                    CommonEmptyState(
                        icon = Icons.Rounded.SwapVert,
                        title = stringResource(id = R.string.apptrace_no_matching_actions),
                        subtitle = if (state.feedSearch.isNotBlank()) {
                            "Try clearing your search or switching tabs."
                        } else {
                            "Trigger an API call, event, crash, or ANR to see it here."
                        },
                        palette = palette,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else {
                val feedSettings = state.settings
                val anyGroupingEnabled = feedSettings.groupHttpItemsEnabled ||
                    feedSettings.groupEventItemsEnabled ||
                    feedSettings.groupCrashItemsEnabled ||
                    feedSettings.groupAnrItemsEnabled
                val groupedItems = remember(
                    pagedItems,
                    feedSettings.groupHttpItemsEnabled,
                    feedSettings.groupEventItemsEnabled,
                    feedSettings.groupCrashItemsEnabled,
                    feedSettings.groupAnrItemsEnabled,
                ) {
                    if (anyGroupingEnabled) {
                        groupFeedItems(
                            items = pagedItems,
                            groupHttp = feedSettings.groupHttpItemsEnabled,
                            groupEvents = feedSettings.groupEventItemsEnabled,
                            groupCrashes = feedSettings.groupCrashItemsEnabled,
                            groupAnrs = feedSettings.groupAnrItemsEnabled,
                        )
                    } else {
                        emptyList()
                    }
                }
                CommonScrollJumpBox(listState = listState, palette = palette) {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(all = 0.dp),
                        verticalArrangement = Arrangement.Top,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(color = palette.surface),
                    ) {
                    if (anyGroupingEnabled) {
                        itemsIndexed(
                            items = groupedItems,
                            key = { _, group -> group.key },
                        ) { _, group ->
                            if (!group.isGrouped) {
                                when (val single = group.items.first()) {
                                    is UnifiedFeedItem.Network -> NetworkFeedCard(
                                        log = single.log,
                                        palette = palette,
                                        isSeen = single.id in state.seenItemIds,
                                        compact = feedSettings.compactFeedEnabled,
                                        isSelected = single.id in selectedFeedIds,
                                        onClick = {
                                            if (inSelectionMode) {
                                                selectedFeedIds = if (single.id in selectedFeedIds) {
                                                    selectedFeedIds - single.id
                                                } else {
                                                    selectedFeedIds + single.id
                                                }
                                            } else {
                                                onEvent(
                                                    FeedEvent.OpenNetwork(
                                                        log = single.log,
                                                        onIntent = onIntent,
                                                    ),
                                                )
                                            }
                                        },
                                        onLongClick = {
                                            selectedFeedIds = if (single.id in selectedFeedIds) {
                                                selectedFeedIds - single.id
                                            } else {
                                                selectedFeedIds + single.id
                                            }
                                        },
                                    )

                                    is UnifiedFeedItem.Event -> EventFeedCard(
                                        event = single.event,
                                        palette = palette,
                                        isSeen = single.id in state.seenItemIds,
                                        compact = feedSettings.compactFeedEnabled,
                                        isSelected = single.id in selectedFeedIds,
                                        onClick = {
                                            if (inSelectionMode) {
                                                selectedFeedIds = if (single.id in selectedFeedIds) {
                                                    selectedFeedIds - single.id
                                                } else {
                                                    selectedFeedIds + single.id
                                                }
                                            } else {
                                                onEvent(
                                                    FeedEvent.OpenEvent(
                                                        event = single.event,
                                                        onIntent = onIntent,
                                                    ),
                                                )
                                            }
                                        },
                                        onLongClick = {
                                            selectedFeedIds = if (single.id in selectedFeedIds) {
                                                selectedFeedIds - single.id
                                            } else {
                                                selectedFeedIds + single.id
                                            }
                                        },
                                    )
                                }
                            } else {
                                val isExpanded = expandedGroups[group.key] ?: false
                                FeedGroupCard(
                                    group = group,
                                    isExpanded = isExpanded,
                                    seenItemIds = state.seenItemIds,
                                    selectedFeedIds = selectedFeedIds,
                                    compact = feedSettings.compactFeedEnabled,
                                    palette = palette,
                                    onToggleExpanded = { expandedGroups[group.key] = !isExpanded },
                                    onNetworkClick = { item ->
                                        if (inSelectionMode) {
                                            selectedFeedIds = if (item.id in selectedFeedIds) {
                                                selectedFeedIds - item.id
                                            } else {
                                                selectedFeedIds + item.id
                                            }
                                        } else {
                                            onEvent(
                                                FeedEvent.OpenNetwork(
                                                    log = item.log,
                                                    onIntent = onIntent,
                                                ),
                                            )
                                        }
                                    },
                                    onEventClick = { item ->
                                        if (inSelectionMode) {
                                            selectedFeedIds = if (item.id in selectedFeedIds) {
                                                selectedFeedIds - item.id
                                            } else {
                                                selectedFeedIds + item.id
                                            }
                                        } else {
                                            onEvent(
                                                FeedEvent.OpenEvent(
                                                    event = item.event,
                                                    onIntent = onIntent,
                                                ),
                                            )
                                        }
                                    },
                                    onItemLongClick = { item ->
                                        selectedFeedIds = if (item.id in selectedFeedIds) {
                                            selectedFeedIds - item.id
                                        } else {
                                            selectedFeedIds + item.id
                                        }
                                    },
                                )
                            }
                        }
                    } else {
                    itemsIndexed(items = pagedItems, key = { _, item -> item.id }) { _, item ->
                        when (item) {
                            is UnifiedFeedItem.Network -> NetworkFeedCard(
                                log = item.log,
                                palette = palette,
                                isSeen = item.id in state.seenItemIds,
                                compact = state.settings.compactFeedEnabled,
                                isSelected = item.id in selectedFeedIds,
                                onClick = {
                                    if (inSelectionMode) {
                                        selectedFeedIds = if (item.id in selectedFeedIds) {
                                            selectedFeedIds - item.id
                                        } else {
                                            selectedFeedIds + item.id
                                        }
                                    } else {
                                        onEvent(
                                            FeedEvent.OpenNetwork(
                                                log = item.log,
                                                onIntent = onIntent,
                                            ),
                                        )
                                    }
                                },
                                onLongClick = {
                                    selectedFeedIds = if (item.id in selectedFeedIds) {
                                        selectedFeedIds - item.id
                                    } else {
                                        selectedFeedIds + item.id
                                    }
                                },
                            )

                            is UnifiedFeedItem.Event -> EventFeedCard(
                                event = item.event,
                                palette = palette,
                                isSeen = item.id in state.seenItemIds,
                                compact = state.settings.compactFeedEnabled,
                                isSelected = item.id in selectedFeedIds,
                                onClick = {
                                    if (inSelectionMode) {
                                        selectedFeedIds = if (item.id in selectedFeedIds) {
                                            selectedFeedIds - item.id
                                        } else {
                                            selectedFeedIds + item.id
                                        }
                                    } else {
                                        onEvent(
                                            FeedEvent.OpenEvent(
                                                event = item.event,
                                                onIntent = onIntent,
                                            ),
                                        )
                                    }
                                },
                                onLongClick = {
                                    selectedFeedIds = if (item.id in selectedFeedIds) {
                                        selectedFeedIds - item.id
                                    } else {
                                        selectedFeedIds + item.id
                                    }
                                },
                            )
                        }
                    }
                    }
                }
                }
            }
        }
    }

    if (showDeleteConfirm && selectedFeedIds.isNotEmpty()) {
        val count = selectedFeedIds.size
        DeleteConfirmBottomSheet(
            title = "Delete $count ${if (count == 1) "item" else "items"}?",
            message = "This will permanently remove the selected activity ${if (count == 1) "entry" else "entries"}.",
            palette = palette,
            onConfirm = {
                val logIds = selectedFeedIds
                    .filter { it.startsWith(prefix = "log_") }
                    .map { it.removePrefix(prefix = "log_") }
                    .toSet()
                val eventIds = selectedFeedIds
                    .filter { it.startsWith(prefix = "ev_") }
                    .map { it.removePrefix(prefix = "ev_") }
                    .toSet()
                onIntent(
                    InspectorIntent.DeleteFeedItems(
                        logIds = logIds,
                        eventIds = eventIds,
                    ),
                )
                selectedFeedIds = emptySet()
            },
            onDismissRequest = { showDeleteConfirm = false },
        )
    }
}

@Preview(name = "FeedContent — Light", showBackground = true, widthDp = 412, heightDp = 760)
@Composable
private fun FeedContentLightPreview() {
    val state = PreviewSampleData.state(themeMode = AppTraceThemeMode.LIGHT)
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        FeedContent(
            state = state,
            uiState = FeedState(),
            palette = LocalAppTracePalette.current,
            methodCount = { state.logs.size },
            onEvent = {},
            onIntent = {},
        )
    }
}

@Preview(name = "FeedContent — Chucker Classic", showBackground = true, widthDp = 412, heightDp = 760)
@Composable
private fun FeedContentChuckerClassicPreview() {
    val baseState = PreviewSampleData.state(themeMode = AppTraceThemeMode.DARK)
    val state = baseState.copy(
        settings = baseState.settings.copy(),
    )
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        FeedContent(
            state = state,
            uiState = FeedState(),
            palette = LocalAppTracePalette.current,
            methodCount = { state.logs.size },
            onEvent = {},
            onIntent = {},
        )
    }
}
