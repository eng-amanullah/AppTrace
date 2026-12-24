package com.apptrace.feature.detail.network.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.domain.model.AppTraceInterfaceMode
import com.apptrace.domain.model.MockRule
import com.apptrace.domain.model.NetworkLog
import com.apptrace.feature.inspector.mvi.InspectorIntent

/**
 * Stateful Route for the Network Detail screen.
 * Owns [NetworkDetailViewModel], collects state, and delegates pure UI rendering to [NetworkDetailContent].
 */
@Composable
fun NetworkDetailScreen(
    log: NetworkLog,
    mockRules: List<MockRule>,
    initialTabIndex: Int = 0,
    interfaceMode: AppTraceInterfaceMode,
    palette: AppTracePalette,
    onIntent: (InspectorIntent) -> Unit,
    viewModel: NetworkDetailViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()
    val endpointPath = remember(key1 = log.path) {
        viewModel.endpointPathFor(log = log)
    }
    val endpointMocks = remember(
        key1 = mockRules,
        key2 = log.method,
        key3 = log.url,
    ) {
        viewModel.mocksForEndpoint(log = log, allRules = mockRules)
    }
    val groupedMocks = remember(key1 = endpointMocks) {
        viewModel.groupMocksByEndpoint(rules = endpointMocks)
    }
    val activeMockCount = remember(key1 = endpointMocks) {
        viewModel.activeMockCount(rules = endpointMocks)
    }
    val shareText = remember(key1 = log) {
        viewModel.shareTextFor(log = log)
    }
    val curl = remember(key1 = log) {
        viewModel.curlFor(log = log)
    }

    NetworkDetailContent(
        log = log,
        state = state,
        initialTabIndex = initialTabIndex,
        interfaceMode = interfaceMode,
        endpointPath = endpointPath,
        endpointMocks = endpointMocks,
        groupedMocks = groupedMocks,
        activeMockCount = activeMockCount,
        shareText = shareText,
        curl = curl,
        palette = palette,
        onTabChanged = { index ->
            onIntent(InspectorIntent.SelectNetworkDetailTab(logId = log.id, tabIndex = index))
        },
        onEvent = viewModel::onEvent,
        onIntent = onIntent,
    )
}
