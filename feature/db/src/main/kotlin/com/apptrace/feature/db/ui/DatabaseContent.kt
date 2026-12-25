package com.apptrace.feature.db.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonEmptyState
import com.apptrace.core.ui.common.CommonScrollJumpBox
import com.apptrace.core.ui.common.CommonTabBar
import com.apptrace.core.ui.common.CommonTabItem
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.DbStoreType
import com.apptrace.domain.model.DbTable
import com.apptrace.feature.db.contract.DatabaseEvent
import com.apptrace.feature.db.contract.DatabaseState
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.navigation.DbTableDetailRoute
import com.apptrace.core.ui.common.CommonCardListShimmer
import kotlinx.coroutines.launch

/**
 * Pure stateless UI for the Storage / Database tab matching the AppTrace Minimal design:
 * 2-tab underline strip (`Local DB` | `Preferences`), summary header bar, flat hairline rows.
 */
@Composable
fun DatabaseContent(
    localDbTables: List<DbTable>,
    preferenceTables: List<DbTable>,
    initialTabIndex: Int = 0,
    dbSearch: String,
    revealedTables: Set<String>,
    isLoading: Boolean = false,
    uiState: DatabaseState,
    palette: AppTracePalette,
    filterRows: (DbTable, String) -> List<Map<String, String?>>,
    isTableMasked: (DbTable, Set<String>) -> Boolean,
    onRefreshDb: () -> Unit,
    onTabChanged: (Int) -> Unit = {},
    onEvent: (DatabaseEvent) -> Unit,
    onIntent: (InspectorIntent) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val categoryPagerState = rememberPagerState(
        initialPage = initialTabIndex.coerceIn(minimumValue = 0, maximumValue = 1),
        pageCount = { 2 },
    )
    LaunchedEffect(key1 = categoryPagerState.currentPage) {
        onTabChanged(categoryPagerState.currentPage)
    }
    val tabs = listOf(
        stringResource(id = R.string.apptrace_db_tab_local, localDbTables.size),
        stringResource(id = R.string.apptrace_db_tab_preference, preferenceTables.size),
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(color = palette.surface),
    ) {
        CommonTabBar(
            tabs = tabs.map { label -> CommonTabItem(label = label) },
            selectedIndex = categoryPagerState.currentPage,
            palette = palette,
            onTabSelected = { index ->
                scope.launch { categoryPagerState.scrollToPage(page = index) }
            },
        )

        HorizontalPager(
            state = categoryPagerState,
            beyondViewportPageCount = (categoryPagerState.pageCount - 1).coerceAtLeast(minimumValue = 0),
            modifier = Modifier
                .fillMaxWidth()
                .weight(weight = 1f),
        ) { pageIndex ->
            val isPrefs = pageIndex == 1
            val tables = if (isPrefs) preferenceTables else localDbTables

            if (tables.isEmpty() && isLoading) {
                CommonCardListShimmer(palette = palette)
            } else if (tables.isEmpty()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(color = palette.surface),
                ) {
                    CommonEmptyState(
                        icon = Icons.Rounded.Storage,
                        title = if (isPrefs) {
                            stringResource(id = R.string.apptrace_db_no_preferences)
                        } else {
                            stringResource(id = R.string.apptrace_no_db_tables)
                        },
                        subtitle = if (isPrefs) {
                            stringResource(id = R.string.apptrace_db_no_preferences_subtitle)
                        } else {
                            stringResource(id = R.string.apptrace_db_no_tables_subtitle)
                        },
                        palette = palette,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    TextButton(onClick = onRefreshDb) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .size(size = 16.dp),
                        )
                        Text(text = stringResource(id = R.string.apptrace_refresh))
                    }
                }
            } else {
                val totalRows = tables.sumOf { it.rows.size }
                val listState = rememberLazyListState()
                var visibleCount by remember(key1 = pageIndex, key2 = tables.size) {
                    mutableIntStateOf(value = AppTraceConstants.DEFAULT_PAGE_SIZE)
                }
                val pagedTables = remember(key1 = tables, key2 = visibleCount) {
                    tables.take(n = visibleCount)
                }
                val shouldLoadMore by remember(key1 = listState, key2 = pagedTables.size, key3 = tables.size) {
                    derivedStateOf {
                        val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                        pagedTables.size < tables.size && lastVisible >= pagedTables.size - 3
                    }
                }
                LaunchedEffect(key1 = shouldLoadMore) {
                    if (shouldLoadMore) {
                        visibleCount += AppTraceConstants.DEFAULT_PAGE_SIZE
                    }
                }
                CommonScrollJumpBox(listState = listState, palette = palette) {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(all = 0.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .background(color = palette.surface),
                    ) {
                    item(key = "db_summary_$pageIndex") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(color = palette.surfaceContainerLow)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(space = 2.dp)) {
                                Text(
                                    text = if (isPrefs) "SharedPreferences / DataStore" else "Local Database",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.onSurface,
                                )
                                Text(
                                    text = "${tables.size} ${if (isPrefs) "stores" else "tables"} · $totalRows rows",
                                    fontSize = 12.sp,
                                    color = palette.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = if (isPrefs) "Prefs" else "SQLite",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.primary,
                            )
                        }
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = palette.outlineVariant.copy(alpha = 0.6f),
                        )
                    }

                    itemsIndexed(
                        items = pagedTables,
                        key = { _, table -> "${pageIndex}_${table.name}" },
                    ) { index, table ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onEvent(
                                        DatabaseEvent.SelectTable(
                                            isPreferenceTab = isPrefs,
                                            index = index,
                                        ),
                                    )
                                    onIntent(
                                        InspectorIntent.PushRoute(
                                            route = DbTableDetailRoute(
                                                table = table,
                                                isPreference = isPrefs,
                                            ),
                                        ),
                                    )
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                                modifier = Modifier
                                    .weight(weight = 1f)
                                    .padding(end = 12.dp),
                            ) {
                                Text(
                                    text = table.name,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.onSurface,
                                )
                                Text(
                                    text = table.effectiveColumns.joinToString(separator = ", "),
                                    fontSize = 12.sp,
                                    color = palette.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = "${table.rows.size} rows",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                color = palette.primary,
                            )
                        }
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = palette.outlineVariant.copy(alpha = 0.6f),
                        )
                    }
                }
                }
            }
        }
    }
}

