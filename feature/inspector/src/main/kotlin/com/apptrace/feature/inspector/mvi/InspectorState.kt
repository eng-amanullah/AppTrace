package com.apptrace.feature.inspector.mvi

import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.common.extensions.containsIgnoreCase
import com.apptrace.core.common.extensions.equalsIgnoreCase
import com.apptrace.core.common.extensions.normalizeKey
import com.apptrace.core.mvi.MviState
import com.apptrace.domain.model.AppTraceSettings
import com.apptrace.domain.model.DbTable
import com.apptrace.domain.model.MockRule
import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.model.TraceEvent
import com.apptrace.domain.model.TraceEventType
import com.apptrace.feature.inspector.navigation.InspectorRoute

data class InspectorState(
    val activeHubTab: Int = 0,
    val activeFeedPageIndex: Int = 0,
    val activeDbTab: Int = 0,
    val networkDetailTabs: Map<String, Int> = emptyMap(),
    val eventDetailTabs: Map<String, Int> = emptyMap(),
    val activeHttpMethod: String = "ALL",
    val feedSearch: String = "",
    val dbSearch: String = "",
    val revealedTables: Set<String> = emptySet(),
    val seenItemIds: Set<String> = emptySet(),
    val isPaused: Boolean = false,
    val logs: List<NetworkLog> = emptyList(),
    val events: List<TraceEvent> = emptyList(),
    val mockRules: List<MockRule> = emptyList(),
    val dbTables: List<DbTable> = emptyList(),
    val settings: AppTraceSettings = AppTraceSettings(),
    val isFeedLoading: Boolean = false,
    val isMocksLoading: Boolean = false,
    val isDbLoading: Boolean = false,
    val routeStack: List<InspectorRoute> = emptyList(),
) : MviState {
    val currentRoute: InspectorRoute? get() = routeStack.lastOrNull()

    val activePage: FeedPageSpec
        get() = FEED_PAGES.getOrElse(index = activeFeedPageIndex) { FEED_PAGES.first() }

    val activeFilter: FeedFilter
        get() = activePage.filter

    val unifiedItems: List<UnifiedFeedItem>
        get() = (logs.map(UnifiedFeedItem::Network) + events.map(UnifiedFeedItem::Event))
            .sortedByDescending { it.sortTimeMillis }

    val crashCount: Int get() = events.count { it.type == TraceEventType.CRASH }
    val anrCount: Int get() = events.count { it.type == TraceEventType.ANR }
    val eventCount: Int get() = events.count { it.type == TraceEventType.EVENT }
    val alertCount: Int
        get() = logs.count { it.isClientError || it.isServerOrNetworkError } + crashCount + anrCount

    fun filteredItemsFor(spec: FeedPageSpec): List<UnifiedFeedItem> {
        val q = feedSearch.normalizeKey()
        return unifiedItems.filter { item ->
            when (item) {
                is UnifiedFeedItem.Network -> {
                    val l = item.log
                    if (spec.filter != FeedFilter.ALL && spec.filter != FeedFilter.HTTP) return@filter false
                    if (spec.filter == FeedFilter.HTTP && activeHttpMethod != "ALL" &&
                        !l.method.equalsIgnoreCase(other = activeHttpMethod)
                    ) return@filter false
                    if (q.isEmpty()) true else {
                        l.url.containsIgnoreCase(other = q) ||
                            l.method.containsIgnoreCase(other = q) ||
                            (l.statusCode?.toString()?.contains(other = q) == true) ||
                            (l.statusMessage?.containsIgnoreCase(other = q) == true) ||
                            (l.error?.containsIgnoreCase(other = q) == true) ||
                            (l.requestBody?.containsIgnoreCase(other = q) == true) ||
                            (l.responseBody?.containsIgnoreCase(other = q) == true) ||
                            l.requestHeaders.any { (k, v) ->
                                k.containsIgnoreCase(other = q) || v.containsIgnoreCase(other = q)
                            } ||
                            l.responseHeaders.any { (k, v) ->
                                k.containsIgnoreCase(other = q) || v.containsIgnoreCase(other = q)
                            }
                    }
                }
                is UnifiedFeedItem.Event -> {
                    val e = item.event
                    val matches = spec.filter == FeedFilter.ALL ||
                        (spec.filter == FeedFilter.CRASH && e.type == TraceEventType.CRASH) ||
                        (spec.filter == FeedFilter.ANR && e.type == TraceEventType.ANR) ||
                        (spec.filter == FeedFilter.EVENT && e.type == TraceEventType.EVENT)
                    if (!matches) return@filter false
                    if (q.isEmpty()) true else {
                        e.title.containsIgnoreCase(other = q) ||
                            e.subtitle.containsIgnoreCase(other = q) ||
                            e.type.badgeLabel.containsIgnoreCase(other = q)
                    }
                }
            }
        }
    }

    companion object {
        val HTTP_METHODS: List<String> = AppTraceConstants.HTTP_METHODS

        val FEED_PAGES = listOf(
            FeedPageSpec(filter = FeedFilter.ALL),
            FeedPageSpec(filter = FeedFilter.HTTP, method = "ALL"),
            FeedPageSpec(filter = FeedFilter.CRASH),
            FeedPageSpec(filter = FeedFilter.ANR),
            FeedPageSpec(filter = FeedFilter.EVENT),
        )

        fun pageIndexFor(filter: FeedFilter): Int {
            val idx = FEED_PAGES.indexOfFirst { it.filter == filter }
            return if (idx >= 0) idx else 0
        }
    }
}
