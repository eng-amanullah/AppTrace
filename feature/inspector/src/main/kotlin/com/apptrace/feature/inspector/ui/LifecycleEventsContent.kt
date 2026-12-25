package com.apptrace.feature.inspector.ui

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.extensions.containsIgnoreCase
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonEmptyState
import com.apptrace.core.ui.common.CommonScrollJumpBox
import com.apptrace.core.ui.common.CommonSearchField
import com.apptrace.core.ui.common.CommonTabBar
import com.apptrace.core.ui.common.CommonTabItem
import com.apptrace.core.ui.common.DeleteConfirmBottomSheet
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.inspector.devtools.ActivityLifecycleTracker
import com.apptrace.feature.inspector.devtools.LifecycleEventEntry
import com.apptrace.feature.inspector.mvi.InspectorIntent
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LifecycleEventsScreen(
    palette: AppTracePalette,
    onIntent: (InspectorIntent) -> Unit,
    searchVisible: Boolean = false,
    clearTrigger: Int = 0,
) {
    val entries by ActivityLifecycleTracker.entries.collectAsState()
    var showClearConfirm by remember { mutableStateOf(value = false) }

    LaunchedEffect(key1 = clearTrigger) {
        if (clearTrigger > 0 && entries.isNotEmpty()) {
            showClearConfirm = true
        }
    }

    LifecycleEventsContent(
        entries = entries,
        palette = palette,
        searchVisible = searchVisible,
        onIntent = onIntent,
    )

    if (showClearConfirm) {
        DeleteConfirmBottomSheet(
            title = stringResource(id = R.string.apptrace_studio_lifecycle_clear_title),
            message = stringResource(id = R.string.apptrace_studio_lifecycle_clear_message, entries.size),
            palette = palette,
            confirmLabel = stringResource(id = R.string.apptrace_studio_clear),
            onConfirm = {
                showClearConfirm = false
                ActivityLifecycleTracker.clear()
            },
            onDismissRequest = { showClearConfirm = false },
        )
    }
}

@Composable
fun LifecycleEventsContent(
    entries: List<LifecycleEventEntry>,
    palette: AppTracePalette,
    onIntent: (InspectorIntent) -> Unit,
    searchVisible: Boolean = false,
) {
    val events = ActivityLifecycleTracker.EVENTS
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { events.size })
    val scope = rememberCoroutineScope()
    var searchQuery by remember { mutableStateOf(value = "") }
    LaunchedEffect(key1 = searchVisible) {
        if (!searchVisible) searchQuery = ""
    }

    val tabs = remember {
        events.map { label -> CommonTabItem(label = label) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(color = palette.surface),
    ) {
        CommonTabBar(
            tabs = tabs,
            selectedIndex = pagerState.currentPage,
            palette = palette,
            onTabSelected = { index ->
                scope.launch { pagerState.scrollToPage(page = index) }
            },
        )

        AnimatedVisibility(visible = searchVisible) {
            CommonSearchField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = stringResource(id = R.string.apptrace_studio_lifecycle_search_hint),
                palette = palette,
                autoFocus = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }

        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = (pagerState.pageCount - 1).coerceAtLeast(minimumValue = 0),
            modifier = Modifier
                .fillMaxWidth()
                .weight(weight = 1f),
        ) { pageIndex ->
            val pageFilter = events[pageIndex]
            val filtered = remember(key1 = entries, key2 = pageFilter, key3 = searchQuery) {
                val q = searchQuery.trim()
                entries.filter { entry ->
                    val stateOk = pageFilter == "ALL" || entry.event == pageFilter
                    val queryOk = q.isEmpty() ||
                        entry.activityName.containsIgnoreCase(other = q) ||
                        entry.fullName.containsIgnoreCase(other = q) ||
                        entry.event.containsIgnoreCase(other = q)
                    stateOk && queryOk
                }
            }

            if (filtered.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(all = 24.dp),
                ) {
                    CommonEmptyState(
                        icon = Icons.Rounded.History,
                        title = stringResource(id = R.string.apptrace_studio_lifecycle_empty_title),
                        subtitle = stringResource(id = R.string.apptrace_studio_lifecycle_empty_subtitle),
                        palette = palette,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else {
                val timeFormatter = remember {
                    SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
                }
                val dividerColor = palette.outlineVariant.copy(alpha = 0.6f)
                val listState = rememberLazyListState()
                CommonScrollJumpBox(listState = listState, palette = palette) {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(all = 0.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(
                            items = filtered,
                            key = { it.id },
                        ) { entry ->
                            LifecycleEventRow(
                                entry = entry,
                                formattedTime = timeFormatter.format(Date(entry.timestampMillis)),
                                palette = palette,
                                onCopy = {
                                    val durationPart = entry.durationMs?.let { " (${it} ms)" }.orEmpty()
                                    onIntent(
                                        InspectorIntent.CopyText(
                                            label = entry.activityName,
                                            text = "${entry.event} ${entry.fullName}$durationPart",
                                        ),
                                    )
                                },
                            )
                            HorizontalDivider(thickness = 1.dp, color = dividerColor)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LifecycleEventRow(
    entry: LifecycleEventEntry,
    formattedTime: String,
    palette: AppTracePalette,
    onCopy: () -> Unit,
) {
    val badgeColor = when (entry.event) {
        "RESUMED" -> palette.success
        "DESTROYED" -> palette.error
        "PAUSED", "STOPPED" -> palette.warning
        else -> palette.primary
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(space = 10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCopy)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(
            text = entry.event.take(n = 3),
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = badgeColor,
            modifier = Modifier
                .background(
                    color = badgeColor.copy(alpha = 0.12f),
                    shape = CircleShape,
                )
                .padding(horizontal = 8.dp, vertical = 3.dp),
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 2.dp),
            modifier = Modifier.weight(weight = 1f),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = entry.activityName,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(weight = 1f)
                        .padding(end = 8.dp),
                )
                Text(
                    text = formattedTime,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = palette.onSurfaceVariant,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = entry.fullName,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = palette.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(weight = 1f)
                        .padding(end = 8.dp),
                )
                if (entry.durationMs != null) {
                    Text(
                        text = "${entry.durationMs} ms",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

private val previewLifecycleEntries = listOf(
    LifecycleEventEntry(1L, "MainActivity", "com.apptrace.sample.MainActivity", "RESUMED", 1_700_000_002_000L),
    LifecycleEventEntry(2L, "CheckoutActivity", "com.apptrace.sample.CheckoutActivity", "PAUSED", 1_700_000_001_500L, durationMs = 4_230L),
    LifecycleEventEntry(3L, "CheckoutActivity", "com.apptrace.sample.CheckoutActivity", "CREATED", 1_699_999_997_200L),
)

@Preview(name = "LifecycleEventsContent — Light", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun LifecycleEventsLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        LifecycleEventsContent(
            entries = previewLifecycleEntries,
            palette = LocalAppTracePalette.current,
            onIntent = {},
        )
    }
}
