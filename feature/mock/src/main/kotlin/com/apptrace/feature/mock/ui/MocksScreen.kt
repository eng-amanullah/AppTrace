package com.apptrace.feature.mock.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
    onIntent: (InspectorIntent) -> Unit,
    viewModel: MocksViewModel = viewModel(),
) {
    val uiState by viewModel.state.collectAsState()
    val activeCount = remember(key1 = state.mockRules) {
        viewModel.activeCount(rules = state.mockRules)
    }
    val groupedRules = remember(key1 = state.mockRules) {
        viewModel.groupRulesByEndpoint(rules = state.mockRules)
    }

    MocksContent(
        mockRules = state.mockRules,
        groupedRules = groupedRules,
        activeCount = activeCount,
        uiState = uiState,
        palette = palette,
        onEvent = viewModel::onEvent,
        onIntent = onIntent,
    )
}
