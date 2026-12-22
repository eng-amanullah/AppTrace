package com.apptrace.feature.feed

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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.VerticalAlignBottom
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.apptrace.core.ui.components.AppTraceCountBadge
import com.apptrace.core.ui.components.AppTraceMethodBadge
import com.apptrace.core.ui.components.AppTraceToneBadge
import com.apptrace.core.ui.components.FilterPill
import com.apptrace.core.ui.common.CommonBadge
import com.apptrace.core.ui.common.CommonSearchField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.format.AppTraceFormat
import androidx.compose.ui.res.stringResource
import com.apptrace.core.ui.R
import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.model.TraceEvent
import com.apptrace.domain.model.TraceEventType
import com.apptrace.feature.inspector.mvi.FeedFilter
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.mvi.InspectorState
import com.apptrace.feature.inspector.mvi.UnifiedFeedItem
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTone
import kotlinx.coroutines.launch

@Composable
fun FeedTab(
    state: InspectorState,
    palette: AppTracePalette,
    onIntent: (InspectorIntent) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val pages = InspectorState.FEED_PAGES
    val pagerState = rememberPagerState(
        initialPage = state.activeFeedPageIndex,
        pageCount = { pages.size },
    )
    val mainChipRowState = rememberLazyListState()
    val methodChipRowState = rememberLazyListState()
    val listStates = remember { pages.map { androidx.compose.foundation.lazy.LazyListState() } }

    // Use settledPage (not currentPage) so multi-page jumps like HTTP -> ANR
    // never overwrite state with intermediate pages (e.g. Crashes) mid-animation.
    LaunchedEffect(pagerState.settledPage) {
        onIntent(InspectorIntent.SelectFeedPage(pagerState.settledPage))
        val spec = pages[pagerState.settledPage]
        mainChipRowState.animateScrollToItem(spec.filter.ordinal)
        if (spec.filter == FeedFilter.HTTP) {
            val mIdx = InspectorState.HTTP_METHODS.indexOf(spec.method).coerceAtLeast(0)
            methodChipRowState.animateScrollToItem(mIdx)
        }
    }

    LaunchedEffect(state.activeFeedPageIndex) {
        if (pagerState.settledPage != state.activeFeedPageIndex && !pagerState.isScrollInProgress) {
            pagerState.scrollToPage(state.activeFeedPageIndex)
        }
    }

    val currentListState = listStates[pagerState.currentPage]
    val canScroll by remember(currentListState) {
        derivedStateOf { currentListState.canScrollForward || currentListState.canScrollBackward }
    }
    val atBottom by remember(currentListState) {
        derivedStateOf { currentListState.canScrollBackward && !currentListState.canScrollForward }
    }

    val totalCount = state.logs.size + state.events.size

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        // Pinned sticky stats ribbon + filter + optional HTTP method bar + search bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.background)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            /*if (state.logs.isNotEmpty() || state.events.isNotEmpty()) {
                FeedStatsRibbon(state = state, palette = palette)
            }*/

            val chips = listOf(
                FeedFilter.ALL to "${stringResource(R.string.apptrace_filter_all)} ($totalCount)",
                FeedFilter.HTTP to "${stringResource(R.string.apptrace_filter_http)} (${state.logs.size})",
                FeedFilter.CRASH to "${stringResource(R.string.apptrace_filter_crashes)} (${state.crashCount})",
                FeedFilter.ANR to "${stringResource(R.string.apptrace_filter_anr)} (${state.anrCount})",
                FeedFilter.EVENT to "${stringResource(R.string.apptrace_filter_events)} (${state.eventCount})",
            )

            LazyRow(
                state = mainChipRowState,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                itemsIndexed(chips) { _, (filter, label) ->
                    val active = state.activeFilter == filter
                    FilterPill(
                        label = label,
                        active = active,
                        activeColor = palette.primary,
                        activeTextColor = palette.onPrimary,
                        palette = palette,
                        onClick = {
                            val idx = InspectorState.pageIndexFor(filter)
                            onIntent(InspectorIntent.SelectFeedPage(idx))
                            scope.launch { pagerState.scrollToPage(idx) }
                        },
                    )
                }
            }

            if (state.activeFilter == FeedFilter.HTTP) {
                LazyRow(
                    state = methodChipRowState,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(InspectorState.HTTP_METHODS) { _, method ->
                        val count = if (method == "ALL") state.logs.size
                        else state.logs.count { it.method.equals(method, ignoreCase = true) }
                        val active = state.activeHttpMethod == method
                        val color = palette.methodColor(method)
                        val label = if (method == "ALL") "All ($count)" else "$method ($count)"
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) color.copy(alpha = if (palette.isDark) 0.24f else 0.14f) else palette.surface,
                            border = BorderStroke(
                                width = if (active) 1.3.dp else 1.dp,
                                color = if (active) color else palette.outlineVariant,
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    val idx = InspectorState.pageIndexFor(FeedFilter.HTTP, method)
                                    onIntent(InspectorIntent.SelectFeedPage(idx))
                                    scope.launch { pagerState.scrollToPage(idx) }
                                },
                        ) {
                            Text(
                                text = label,
                                color = if (active) color else palette.onSurfaceVariant,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CommonSearchField(
                    value = state.feedSearch,
                    onValueChange = { onIntent(InspectorIntent.UpdateFeedSearch(it)) },
                    placeholder = stringResource(R.string.apptrace_search_feed_hint),
                    palette = palette,
                    modifier = Modifier.weight(1f),
                )

                // Single directional First/Last scroll jump button (disabled if not scrollable)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (canScroll) palette.surface else palette.surfaceContainerLow,
                    border = BorderStroke(1.dp, palette.outlineVariant.copy(alpha = if (canScroll) 1f else 0.5f)),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = canScroll) {
                            scope.launch {
                                val count = state.filteredItemsFor(pages[pagerState.currentPage]).size
                                if (count > 0) {
                                    currentListState.animateScrollToItem(if (atBottom) 0 else count - 1)
                                }
                            }
                        },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (atBottom) Icons.Rounded.VerticalAlignTop else Icons.Rounded.VerticalAlignBottom,
                            contentDescription = if (atBottom) "First item" else "Last item",
                            tint = palette.onSurfaceVariant.copy(alpha = if (canScroll) 1f else 0.35f),
                        )
                    }
                }
            }
        }

        // Seamless 10-page swipeable timeline
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) { pageIndex ->
            val items = state.filteredItemsFor(pages[pageIndex])
            val listState = listStates[pageIndex]
            if (items.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                ) {
                    /*Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.surface,
                        border = BorderStroke(1.dp, palette.outlineVariant),
                    ) {*/
                        Text(
                            text = stringResource(R.string.apptrace_no_matching_actions),
                            color = palette.onSurfaceVariant,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(24.dp),
                        )
                    /*}*/
                }
            } else {
                val gap = if (state.settings.compactDensity) 6.dp else 8.dp
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(gap),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    itemsIndexed(items, key = { _, item -> item.id }) { index, item ->
                        when (item) {
                            is UnifiedFeedItem.Network -> NetworkFeedCard(
                                log = item.log,
                                itemNumber = index + 1,
                                compact = state.settings.compactDensity,
                                palette = palette,
                                onClick = { onIntent(InspectorIntent.OpenNetworkDetail(item.log)) },
                            )
                            is UnifiedFeedItem.Event -> EventFeedCard(
                                event = item.event,
                                itemNumber = index + 1,
                                compact = state.settings.compactDensity,
                                palette = palette,
                                onClick = { onIntent(InspectorIntent.OpenEventDetail(item.event)) },
                            )
                        }
                    }
                }
            }
        }
    }
}

