package com.apptrace.feature.mock.contract

import com.apptrace.domain.model.MockRule
import com.apptrace.feature.inspector.mvi.InspectorIntent

/**
 * User events for [com.apptrace.feature.mock.ui.MocksTab].
 * Mock editor visibility is owned by [com.apptrace.feature.inspector.mvi.InspectorState].
 */
sealed interface MocksEvent {
    data class ToggleRule(val id: String, val onIntent: (InspectorIntent) -> Unit) : MocksEvent
    data class DeleteRule(val id: String, val onIntent: (InspectorIntent) -> Unit) : MocksEvent
}
