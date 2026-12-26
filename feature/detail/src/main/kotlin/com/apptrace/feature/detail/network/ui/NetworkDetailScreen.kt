package com.apptrace.feature.detail.network.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.common.extensions.redactKeysCaseInsensitive
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.domain.model.MockRule
import com.apptrace.domain.model.NetworkLog
import com.apptrace.feature.inspector.mvi.InspectorIntent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Stateful Route for the Network Detail screen.
 * Owns [NetworkDetailViewModel], collects state, and delegates pure UI rendering to [NetworkDetailContent].
 */
@Composable
fun NetworkDetailScreen(
    log: NetworkLog,
    mockRules: List<MockRule>,
    initialTabIndex: Int = 0,
    redactSensitiveHeaders: Boolean = false,
    redactedHeaders: Set<String> = AppTraceConstants.DEFAULT_REDACTED_HEADERS,
    palette: AppTracePalette,
    loadBodies: (suspend (NetworkLog) -> NetworkLog)? = null,
    onIntent: (intent: InspectorIntent) -> Unit,
    viewModel: NetworkDetailViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()
    val hydrationState by produceState(
        initialValue = log to (loadBodies != null && (log.requestBody == null || log.responseBody == null)),
        key1 = log.id,
        key2 = log.requestBody?.length,
        key3 = log.responseBody?.length,
    ) {
        value = if (loadBodies != null && (log.requestBody == null || log.responseBody == null)) {
            loadBodies(log) to false
        } else {
            log to false
        }
    }
    val hydratedLog = hydrationState.first
    val isLoadingBodies = hydrationState.second
    val resolvedLog = remember(
        key1 = hydratedLog,
        key2 = redactSensitiveHeaders,
        key3 = redactedHeaders,
    ) {
        if (redactSensitiveHeaders && redactedHeaders.isNotEmpty()) {
            hydratedLog.copy(
                requestHeaders = hydratedLog.requestHeaders.redactKeysCaseInsensitive(
                    keysToRedact = redactedHeaders,
                ),
                responseHeaders = hydratedLog.responseHeaders.redactKeysCaseInsensitive(
                    keysToRedact = redactedHeaders,
                ),
            )
        } else {
            hydratedLog
        }
    }
    val endpointPath = remember(key1 = resolvedLog.path) {
        viewModel.endpointPathFor(log = resolvedLog)
    }
    val endpointMocks = remember(
        key1 = mockRules,
        key2 = resolvedLog.method,
        key3 = resolvedLog.url,
    ) {
        viewModel.mocksForEndpoint(log = resolvedLog, allRules = mockRules)
    }
    val groupedMocks = remember(key1 = endpointMocks) {
        viewModel.groupMocksByEndpoint(rules = endpointMocks)
    }
    val activeMockCount = remember(key1 = endpointMocks) {
        viewModel.activeMockCount(rules = endpointMocks)
    }
    // Only build the full share text (which can be multi-MB) when the share sheet is opened.
    val shareText by produceState(
        initialValue = "",
        keys = arrayOf<Any?>(
            state.showShareSheet,
            resolvedLog.id,
            resolvedLog.responseBody?.length,
            redactSensitiveHeaders,
        ),
    ) {
        if (!state.showShareSheet) {
            value = ""
            return@produceState
        }
        value = withContext(context = Dispatchers.Default) {
            viewModel.shareTextFor(log = resolvedLog)
        }
    }

    NetworkDetailContent(
        log = resolvedLog,
        state = state,
        initialTabIndex = initialTabIndex,
        endpointPath = endpointPath,
        endpointMocks = endpointMocks,
        groupedMocks = groupedMocks,
        activeMockCount = activeMockCount,
        shareText = shareText,
        isLoadingBodies = isLoadingBodies,
        palette = palette,
        onTabChanged = { index ->
            onIntent(InspectorIntent.SelectNetworkDetailTab(logId = resolvedLog.id, tabIndex = index))
        },
        onEvent = viewModel::onEvent,
        onIntent = onIntent,
    )
}
