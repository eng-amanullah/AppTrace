package com.apptrace.feature.inspector.contract

import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.model.TraceEvent
import com.apptrace.feature.inspector.mvi.InspectorIntent

/**
 * UI state for [com.apptrace.feature.inspector.ui.InspectorHubScreen].
 */
data class InspectorHubState(
    val showExportSheet: Boolean = false,
    val showClearConfirmSheet: Boolean = false,
)

/**
 * User events for [com.apptrace.feature.inspector.ui.InspectorHubScreen].
 */
sealed interface InspectorHubEvent {
    data object OpenExportSheet : InspectorHubEvent
    data object DismissExportSheet : InspectorHubEvent
    data class RequestClearFeed(
        val confirmBeforeClear: Boolean,
        val onIntent: (intent: InspectorIntent) -> Unit,
    ) : InspectorHubEvent

    data object DismissClearConfirmSheet : InspectorHubEvent
    data class ConfirmClearFeed(
        val doNotAskAgain: Boolean,
        val onIntent: (intent: InspectorIntent) -> Unit,
    ) : InspectorHubEvent

    data class TogglePause(
        val currentPaused: Boolean,
        val onIntent: (intent: InspectorIntent) -> Unit,
    ) : InspectorHubEvent

    data class SelectTab(
        val index: Int,
        val onIntent: (intent: InspectorIntent) -> Unit,
    ) : InspectorHubEvent

    data class ShareQaSummary(
        val logs: List<NetworkLog>,
        val events: List<TraceEvent>,
        val onIntent: (intent: InspectorIntent) -> Unit,
    ) : InspectorHubEvent

    data class ShareSessionTextFile(
        val logs: List<NetworkLog>,
        val events: List<TraceEvent>,
        val onIntent: (intent: InspectorIntent) -> Unit,
    ) : InspectorHubEvent

    data class ShareHarArchive(
        val logs: List<NetworkLog>,
        val onIntent: (intent: InspectorIntent) -> Unit,
    ) : InspectorHubEvent
}
