package com.apptrace.feature.mock.ui

import androidx.lifecycle.ViewModel
import com.apptrace.core.common.extensions.normalizeKey
import com.apptrace.domain.model.MockRule
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.mock.contract.MocksEvent

/**
 * ViewModel providing grouping and count helpers for [com.apptrace.feature.mock.ui.MocksTab].
 */
class MocksViewModel : ViewModel() {
    fun onEvent(event: MocksEvent) {
        when (event) {
            is MocksEvent.ToggleRule -> toggleRule(
                id = event.id,
                onIntent = event.onIntent,
            )
            is MocksEvent.DeleteRule -> deleteRule(
                id = event.id,
                onIntent = event.onIntent,
            )
        }
    }

    fun groupRulesByEndpoint(rules: List<MockRule>): List<List<MockRule>> =
        rules.groupBy { it.pathPattern.normalizeKey() }.values.toList()

    fun activeCount(rules: List<MockRule>): Int =
        rules.count { it.enabled }

    fun toggleRule(id: String, onIntent: (intent: InspectorIntent) -> Unit) {
        onIntent(InspectorIntent.ToggleMockRule(id = id))
    }

    fun deleteRule(id: String, onIntent: (intent: InspectorIntent) -> Unit) {
        onIntent(InspectorIntent.RemoveMockRule(id = id))
    }
}
