package com.apptrace.feature.mock.contract

import com.apptrace.domain.model.MockRule
import com.apptrace.feature.inspector.mvi.InspectorIntent

/**
 * UI state for [com.apptrace.feature.mock.ui.MocksTab].
 */
data class MocksState(
    val showEditorScreen: Boolean = false,
    val editingRule: MockRule? = null,
)

/**
 * User events for [com.apptrace.feature.mock.ui.MocksTab].
 */
sealed interface MocksEvent {
    data object OpenCreateEditor : MocksEvent
    data class OpenEditEditor(val rule: MockRule) : MocksEvent
    data object DismissEditor : MocksEvent
    data class SaveRule(val rule: MockRule, val onIntent: (InspectorIntent) -> Unit) : MocksEvent
    data class ToggleRule(val id: String, val onIntent: (InspectorIntent) -> Unit) : MocksEvent
    data class DeleteRule(val id: String, val onIntent: (InspectorIntent) -> Unit) : MocksEvent
}
