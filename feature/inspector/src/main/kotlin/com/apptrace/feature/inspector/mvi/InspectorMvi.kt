package com.apptrace.feature.inspector.mvi

import com.apptrace.core.mvi.MviEffect
import com.apptrace.core.mvi.MviIntent
import com.apptrace.core.mvi.MviState
import com.apptrace.core.mvi.MviStore
import com.apptrace.domain.model.AppTraceSettings
import com.apptrace.domain.model.DbTable
import com.apptrace.domain.model.MockRule
import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.model.TraceEvent
import com.apptrace.domain.model.TraceEventType
import com.apptrace.domain.usecase.ClearDbTableUseCase
import com.apptrace.domain.usecase.ClearFeedUseCase
import com.apptrace.domain.usecase.ObserveInspectorSnapshotUseCase
import com.apptrace.domain.usecase.RemoveMockRuleUseCase
import com.apptrace.domain.usecase.SaveMockRuleUseCase
import com.apptrace.domain.usecase.ToggleMockRuleUseCase
import com.apptrace.domain.usecase.UpdateSettingsUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

enum class FeedFilter { ALL, HTTP, CRASH, ANR, EVENT }

data class FeedPageSpec(val filter: FeedFilter, val method: String = "ALL")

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

sealed interface InspectorIntent : MviIntent {
    data class SelectHubTab(val index: Int) : InspectorIntent
    data class SelectFeedPage(val pageIndex: Int) : InspectorIntent
    data class UpdateFeedSearch(val query: String) : InspectorIntent
    data class UpdateDbSearch(val query: String) : InspectorIntent
    data class ToggleDbReveal(val tableName: String) : InspectorIntent
    data class TogglePause(val paused: Boolean) : InspectorIntent
    data object ClearFeed : InspectorIntent
    data class AddMockRule(val rule: MockRule) : InspectorIntent
    data class ToggleMockRule(val id: String) : InspectorIntent
    data class RemoveMockRule(val id: String) : InspectorIntent
    data class ClearDbTable(val name: String) : InspectorIntent
    data class UpdateSettings(val transform: (AppTraceSettings) -> AppTraceSettings) : InspectorIntent
    data class OpenNetworkDetail(val log: NetworkLog) : InspectorIntent
    data class OpenEventDetail(val event: TraceEvent) : InspectorIntent
    data object CloseDetail : InspectorIntent
    data class CopyText(val label: String, val text: String) : InspectorIntent
    data class ShareText(val subject: String, val text: String) : InspectorIntent
    data class ShareFile(
        val subject: String,
        val fileName: String,
        val mimeType: String,
        val content: String,
    ) : InspectorIntent
}

data class InspectorState(
    val activeHubTab: Int = 0,
    val activeFeedPageIndex: Int = 0,
    val feedSearch: String = "",
    val dbSearch: String = "",
    val revealedTables: Set<String> = emptySet(),
    val isPaused: Boolean = false,
    val logs: List<NetworkLog> = emptyList(),
    val events: List<TraceEvent> = emptyList(),
    val mockRules: List<MockRule> = emptyList(),
    val dbTables: List<DbTable> = emptyList(),
    val settings: AppTraceSettings = AppTraceSettings(),
    val selectedLog: NetworkLog? = null,
    val selectedEvent: TraceEvent? = null,
) : MviState {
    val activePage: FeedPageSpec get() = FEED_PAGES.getOrElse(activeFeedPageIndex) { FEED_PAGES.first() }
    val activeFilter: FeedFilter get() = activePage.filter
    val activeHttpMethod: String get() = activePage.method

    val unifiedItems: List<UnifiedFeedItem>
        get() = (logs.map(UnifiedFeedItem::Network) + events.map(UnifiedFeedItem::Event))
            .sortedByDescending { it.sortTimeMillis }

    val crashCount: Int get() = events.count { it.type == TraceEventType.CRASH }
    val anrCount: Int get() = events.count { it.type == TraceEventType.ANR }
    val eventCount: Int get() = events.count { it.type == TraceEventType.EVENT }
    val alertCount: Int
        get() = logs.count { it.isClientError || it.isServerOrNetworkError } + crashCount + anrCount

    fun filteredItemsFor(spec: FeedPageSpec): List<UnifiedFeedItem> {
        val q = feedSearch.trim().lowercase()
        return unifiedItems.filter { item ->
            when (item) {
                is UnifiedFeedItem.Network -> {
                    val l = item.log
                    if (spec.filter != FeedFilter.ALL && spec.filter != FeedFilter.HTTP) return@filter false
                    if (spec.filter == FeedFilter.HTTP && spec.method != "ALL" &&
                        !l.method.equals(spec.method, ignoreCase = true)
                    ) return@filter false
                    if (q.isEmpty()) true else {
                        l.url.contains(q, ignoreCase = true) ||
                            l.method.contains(q, ignoreCase = true) ||
                            (l.statusCode?.toString()?.contains(q) == true) ||
                            (l.statusMessage?.contains(q, ignoreCase = true) == true) ||
                            (l.error?.contains(q, ignoreCase = true) == true) ||
                            (l.requestBody?.contains(q, ignoreCase = true) == true) ||
                            (l.responseBody?.contains(q, ignoreCase = true) == true) ||
                            l.requestHeaders.any { (k, v) -> k.contains(q, true) || v.contains(q, true) } ||
                            l.responseHeaders.any { (k, v) -> k.contains(q, true) || v.contains(q, true) }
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
                        e.title.contains(q, ignoreCase = true) ||
                            e.subtitle.contains(q, ignoreCase = true) ||
                            e.type.badgeLabel.contains(q, ignoreCase = true)
                    }
                }
            }
        }
    }

    companion object {
        val HTTP_METHODS = listOf("ALL", "GET", "POST", "PUT", "PATCH", "DELETE")

        val FEED_PAGES = listOf(
            FeedPageSpec(FeedFilter.ALL),
            FeedPageSpec(FeedFilter.HTTP, "ALL"),
            FeedPageSpec(FeedFilter.HTTP, "GET"),
            FeedPageSpec(FeedFilter.HTTP, "POST"),
            FeedPageSpec(FeedFilter.HTTP, "PUT"),
            FeedPageSpec(FeedFilter.HTTP, "PATCH"),
            FeedPageSpec(FeedFilter.HTTP, "DELETE"),
            FeedPageSpec(FeedFilter.CRASH),
            FeedPageSpec(FeedFilter.ANR),
            FeedPageSpec(FeedFilter.EVENT),
        )

        fun pageIndexFor(filter: FeedFilter, method: String = "ALL"): Int {
            val idx = FEED_PAGES.indexOfFirst {
                it.filter == filter && (filter != FeedFilter.HTTP || it.method == method)
            }
            return if (idx >= 0) idx else 0
        }
    }
}

