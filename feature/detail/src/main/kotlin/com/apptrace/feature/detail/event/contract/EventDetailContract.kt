package com.apptrace.feature.detail.event.contract

import com.apptrace.domain.model.TraceEvent
import com.apptrace.feature.inspector.mvi.InspectorIntent

/**
 * UI state for [com.apptrace.feature.detail.event.ui.EventDetailScreen].
 */
data class EventDetailState(
    val shareText: String = "",
    val canShare: Boolean = false,
)

/**
 * User events for [com.apptrace.feature.detail.event.ui.EventDetailScreen].
 */
sealed interface EventDetailEvent {
    data class LoadEvent(val event: TraceEvent) : EventDetailEvent
    data class Share(val event: TraceEvent, val onIntent: (intent: InspectorIntent) -> Unit) : EventDetailEvent
    data class CopyStackTrace(val stackTrace: String, val onIntent: (intent: InspectorIntent) -> Unit) : EventDetailEvent
    data class Close(val onIntent: (intent: InspectorIntent) -> Unit) : EventDetailEvent
}