private val previewLocalTables = listOf(
    DbTable(
        name = "user_sessions",
        type = DbStoreType.ROOM,
        columns = listOf("userId", "tokenExpiry", "partnerType"),
        rows = listOf(mapOf("userId" to "BD2000", "tokenExpiry" to "179801", "partnerType" to "RET")),
        updatedAtMillis = 0L,
    ),
    DbTable(
        name = "feature_flags",
        type = DbStoreType.ROOM,
        columns = listOf("flagKey", "enabled", "environment"),
        rows = listOf(mapOf("flagKey" to "mock_v2", "enabled" to "true", "environment" to "stage")),
        updatedAtMillis = 0L,
    ),
)

private val previewPrefTables = listOf(
    DbTable(
        name = "app_prefs.xml",
        type = DbStoreType.SHARED_PREFS,
        columns = listOf("key", "value"),
        rows = listOf(mapOf("key" to "environment", "value" to "stage")),
        updatedAtMillis = 0L,
    ),
)

@Preview(name = "DatabaseContent — Light", showBackground = true, widthDp = 390, heightDp = 760)
@Composable
private fun DatabaseContentLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        DatabaseContent(
            localDbTables = previewLocalTables,
            preferenceTables = previewPrefTables,
            dbSearch = "",
            revealedTables = emptySet(),
            uiState = DatabaseState(),
            palette = LocalAppTracePalette.current,
            filterRows = { table, _ -> table.rows },
            isTableMasked = { _, _ -> false },
            onRefreshDb = {},
            onEvent = {},
            onIntent = {},
        )
    }
}

@Preview(name = "DatabaseContent — Dark", showBackground = true, widthDp = 390, heightDp = 760)
@Composable
private fun DatabaseContentDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        DatabaseContent(
            localDbTables = previewLocalTables,
            preferenceTables = previewPrefTables,
            dbSearch = "",
            revealedTables = emptySet(),
            uiState = DatabaseState(),
            palette = LocalAppTracePalette.current,
            filterRows = { table, _ -> table.rows },
            isTableMasked = { _, _ -> false },
            onRefreshDb = {},
            onEvent = {},
            onIntent = {},
        )
    }
}