sealed interface InspectorEffect : MviEffect {
    data class ShowMessage(val message: String) : InspectorEffect
    data class CopyToClipboard(val label: String, val text: String) : InspectorEffect
    data class SharePlainText(val subject: String, val text: String) : InspectorEffect
    data class ShareFileContent(
        val subject: String,
        val fileName: String,
        val mimeType: String,
        val content: String,
    ) : InspectorEffect
}

/**
 * Clean MVI Store powering both the full Inspector Hub and the floating mini-inspector.
 */
class InspectorStore(
    observeSnapshot: ObserveInspectorSnapshotUseCase,
    private val clearFeedUseCase: ClearFeedUseCase,
    private val saveMockRuleUseCase: SaveMockRuleUseCase,
    private val toggleMockRuleUseCase: ToggleMockRuleUseCase,
    private val removeMockRuleUseCase: RemoveMockRuleUseCase,
    private val clearDbTableUseCase: ClearDbTableUseCase,
    private val updateSettingsUseCase: UpdateSettingsUseCase,
    private val onPauseChanged: (Boolean) -> Unit,
    private val isPausedInitial: Boolean = false,
    scope: CoroutineScope,
) : MviStore<InspectorIntent, InspectorState, InspectorEffect>(
    initialState = InspectorState(isPaused = isPausedInitial),
) {
    init {
        scope.launch {
            observeSnapshot().collect { snap ->
                reduce {
                    copy(
                        logs = snap.logs,
                        events = snap.events,
                        mockRules = snap.rules,
                        dbTables = snap.tables,
                        settings = snap.settings,
                    )
                }
            }
        }
    }

    override fun dispatch(intent: InspectorIntent) {
        when (intent) {
            is InspectorIntent.SelectHubTab -> reduce { copy(activeHubTab = intent.index) }
            is InspectorIntent.SelectFeedPage -> reduce {
                copy(activeFeedPageIndex = intent.pageIndex.coerceIn(0, InspectorState.FEED_PAGES.lastIndex))
            }
            is InspectorIntent.UpdateFeedSearch -> reduce { copy(feedSearch = intent.query) }
            is InspectorIntent.UpdateDbSearch -> reduce { copy(dbSearch = intent.query) }
            is InspectorIntent.ToggleDbReveal -> reduce {
                val next = if (intent.tableName in revealedTables) revealedTables - intent.tableName
                else revealedTables + intent.tableName
                copy(revealedTables = next)
            }
            is InspectorIntent.TogglePause -> {
                onPauseChanged(intent.paused)
                reduce { copy(isPaused = intent.paused) }
            }
            InspectorIntent.ClearFeed -> {
                clearFeedUseCase()
                emitEffect(InspectorEffect.ShowMessage("Feed cleared"))
            }
            is InspectorIntent.AddMockRule -> {
                saveMockRuleUseCase(intent.rule)
                emitEffect(InspectorEffect.ShowMessage("Mock rule saved"))
            }
            is InspectorIntent.ToggleMockRule -> toggleMockRuleUseCase(intent.id)
            is InspectorIntent.RemoveMockRule -> removeMockRuleUseCase(intent.id)
            is InspectorIntent.ClearDbTable -> clearDbTableUseCase(intent.name)
            is InspectorIntent.UpdateSettings -> updateSettingsUseCase(intent.transform)
            is InspectorIntent.OpenNetworkDetail -> reduce {
                copy(selectedLog = intent.log, selectedEvent = null)
            }
            is InspectorIntent.OpenEventDetail -> reduce {
                copy(selectedEvent = intent.event, selectedLog = null)
            }
            InspectorIntent.CloseDetail -> reduce {
                copy(selectedLog = null, selectedEvent = null)
            }
            is InspectorIntent.CopyText -> {
                emitEffect(InspectorEffect.CopyToClipboard(intent.label, intent.text))
                emitEffect(InspectorEffect.ShowMessage("${intent.label} copied"))
            }
            is InspectorIntent.ShareText -> emitEffect(
                InspectorEffect.SharePlainText(intent.subject, intent.text),
            )
            is InspectorIntent.ShareFile -> emitEffect(
                InspectorEffect.ShareFileContent(
                    subject = intent.subject,
                    fileName = intent.fileName,
                    mimeType = intent.mimeType,
                    content = intent.content,
                ),
            )
        }
    }
}
