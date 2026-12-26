package com.apptrace.feature.feed.contract

import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.model.TraceEvent
import com.apptrace.feature.inspector.mvi.InspectorIntent

/**
 * UI state for [com.apptrace.feature.feed.ui.FeedTab].
 */
data class FeedState(
    val pageVisibleCounts: Map<Int, Int> = emptyMap(),
)

/**
 * User events for [com.apptrace.feature.feed.ui.FeedTab].
 */
sealed interface FeedEvent {
    data class LoadMore(val pageIndex: Int, val totalCount: Int) : FeedEvent
    data class ResetPagination(val pageIndex: Int) : FeedEvent
    data class OpenNetwork(val log: NetworkLog, val onIntent: (intent: InspectorIntent) -> Unit) : FeedEvent
    data class OpenEvent(val event: TraceEvent, val onIntent: (intent: InspectorIntent) -> Unit) : FeedEvent
}
