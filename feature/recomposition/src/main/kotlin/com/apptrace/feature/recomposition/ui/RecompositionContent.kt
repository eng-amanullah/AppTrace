package com.apptrace.feature.recomposition.ui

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
import androidx.compose.material.icons.rounded.Speed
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
import com.apptrace.feature.recomposition.tracker.RecompositionEntry
import com.apptrace.feature.recomposition.tracker.RecompositionStability
import com.apptrace.feature.recomposition.tracker.RecompositionTracker
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.ui.LocalAppTraceSettings
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun RecompositionScreen(
    palette: AppTracePalette,
    onIntent: (intent: InspectorIntent) -> Unit,
    searchVisible: Boolean = false,
    clearTrigger: Int = 0,
) {
    val entries by RecompositionTracker.entries.collectAsState()
    var showClearConfirm by remember { mutableStateOf(value = false) }

    LaunchedEffect(key1 = clearTrigger) {
        if (clearTrigger > 0 && entries.isNotEmpty()) {
            showClearConfirm = true
        }
    }

    RecompositionContent(
        entries = entries,
        palette = palette,
        searchVisible = searchVisible,
        onIntent = onIntent,
    )

    if (showClearConfirm) {
        DeleteConfirmBottomSheet(
            title = stringResource(id = R.string.apptrace_studio_recomp_clear_title),
            message = stringResource(id = R.string.apptrace_studio_recomp_clear_message, entries.size),
            palette = palette,
            confirmLabel = stringResource(id = R.string.apptrace_studio_clear),
            onConfirm = {
                showClearConfirm = false
                RecompositionTracker.clear()
            },
            onDismissRequest = { showClearConfirm = false },
        )
    }
}

@Composable
fun RecompositionContent(
    entries: List<RecompositionEntry>,
    palette: AppTracePalette,
    onIntent: (intent: InspectorIntent) -> Unit,
    searchVisible: Boolean = false,
) {
    val filters = RecompositionTracker.FILTERS
    val chipRowState = rememberLazyListState()
    var activeFilter by remember { mutableStateOf(value = "ALL") }
    var searchQuery by remember { mutableStateOf(value = "") }
    val expandedGroups = remember { mutableStateMapOf<String, Boolean>() }
    val groupEnabled = LocalAppTraceSettings.current.groupRecompositionItemsEnabled
    LaunchedEffect(key1 = searchVisible) {
        if (!searchVisible) searchQuery = ""
    }

    val countsByFilter = remember(key1 = entries) {
        buildMap<String, Int> {
            put("ALL", entries.size)
            entries.forEach { entry ->
                val label = entry.stability.label
                put(label, (get(label) ?: 0) + 1)
            }
        }
    }
    val unstableCount = countsByFilter[RecompositionStability.UNSTABLE.label] ?: 0
    val filtered = remember(key1 = entries, key2 = activeFilter, key3 = searchQuery) {
        val q = searchQuery.trim()
        entries.filter { entry ->
            val statusOk = activeFilter == "ALL" || entry.stability.label == activeFilter
            val queryOk = q.isEmpty() ||
                entry.name.containsIgnoreCase(other = q) ||
                entry.tag.containsIgnoreCase(other = q)
            statusOk && queryOk
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(color = palette.surface),
    ) {
        RecompositionFilterRow(
            filters = filters,
            activeFilter = activeFilter,
            listState = chipRowState,
            palette = palette,
            filterCount = { filter -> countsByFilter[filter] ?: 0 },
            onSelectFilter = { filter -> activeFilter = filter },
        )

        AnimatedVisibility(visible = searchVisible) {
            CommonSearchField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = stringResource(id = R.string.apptrace_studio_recomp_search_hint),
                palette = palette,
                autoFocus = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }

        if (entries.isNotEmpty()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(color = palette.surfaceContainerLow.copy(alpha = 0.6f))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            ) {
                Text(
                    text = stringResource(id = R.string.apptrace_studio_recomp_tracked_count, entries.size),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = palette.onSurfaceVariant,
                )
                Text(
                    text = stringResource(id = R.string.apptrace_studio_recomp_unstable_count, unstableCount),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (unstableCount > 0) palette.error else palette.success,
                )
            }
            HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant)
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
                        icon = Icons.Rounded.Speed,
                        title = stringResource(id = R.string.apptrace_studio_recomp_empty_title),
                        subtitle = stringResource(id = R.string.apptrace_studio_recomp_empty_subtitle),
                        palette = palette,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else {
                val dividerColor = palette.outlineVariant.copy(alpha = 0.6f)
                val listState = rememberLazyListState()
                val groupedEntries = remember(key1 = filtered, key2 = groupEnabled) {
                    if (groupEnabled) {
                        filtered.groupBy { it.tag.ifBlank { "Compose" } }.entries.toList()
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
                            ) { (tag, groupList) ->
                                if (groupList.size > 1) {
                                    val isExpanded = expandedGroups[tag] ?: false
                                    RecompositionGroupCard(
                                        groupTitle = tag,
                                        entries = groupList,
                                        isExpanded = isExpanded,
                                        palette = palette,
                                        onToggleExpanded = { expandedGroups[tag] = !isExpanded },
                                        onCopy = { entry ->
                                            val rateStr = String.format(Locale.US, "%.1f/s", entry.ratePerSecond)
                                            onIntent(
                                                InspectorIntent.CopyText(
                                                    label = entry.name,
                                                    text = "${entry.name}: ${entry.count}x ($rateStr, ${entry.stability.label})",
                                                ),
                                            )
                                        },
                                    )
                                } else {
                                    val entry = groupList.first()
                                    RecompositionRow(
                                        entry = entry,
                                        palette = palette,
                                        onCopy = {
                                            val rateStr = String.format(Locale.US, "%.1f/s", entry.ratePerSecond)
                                            onIntent(
                                                InspectorIntent.CopyText(
                                                    label = entry.name,
                                                    text = "${entry.name}: ${entry.count}x ($rateStr, ${entry.stability.label})",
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
                                key = { it.name },
                            ) { entry ->
                                RecompositionRow(
                                    entry = entry,
                                    palette = palette,
                                    onCopy = {
                                        val rateStr = String.format(Locale.US, "%.1f/s", entry.ratePerSecond)
                                        onIntent(
                                            InspectorIntent.CopyText(
                                                label = entry.name,
                                                text = "${entry.name}: ${entry.count}x ($rateStr, ${entry.stability.label})",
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
}

private val previewRecompEntries = listOf(
    RecompositionEntry("ProductCard", "Home", 48, 1000L, 6000L, 106L, 9.4f, RecompositionStability.UNSTABLE),
    RecompositionEntry("CartBadge", "TopBar", 12, 1000L, 7000L, 545L, 1.8f, RecompositionStability.WARM),
    RecompositionEntry("SettingsHeader", "Settings", 2, 1000L, 9000L, 8000L, 0.1f, RecompositionStability.STABLE),
)

@Preview(name = "RecompositionContent — Light", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun RecompositionLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        RecompositionContent(
            entries = previewRecompEntries,
            palette = LocalAppTracePalette.current,
            onIntent = {},
        )
    }
}
