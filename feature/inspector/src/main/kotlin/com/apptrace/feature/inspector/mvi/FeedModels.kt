package com.apptrace.feature.inspector.mvi

import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.model.TraceEvent

enum class FeedFilter { ALL, HTTP, CRASH, ANR, EVENT }

data class FeedPageSpec(
    val filter: FeedFilter,
    val method: String = "ALL",
)

/** Unified chronological item for the Feed and floating mini-inspector. */
sealed interface UnifiedFeedItem {
    val id: String
    val sortTimeMillis: Long

    data class Network(val log: NetworkLog) : UnifiedFeedItem {
        override val id: String = "log_${log.id}"
        override val sortTimeMillis: Long = log.requestTimeMillis
    }

    data class Event(val event: TraceEvent) : UnifiedFeedItem {
        override val id: String = "ev_${event.id}"
        override val sortTimeMillis: Long = event.timestampMillis
    }
}
