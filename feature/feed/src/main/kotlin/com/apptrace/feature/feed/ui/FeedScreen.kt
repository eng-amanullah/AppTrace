package com.apptrace.feature.feed.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.mvi.InspectorState

/**
 * Stateful Route for the Feed tab.
 * Owns [FeedViewModel] and delegates pure UI rendering to [FeedContent].
 */
@Composable
fun FeedTab(
    state: InspectorState,
    palette: AppTracePalette,
    onIntent: (intent: InspectorIntent) -> Unit,
    viewModel: FeedViewModel = viewModel(),
) {
    val uiState by viewModel.state.collectAsState()

    FeedContent(
        state = state,
        uiState = uiState,
        palette = palette,
        methodCount = { method -> viewModel.methodCount(state = state, method = method) },
        onEvent = viewModel::onEvent,
        onIntent = onIntent,
    )
}
