package com.apptrace.feature.db.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonEmptyState
import com.apptrace.core.ui.common.CommonSearchField
import com.apptrace.core.ui.common.CommonTabBar
import com.apptrace.core.ui.common.CommonTabItem
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.DbStoreType
import com.apptrace.domain.model.DbTable
import com.apptrace.feature.db.composable.DatabaseTableChipRow
import com.apptrace.feature.db.composable.DbTableCard
import com.apptrace.feature.db.contract.DatabaseState
import com.apptrace.feature.db.contract.DatabaseEvent
import com.apptrace.feature.inspector.mvi.InspectorIntent
import kotlinx.coroutines.launch

/**
 * Pure stateless UI for the Database tab (`Local DB` | `Preference`).
 * Receives [DatabaseState] and emits [DatabaseEvent].
 */
@Composable
fun DatabaseContent(
    localDbTables: List<DbTable>,
    preferenceTables: List<DbTable>,
    dbSearch: String,
    revealedTables: Set<String>,
    uiState: DatabaseState,
    palette: AppTracePalette,
    filterRows: (DbTable, String) -> List<Map<String, String?>>,
    isTableMasked: (DbTable, Set<String>) -> Boolean,
    onRefreshDb: () -> Unit,
    onEvent: (DatabaseEvent) -> Unit,
    onIntent: (InspectorIntent) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val categoryPagerState = rememberPagerState(pageCount = { 2 })
    val tabs = listOf(
        CommonTabItem(label = stringResource(id = R.string.apptrace_db_tab_local, localDbTables.size)),
        CommonTabItem(label = stringResource(id = R.string.apptrace_db_tab_preference, preferenceTables.size)),
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(color = palette.background),
    ) {
        CommonTabBar(
            tabs = tabs,
            selectedIndex = categoryPagerState.currentPage,
            palette = palette,
            onTabSelected = { index ->
                scope.launch { categoryPagerState.animateScrollToPage(page = index) }
            },
        )

        HorizontalPager(
            state = categoryPagerState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(weight = 1f),
        ) { pageIndex ->
            val isPrefs = pageIndex == 1
            val tables = if (isPrefs) preferenceTables else localDbTables

            if (tables.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(color = palette.background),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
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
                val tableChipRowState = rememberLazyListState()
                val safeIdx = if (isPrefs) {
                    uiState.selectedPrefTableIndex.coerceIn(minimumValue = 0, maximumValue = tables.lastIndex)
                } else {
                    uiState.selectedLocalTableIndex.coerceIn(minimumValue = 0, maximumValue = tables.lastIndex)
                }
                val table = tables[safeIdx]
                val isMasked = isTableMasked(table, revealedTables)
                val rows = filterRows(table, dbSearch)

                Column(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(space = 10.dp),
                    ) {
                        DatabaseTableChipRow(
                            tables = tables,
                            selectedIndex = safeIdx,
                            listState = tableChipRowState,
                            palette = palette,
                            onSelectIndex = { idx ->
                                onEvent(
                                    DatabaseEvent.SelectTable(
                                        isPreferenceTab = isPrefs,
                                        index = idx,
                                    ),
                                )
                            },
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            CommonSearchField(
                                value = dbSearch,
                                onValueChange = { onIntent(InspectorIntent.UpdateDbSearch(query = it)) },
                                placeholder = stringResource(id = R.string.apptrace_search_db_hint),
                                palette = palette,
                                modifier = Modifier.weight(weight = 1f),
                            )
                            IconButton(onClick = onRefreshDb) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = stringResource(id = R.string.apptrace_refresh_db_cd),
                                    tint = palette.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    DbTableCard(
                        table = table,
                        rows = rows,
                        isMasked = isMasked,
                        palette = palette,
                        onToggleReveal = {
                            onEvent(
                                DatabaseEvent.ToggleReveal(
                                    tableName = table.name,
                                    onIntent = onIntent,
                                ),
                            )
                        },
                        onCopyJson = {
                            onEvent(
                                DatabaseEvent.CopyTableJson(
                                    table = table,
                                    onIntent = onIntent,
                                ),
                            )
                        },
                        onClear = {
                            onEvent(
                                DatabaseEvent.ClearTable(
                                    tableName = table.name,
                                    onIntent = onIntent,
                                ),
                            )
                        },
                    )
                }
            }
        }
    }
}

private val previewLocalTables = listOf(
    DbTable(
        name = "app.users",
        type = DbStoreType.ROOM,
        columns = listOf("id", "name", "role"),
        rows = listOf(mapOf("id" to "1", "name" to "Aman", "role" to "admin")),
        updatedAtMillis = 1_700_000_000_000L,
    ),
)

@Preview(name = "DatabaseContent — Light", showBackground = true, widthDp = 412, heightDp = 700)
@Composable
private fun DatabaseContentLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        DatabaseContent(
            localDbTables = previewLocalTables,
            preferenceTables = emptyList(),
            dbSearch = "",
            revealedTables = emptySet(),
            uiState = DatabaseState(),
            palette = LocalAppTracePalette.current,
            filterRows = { table, _ -> table.rows },
            isTableMasked = { table, _ -> table.sensitive },
            onRefreshDb = {},
            onEvent = {},
            onIntent = {},
        )
    }
}

@Preview(name = "DatabaseContent — Dark", showBackground = true, widthDp = 412, heightDp = 700)
@Composable
private fun DatabaseContentDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        DatabaseContent(
            localDbTables = previewLocalTables,
            preferenceTables = emptyList(),
            dbSearch = "",
            revealedTables = emptySet(),
            uiState = DatabaseState(),
            palette = LocalAppTracePalette.current,
            filterRows = { table, _ -> table.rows },
            isTableMasked = { table, _ -> table.sensitive },
            onRefreshDb = {},
            onEvent = {},
            onIntent = {},
        )
    }
}
