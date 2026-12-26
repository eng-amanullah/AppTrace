package com.apptrace.feature.detail.event.ui

import androidx.lifecycle.ViewModel
import com.apptrace.domain.model.TraceEvent
import com.apptrace.feature.detail.event.contract.EventDetailState
import com.apptrace.feature.detail.event.contract.EventDetailEvent
import com.apptrace.feature.inspector.mvi.InspectorIntent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * ViewModel holding share/copy formatting and action dispatch logic
 * for [EventDetailScreen].
 */
class EventDetailViewModel : ViewModel() {
    private val _state = MutableStateFlow(value = EventDetailState())
    val state: StateFlow<EventDetailState> = _state.asStateFlow()

    fun onEvent(event: EventDetailEvent) {
        when (event) {
            is EventDetailEvent.LoadEvent -> loadEvent(traceEvent = event.event)
            is EventDetailEvent.Share -> share(
                traceEvent = event.event,
                onIntent = event.onIntent,
            )
            is EventDetailEvent.CopyStackTrace -> copyStackTrace(
                stackTrace = event.stackTrace,
                onIntent = event.onIntent,
            )
            is EventDetailEvent.Close -> close(onIntent = event.onIntent)
        }
    }

    fun shareTextFor(traceEvent: TraceEvent): String =
        traceEvent.toShareText()

    private fun loadEvent(traceEvent: TraceEvent) {
        val shareText = shareTextFor(traceEvent = traceEvent)
        _state.update { current ->
            current.copy(
                shareText = shareText,
                canShare = shareText.isNotBlank(),
            )
        }
    }

    private fun share(
        traceEvent: TraceEvent,
        onIntent: (intent: InspectorIntent) -> Unit,
    ) {
        val text = shareTextFor(traceEvent = traceEvent)
        if (text.isNotBlank()) {
            onIntent(
                InspectorIntent.ShareText(
                    subject = traceEvent.title,
                    text = text,
                ),
            )
        }
    }

    private fun copyStackTrace(
        stackTrace: String,
        onIntent: (intent: InspectorIntent) -> Unit,
    ) {
        onIntent(
            InspectorIntent.CopyText(
                label = "Stack Trace",
                text = stackTrace,
            ),
        )
    }

    private fun close(onIntent: (intent: InspectorIntent) -> Unit) {
        onIntent(InspectorIntent.PopRoute)
    }
}
