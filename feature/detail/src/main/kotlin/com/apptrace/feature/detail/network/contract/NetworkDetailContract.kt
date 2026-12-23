package com.apptrace.feature.detail.network.contract

import com.apptrace.domain.model.MockRule
import com.apptrace.domain.model.NetworkLog
import com.apptrace.feature.inspector.mvi.InspectorIntent

/**
 * UI state for [com.apptrace.feature.detail.network.ui.NetworkDetailScreen].
 */
data class NetworkDetailState(
    val showSearch: Boolean = false,
    val searchQuery: String = "",
    val showShareSheet: Boolean = false,
    val editingMockRule: MockRule? = null,
)

/**
 * User events for [com.apptrace.feature.detail.network.ui.NetworkDetailScreen].
 */
sealed interface NetworkDetailEvent {
    data object ToggleSearch : NetworkDetailEvent
    data class UpdateSearchQuery(val query: String) : NetworkDetailEvent
    data object OpenShareSheet : NetworkDetailEvent
    data object DismissShareSheet : NetworkDetailEvent
    data class EditMock(val rule: MockRule) : NetworkDetailEvent
    data object DismissMockEditor : NetworkDetailEvent
    data class SaveMock(val rule: MockRule, val onIntent: (InspectorIntent) -> Unit) : NetworkDetailEvent
    data class CreateMockFromResponse(val log: NetworkLog, val onIntent: (InspectorIntent) -> Unit) : NetworkDetailEvent
    data class ToggleMock(val id: String, val onIntent: (InspectorIntent) -> Unit) : NetworkDetailEvent
    data class DeleteMock(val id: String, val onIntent: (InspectorIntent) -> Unit) : NetworkDetailEvent
    data class CopyCurl(val log: NetworkLog, val onIntent: (InspectorIntent) -> Unit) : NetworkDetailEvent
    data class ShareCurl(val log: NetworkLog, val onIntent: (InspectorIntent) -> Unit) : NetworkDetailEvent
}