// FilterPill moved to :feature Components.kt for sharing across tab modules.

@Composable
private fun FeedStatsRibbon(
    state: InspectorState,
    palette: AppTracePalette,
) {
    val errorCount = state.logs.count { it.isServerOrNetworkError || it.isClientError } + state.crashCount
    val avgDuration = state.logs.mapNotNull { it.durationMs }.takeIf { it.isNotEmpty() }?.average()?.toLong()
    val totalBytes = state.logs.sumOf { it.totalSizeBytes }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            StatMetric("Calls", state.logs.size.toString(), palette.primary, palette)
            StatMetric(
                "Errors",
                errorCount.toString(),
                if (errorCount > 0) palette.error else palette.success,
                palette,
            )
            StatMetric("Avg", avgDuration?.let { AppTraceFormat.duration(it) } ?: "—", palette.info, palette)
            StatMetric("Data", AppTraceFormat.bytes(totalBytes), palette.onSurface, palette)
        }
    }
}

@Composable
private fun StatMetric(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    palette: AppTracePalette,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            color = valueColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
        )
        Text(
            text = label,
            color = palette.onSurfaceVariant,
            fontSize = 10.sp,
        )
    }
}

@Composable
private fun NetworkFeedCard(
    log: NetworkLog,
    itemNumber: Int,
    compact: Boolean,
    palette: AppTracePalette,
    onClick: () -> Unit,
) {
    val tone = when {
        log.isServerOrNetworkError -> AppTraceTone.ERROR
        log.isClientError -> AppTraceTone.WARNING
        log.isSuccess -> AppTraceTone.SUCCESS
        else -> AppTraceTone.INFO
    }
    val fg = palette.toneFg(tone)
    val badge = log.statusCode?.toString() ?: if (log.error != null) "ERR" else "..."
    val isSlow = (log.durationMs ?: 0L) >= 1_000L
    val shortType = log.contentType?.substringBefore(";")?.substringAfterLast("/")?.uppercase()?.take(6)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 9.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = palette.toneBg(tone),
            border = BorderStroke(1.dp, fg.copy(alpha = if (palette.isDark) 0.35f else 0.25f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onClick),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(
                    start = if (compact) 10.dp else 12.dp,
                    end = if (compact) 8.dp else 10.dp,
                    top = if (compact) 12.dp else 15.dp,
                    bottom = if (compact) 9.dp else 12.dp,
                ),
            ) {
                AppTraceCountBadge(number = itemNumber, tone = tone, palette = palette)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = log.path,
                        color = palette.onSurface,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = FontFamily.Monospace,
                        maxLines = if (compact) 1 else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val sub = listOfNotNull(
                        log.host.takeIf { it.isNotEmpty() },
                        "MOCK".takeIf { log.isMocked },
                        shortType?.takeIf { it.isNotEmpty() },
                        log.error ?: log.statusMessage?.takeIf { it.isNotEmpty() && !it.equals("OK", true) },
                    ).joinToString(" · ")
                    if (sub.isNotEmpty()) {
                        Spacer(Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (log.isHttps) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                contentDescription = if (log.isHttps) "HTTPS" else "HTTP",
                                tint = if (log.isHttps) palette.success else palette.warning,
                                modifier = Modifier.size(12.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = sub,
                                color = palette.onSurfaceVariant,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = AppTraceFormat.duration(log.durationMs),
                                color = if (isSlow) palette.warning else palette.onSurfaceVariant,
                                fontWeight = if (isSlow) FontWeight.SemiBold else FontWeight.Normal,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                            )
                            Text(
                                text = AppTraceFormat.bytes(log.totalSizeBytes),
                                color = palette.onSurfaceVariant,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                            )
                        }
                        Text(
                            text = AppTraceFormat.time(log.requestTimeMillis),
                            color = palette.onSurfaceVariant,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = palette.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        // Top-right floating badges (half inside, half outside card border)
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-12).dp, y = (-10).dp)
                .background(palette.background, RoundedCornerShape(8.dp))
                .padding(horizontal = 3.dp),
        ) {
            AppTraceMethodBadge(method = log.method, palette = palette)
            AppTraceToneBadge(label = badge, tone = tone, palette = palette)
        }
    }
}

