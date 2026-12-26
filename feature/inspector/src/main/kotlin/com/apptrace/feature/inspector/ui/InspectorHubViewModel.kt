package com.apptrace.feature.inspector.ui

import com.apptrace.core.common.constants.AppTraceConstants

import androidx.lifecycle.ViewModel
import com.apptrace.domain.export.HarFormatter
import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.model.TraceEvent
import com.apptrace.feature.inspector.contract.InspectorHubEvent
import com.apptrace.feature.inspector.contract.InspectorHubState
import com.apptrace.feature.inspector.mvi.InspectorIntent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * ViewModel holding hub sheet visibility, clear-feed confirmation, and session export logic
 * for [InspectorHubScreen].
 */
class InspectorHubViewModel : ViewModel() {
    private val _state = MutableStateFlow(value = InspectorHubState())
    val state: StateFlow<InspectorHubState> = _state.asStateFlow()

    fun onEvent(event: InspectorHubEvent) {
        when (event) {
            InspectorHubEvent.OpenExportSheet -> openExportSheet()
            InspectorHubEvent.DismissExportSheet -> dismissExportSheet()
            is InspectorHubEvent.RequestClearFeed -> requestClearFeed(
                confirmBeforeClear = event.confirmBeforeClear,
                onIntent = event.onIntent,
            )
            InspectorHubEvent.DismissClearConfirmSheet -> dismissClearConfirmSheet()
            is InspectorHubEvent.ConfirmClearFeed -> confirmClearFeed(
                dontAskAgain = event.doNotAskAgain,
                onIntent = event.onIntent,
            )
            is InspectorHubEvent.TogglePause -> togglePause(
                currentPaused = event.currentPaused,
                onIntent = event.onIntent,
            )
            is InspectorHubEvent.SelectTab -> selectTab(
                index = event.index,
                onIntent = event.onIntent,
            )
            is InspectorHubEvent.ShareQaSummary -> shareQaSummary(
                logs = event.logs,
                events = event.events,
                onIntent = event.onIntent,
            )
            is InspectorHubEvent.ShareSessionTextFile -> shareSessionTextFile(
                logs = event.logs,
                events = event.events,
                onIntent = event.onIntent,
            )
            is InspectorHubEvent.ShareHarArchive -> shareHarArchive(
                logs = event.logs,
                onIntent = event.onIntent,
            )
        }
    }

    private fun openExportSheet() {
        _state.update { it.copy(showExportSheet = true) }
    }

    private fun dismissExportSheet() {
        _state.update { it.copy(showExportSheet = false) }
    }

    private fun requestClearFeed(
        confirmBeforeClear: Boolean,
        onIntent: (intent: InspectorIntent) -> Unit,
    ) {
        if (confirmBeforeClear) {
            _state.update { it.copy(showClearConfirmSheet = true) }
        } else {
            onIntent(InspectorIntent.ClearFeed)
        }
    }

    private fun dismissClearConfirmSheet() {
        _state.update { it.copy(showClearConfirmSheet = false) }
    }

    private fun confirmClearFeed(
        dontAskAgain: Boolean,
        onIntent: (intent: InspectorIntent) -> Unit,
    ) {
        if (dontAskAgain) {
            onIntent(InspectorIntent.UpdateSettings { it.copy(confirmBeforeClear = false) })
        }
        onIntent(InspectorIntent.ClearFeed)
        _state.update { it.copy(showClearConfirmSheet = false) }
    }

    private fun togglePause(
        currentPaused: Boolean,
        onIntent: (intent: InspectorIntent) -> Unit,
    ) {
        onIntent(InspectorIntent.TogglePause(paused = !currentPaused))
    }

    private fun selectTab(
        index: Int,
        onIntent: (intent: InspectorIntent) -> Unit,
    ) {
        onIntent(InspectorIntent.SelectHubTab(index = index))
    }

    private fun shareQaSummary(
        logs: List<NetworkLog>,
        events: List<TraceEvent>,
        onIntent: (intent: InspectorIntent) -> Unit,
    ) {
        val summary = HarFormatter.toQaSummary(logs = logs, events = events)
        onIntent(
            InspectorIntent.ShareText(
                subject = "AppTrace Summary",
                text = summary,
            ),
        )
    }

    private fun shareSessionTextFile(
        logs: List<NetworkLog>,
        events: List<TraceEvent>,
        onIntent: (intent: InspectorIntent) -> Unit,
    ) {
        val text = buildString {
            appendLine(value = HarFormatter.toQaSummary(logs = logs, events = events))
            appendLine(value = "\n\n=== Captured Requests ===")
            logs.forEach { log ->
                appendLine(value = "\n----------------------------------------")
                appendLine(value = log.toShareText())
            }
        }
        onIntent(
            InspectorIntent.ShareFile(
                subject = "AppTrace Session Log",
                fileName = "apptrace_session_${System.currentTimeMillis()}.txt",
                mimeType = "text/plain",
                content = text,
            ),
        )
    }

    private fun shareHarArchive(
        logs: List<NetworkLog>,
        onIntent: (intent: InspectorIntent) -> Unit,
    ) {
        val har = HarFormatter.toHar(logs = logs)
        onIntent(
            InspectorIntent.ShareFile(
                subject = "AppTrace HAR Archive",
                fileName = "apptrace_session_${System.currentTimeMillis()}.har",
                mimeType = AppTraceConstants.MIME_JSON,
                content = har,
            ),
        )
    }
}
