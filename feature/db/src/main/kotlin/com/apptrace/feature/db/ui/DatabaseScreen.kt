package com.apptrace.feature.db.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.mvi.InspectorState
import com.apptrace.feature.inspector.utils.InspectorActivityHolder

/**
 * Stateful Route for the Database tab.
 * Owns [DatabaseViewModel] and triggers DB auto-refresh; delegates pure UI to [DatabaseContent].
 */
@Composable
fun DatabaseTab(
    state: InspectorState,
    palette: AppTracePalette,
    onIntent: (InspectorIntent) -> Unit,
    viewModel: DatabaseViewModel = viewModel(),
) {
    LaunchedEffect(key1 = Unit) {
        InspectorActivityHolder.onRefreshDb?.invoke()
    }
    val uiState by viewModel.state.collectAsState()
    val localDbTables = remember(key1 = state.dbTables) {
        viewModel.localDbTables(tables = state.dbTables)
    }
    val preferenceTables = remember(key1 = state.dbTables) {
        viewModel.preferenceTables(tables = state.dbTables)
    }

    DatabaseContent(
        localDbTables = localDbTables,
        preferenceTables = preferenceTables,
        initialTabIndex = state.activeDbTab,
        interfaceMode = state.settings.interfaceMode,
        dbSearch = state.dbSearch,
        revealedTables = state.revealedTables,
        uiState = uiState,
        palette = palette,
        filterRows = { table, query -> viewModel.filterRows(table = table, searchQuery = query) },
        isTableMasked = { table, revealed -> viewModel.isTableMasked(table = table, revealedTables = revealed) },
        onRefreshDb = { InspectorActivityHolder.onRefreshDb?.invoke() },
        onTabChanged = { index -> onIntent(InspectorIntent.SelectDbTab(index = index)) },
        onEvent = viewModel::onEvent,
        onIntent = onIntent,
    )
}
