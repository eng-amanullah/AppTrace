package com.apptrace.feature.feed.ui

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
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.apptrace.core.ui.common.CommonSearchField
import com.apptrace.core.ui.common.CommonTabBar
import com.apptrace.core.ui.common.CommonTabItem
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.AppTraceInterfaceMode
import com.apptrace.feature.feed.composable.EventFeedCard
import com.apptrace.feature.feed.composable.FeedMethodFilterRow
import com.apptrace.feature.feed.composable.NetworkFeedCard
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
    onEvent: (FeedEvent) -> Unit,
    onIntent: (InspectorIntent) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val pages = InspectorState.FEED_PAGES
    val pagerState = rememberPagerState(
        initialPage = state.activeFeedPageIndex,
        pageCount = { pages.size },
    )
    val methodChipRowState = rememberLazyListState()
    val listStates = remember { pages.map { LazyListState() } }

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
    val classicModeEnabled = state.settings.interfaceMode == AppTraceInterfaceMode.CHUCKER_CLASSIC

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

            if (state.activeFilter == FeedFilter.HTTP) {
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
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                modifier = Modifier.padding(horizontal = 16.dp),
            ) {
                CommonSearchField(
                    value = state.feedSearch,
                    onValueChange = { onIntent(InspectorIntent.UpdateFeedSearch(query = it)) },
                    placeholder = stringResource(id = R.string.apptrace_search_feed_hint),
                    palette = palette,
                    modifier = Modifier.weight(weight = 1f),
                )

                Surface(
                    shape = RoundedCornerShape(size = 12.dp),
                    color = if (canScroll) palette.surface else palette.surfaceContainerLow,
                    border = BorderStroke(
                        width = 1.dp,
                        color = palette.outlineVariant.copy(alpha = if (canScroll) 1f else 0.5f),
                    ),
                    modifier = Modifier
                        .size(size = 48.dp)
                        .clip(shape = RoundedCornerShape(size = 12.dp))
                        .clickable(enabled = canScroll) {
                            scope.launch {
                                val count = state.filteredItemsFor(spec = pages[pagerState.currentPage]).size
                                if (count > 0) {
                                    currentListState.animateScrollToItem(index = if (atBottom) 0 else count - 1)
                                }
                            }
                        },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (atBottom) Icons.Rounded.KeyboardDoubleArrowUp else Icons.Rounded.KeyboardDoubleArrowDown,
                            contentDescription = stringResource(
                                id = if (atBottom) R.string.apptrace_scroll_first_item else R.string.apptrace_scroll_last_item,
                            ),
                            tint = palette.onSurfaceVariant.copy(alpha = if (canScroll) 1f else 0.35f),
                        )
                    }
                }
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(weight = 1f),
        ) { pageIndex ->
            val items = state.filteredItemsFor(spec = pages[pageIndex])
            val listState = listStates[pageIndex]
            LaunchedEffect(key1 = pageIndex, key2 = state.feedSearch, key3 = state.activeHttpMethod) {
                onEvent(FeedEvent.ResetPagination(pageIndex = pageIndex))
            }
            val visibleCount = uiState.pageVisibleCounts[pageIndex] ?: FeedViewModel.DEFAULT_PAGE_SIZE
            val pagedItems = remember(key1 = items, key2 = visibleCount) { items.take(n = visibleCount) }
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

            if (items.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(all = 24.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.apptrace_no_matching_actions),
                        color = palette.onSurfaceVariant,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(all = 24.dp),
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = if (pageIndex == 0) 8.dp else 16.dp,
                        bottom = 16.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(space = 16.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    itemsIndexed(items = pagedItems, key = { _, item -> item.id }) { _, item ->
                        when (item) {
                            is UnifiedFeedItem.Network -> NetworkFeedCard(
                                log = item.log,
                                palette = palette,
                                isSeen = item.id in state.seenItemIds,
                                classicMode = classicModeEnabled,
                                onClick = {
                                    onEvent(
                                        FeedEvent.OpenNetwork(
                                            log = item.log,
                                            onIntent = onIntent,
                                        ),
                                    )
                                },
                            )

                            is UnifiedFeedItem.Event -> EventFeedCard(
                                event = item.event,
                                palette = palette,
                                isSeen = item.id in state.seenItemIds,
                                classicMode = classicModeEnabled,
                                onClick = {
                                    onEvent(
                                        FeedEvent.OpenEvent(
                                            event = item.event,
                                            onIntent = onIntent,
                                        ),
                                    )
                                },
                            )
                        }
                    }

                    if (remainingCount > 0) {
                        item(key = "load_more_$pageIndex") {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                TextButton(
                                    onClick = {
                                        onEvent(
                                            FeedEvent.LoadMore(
                                                pageIndex = pageIndex,
                                                totalCount = items.size,
                                            ),
                                        )
                                    },
                                ) {
                                    Text(
                                        text = pluralStringResource(
                                            id = R.plurals.apptrace_load_more_remaining,
                                            count = remainingCount,
                                            remainingCount,
                                        ),
                                        color = palette.primary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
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
        settings = baseState.settings.copy(
            interfaceMode = AppTraceInterfaceMode.CHUCKER_CLASSIC,
        ),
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
