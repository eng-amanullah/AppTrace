package com.apptrace.feature.lifecycle.ui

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.apptrace.feature.lifecycle.tracker.ActivityLifecycleTracker
import com.apptrace.feature.lifecycle.tracker.LifecycleEventEntry
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.ui.LocalAppTraceSettings
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LifecycleEventsScreen(
    palette: AppTracePalette,
    onIntent: (intent: InspectorIntent) -> Unit,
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
    onIntent: (intent: InspectorIntent) -> Unit,
    searchVisible: Boolean = false,
) {
    val events = ActivityLifecycleTracker.EVENTS
    val chipRowState = rememberLazyListState()
    var activeEvent by remember { mutableStateOf(value = "ALL") }
    var searchQuery by remember { mutableStateOf(value = "") }
    var selectedEntry by remember { mutableStateOf<LifecycleEventEntry?>(value = null) }
    val expandedGroups = remember { mutableStateMapOf<String, Boolean>() }
    val groupEnabled = LocalAppTraceSettings.current.groupLifecycleItemsEnabled
    val timeFormatter = remember {
        SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
    }
    LaunchedEffect(key1 = searchVisible) {
        if (!searchVisible) searchQuery = ""
    }

    val countsByEvent = remember(key1 = entries) {
        buildMap<String, Int> {
            put("ALL", entries.size)
            entries.forEach { entry ->
                put(entry.event, (get(entry.event) ?: 0) + 1)
            }
        }
    }

    val filtered = remember(key1 = entries, key2 = activeEvent, key3 = searchQuery) {
        val q = searchQuery.trim()
        entries.filter { entry ->
            val stateOk = activeEvent == "ALL" || entry.event == activeEvent
            val queryOk = q.isEmpty() ||
                entry.activityName.containsIgnoreCase(other = q) ||
                entry.fullName.containsIgnoreCase(other = q) ||
                entry.event.containsIgnoreCase(other = q)
            stateOk && queryOk
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(color = palette.surface),
    ) {
        LifecycleFilterRow(
            events = events,
            activeEvent = activeEvent,
            listState = chipRowState,
            palette = palette,
            eventCount = { event -> countsByEvent[event] ?: 0 },
            onSelectEvent = { event -> activeEvent = event },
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

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(weight = 1f),
        ) {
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
                val dividerColor = palette.outlineVariant.copy(alpha = 0.6f)
                val listState = rememberLazyListState()
                val groupedEntries = remember(key1 = filtered, key2 = groupEnabled) {
                    if (groupEnabled) {
                        filtered.groupBy { "${it.kind}:${it.fullName}" }.entries.toList()
                    } else {
                        emptyList()
                    }
                }
                CommonScrollJumpBox(listState = listState, palette = palette) {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(all = 0.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        if (groupEnabled) {
                            items(
                                items = groupedEntries,
                                key = { it.key },
                            ) { (key, groupList) ->
                                if (groupList.size > 1) {
                                    val isExpanded = expandedGroups[key] ?: false
                                    LifecycleGroupCard(
                                        entries = groupList,
                                        isExpanded = isExpanded,
                                        timeFormatter = timeFormatter,
                                        palette = palette,
                                        onToggleExpanded = { expandedGroups[key] = !isExpanded },
                                        onEntryClick = { entry -> selectedEntry = entry },
                                        onEntryCopy = { entry ->
                                            val durationPart = entry.durationMs?.let { " (${it} ms)" }.orEmpty()
                                            onIntent(
                                                InspectorIntent.CopyText(
                                                    label = entry.activityName,
                                                    text = "${entry.kind} ${entry.event} ${entry.fullName}$durationPart",
                                                ),
                                            )
                                        },
                                    )
                                } else {
                                    val entry = groupList.first()
                                    LifecycleEventRow(
                                        entry = entry,
                                        formattedTime = timeFormatter.format(Date(entry.timestampMillis)),
                                        palette = palette,
                                        onClick = { selectedEntry = entry },
                                        onCopy = {
                                            val durationPart = entry.durationMs?.let { " (${it} ms)" }.orEmpty()
                                            onIntent(
                                                InspectorIntent.CopyText(
                                                    label = entry.activityName,
                                                    text = "${entry.kind} ${entry.event} ${entry.fullName}$durationPart",
                                                ),
                                            )
                                        },
                                    )
                                    HorizontalDivider(thickness = 1.dp, color = dividerColor)
                                }
                            }
                        } else {
                            items(
                                items = filtered,
                                key = { it.id },
                            ) { entry ->
                                LifecycleEventRow(
                                    entry = entry,
                                    formattedTime = timeFormatter.format(Date(entry.timestampMillis)),
                                    palette = palette,
                                    onClick = { selectedEntry = entry },
                                    onCopy = {
                                        val durationPart = entry.durationMs?.let { " (${it} ms)" }.orEmpty()
                                        onIntent(
                                            InspectorIntent.CopyText(
                                                label = entry.activityName,
                                                text = "${entry.kind} ${entry.event} ${entry.fullName}$durationPart",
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

    selectedEntry?.let { entry ->
        LifecycleEventDetailSheet(
            entry = entry,
            formattedTime = timeFormatter.format(Date(entry.timestampMillis)),
            palette = palette,
            onCopy = {
                val durationPart = entry.durationMs?.let { " (${it} ms)" }.orEmpty()
                onIntent(
                    InspectorIntent.CopyText(
                        label = entry.activityName,
                        text = "${entry.kind} ${entry.event} ${entry.fullName}$durationPart",
                    ),
                )
            },
            onDismissRequest = { selectedEntry = null },
        )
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