@Composable
private fun EventFeedCard(
    event: TraceEvent,
    itemNumber: Int,
    compact: Boolean,
    palette: AppTracePalette,
    onClick: () -> Unit,
) {
    val tone = when (event.type) {
        TraceEventType.CRASH -> AppTraceTone.ERROR
        TraceEventType.ANR -> AppTraceTone.WARNING
        TraceEventType.EVENT -> AppTraceTone.INFO
    }
    val fg = palette.toneFg(tone)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 9.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = palette.toneBg(tone),
            border = BorderStroke(1.dp, fg.copy(alpha = if (palette.isDark) 0.35f else 0.25f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onClick),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(
                    start = if (compact) 10.dp else 12.dp,
                    end = if (compact) 8.dp else 10.dp,
                    top = if (compact) 12.dp else 15.dp,
                    bottom = if (compact) 9.dp else 12.dp,
                ),
            ) {
                AppTraceCountBadge(number = itemNumber, tone = tone, palette = palette)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = event.title,
                        color = palette.onSurface,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = FontFamily.Monospace,
                        maxLines = if (compact) 1 else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (event.subtitle.isNotEmpty()) {
                        Text(
                            text = event.subtitle,
                            color = palette.onSurfaceVariant,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(event.meta, color = palette.onSurfaceVariant, fontSize = 11.sp)
                        Text(
                            text = AppTraceFormat.time(event.timestampMillis),
                            color = palette.onSurfaceVariant,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = palette.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        // Top-right floating badges (half inside, half outside card border)
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-12).dp, y = (-10).dp)
                .background(palette.background, RoundedCornerShape(8.dp))
                .padding(horizontal = 3.dp),
        ) {
            CommonBadge(
                text = event.secondaryLabel,
                contentColor = palette.onSurfaceVariant,
                containerColor = palette.surface,
                borderColor = palette.outlineVariant,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                horizontalPadding = 5.dp,
            )
            AppTraceToneBadge(label = event.type.badgeLabel, tone = tone, palette = palette)
        }
    }
}

@Preview(name = "Feed Tab — Light", showBackground = true, widthDp = 412, heightDp = 760)
@Composable
private fun FeedTabLightPreview() {
    val state = com.apptrace.feature.inspector.ui.PreviewSampleData.state(com.apptrace.domain.model.AppTraceThemeMode.LIGHT)
    com.apptrace.core.ui.theme.AppTraceTheme(themeMode = com.apptrace.domain.model.AppTraceThemeMode.LIGHT) {
        FeedTab(state = state, palette = com.apptrace.core.ui.theme.LocalAppTracePalette.current, onIntent = {})
    }
}

@Preview(name = "Feed Tab — Dark", showBackground = true, widthDp = 412, heightDp = 760)
@Composable
private fun FeedTabDarkPreview() {
    val state = com.apptrace.feature.inspector.ui.PreviewSampleData.state(com.apptrace.domain.model.AppTraceThemeMode.DARK)
    com.apptrace.core.ui.theme.AppTraceTheme(themeMode = com.apptrace.domain.model.AppTraceThemeMode.DARK) {
        FeedTab(state = state, palette = com.apptrace.core.ui.theme.LocalAppTracePalette.current, onIntent = {})
    }
}
