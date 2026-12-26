package com.apptrace.feature.mock.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.mvi.InspectorState

/**
 * Stateful Route for the Mocks tab.
 * Owns [MocksViewModel] and delegates pure UI rendering to [MocksContent].
 */
@Composable
fun MocksTab(
    state: InspectorState,
    palette: AppTracePalette,
    onIntent: (intent: InspectorIntent) -> Unit,
    viewModel: MocksViewModel = viewModel(),
) {
    val activeCount = remember(key1 = state.mockRules) {
        viewModel.activeCount(rules = state.mockRules)
    }
    val groupByEndpoint = state.settings.groupMockItemsEnabled
    val groupedRules = remember(key1 = state.mockRules, key2 = groupByEndpoint) {
        if (groupByEndpoint) {
            viewModel.groupRulesByEndpoint(rules = state.mockRules)
        } else {
            state.mockRules.map { listOf(it) }
        }
    }

    MocksContent(
        mockRules = state.mockRules,
        groupedRules = groupedRules,
        activeCount = activeCount,
        groupByEndpoint = groupByEndpoint,
        isLoading = state.isMocksLoading,
        palette = palette,
        onEvent = viewModel::onEvent,
        onIntent = onIntent,
    )
}
