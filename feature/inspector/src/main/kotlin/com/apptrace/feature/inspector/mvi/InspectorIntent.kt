package com.apptrace.feature.inspector.mvi

import com.apptrace.core.mvi.MviIntent
import com.apptrace.domain.model.AppTraceSettings
import com.apptrace.domain.model.MockRule
import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.model.TraceEvent
import com.apptrace.feature.inspector.navigation.InspectorRoute

sealed interface InspectorIntent : MviIntent {
    data class SelectHubTab(val index: Int) : InspectorIntent
    data class SelectFeedPage(val pageIndex: Int) : InspectorIntent
    data class SelectDbTab(val index: Int) : InspectorIntent
    data class SelectNetworkDetailTab(val logId: String, val tabIndex: Int) : InspectorIntent
    data class SelectEventDetailTab(val eventId: String, val tabIndex: Int) : InspectorIntent
    data class SelectHttpMethod(val method: String) : InspectorIntent
    data class UpdateFeedSearch(val query: String) : InspectorIntent
    data class UpdateDbSearch(val query: String) : InspectorIntent
    data class ToggleDbReveal(val tableName: String) : InspectorIntent
    data class TogglePause(val paused: Boolean) : InspectorIntent
    data object ClearFeed : InspectorIntent
    data class DeleteFeedItems(
        val logIds: Set<String>,
        val eventIds: Set<String>,
    ) : InspectorIntent
    data class AddMockRule(val rule: MockRule) : InspectorIntent
    data class ToggleMockRule(val id: String) : InspectorIntent
    data class RemoveMockRule(val id: String) : InspectorIntent
    data class ClearDbTable(val name: String) : InspectorIntent
    data class UpdateSettings(val transform: (AppTraceSettings) -> AppTraceSettings) : InspectorIntent
    data class PushRoute(val route: InspectorRoute) : InspectorIntent
    data object PopRoute : InspectorIntent
    data class OpenNetworkDetail(val log: NetworkLog) : InspectorIntent
    data class OpenEventDetail(val event: TraceEvent) : InspectorIntent
    data class MarkItemSeen(val itemId: String) : InspectorIntent
    data class CopyText(val label: String, val text: String) : InspectorIntent
    data class ShareText(val subject: String, val text: String) : InspectorIntent
    data class ShareFile(
        val subject: String,
        val fileName: String,
        val mimeType: String,
        val content: String,
    ) : InspectorIntent
}
