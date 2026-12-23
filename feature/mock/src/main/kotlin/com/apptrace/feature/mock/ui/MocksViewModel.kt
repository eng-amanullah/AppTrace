package com.apptrace.feature.mock.ui

import androidx.lifecycle.ViewModel
import com.apptrace.core.common.extensions.normalizeKey
import com.apptrace.domain.model.MockRule
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.mock.contract.MocksState
import com.apptrace.feature.mock.contract.MocksEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * ViewModel holding grouping, editor sheet state, and CRUD dispatch logic for
 * [com.apptrace.feature.mock.Mocks Tab].
 */
class MocksViewModel : ViewModel() {
    private val _state = MutableStateFlow(value = MocksState())
    val state: StateFlow<MocksState> = _state.asStateFlow()

    fun onEvent(event: MocksEvent) {
        when (event) {
            MocksEvent.OpenCreateEditor -> openCreateEditor()
            is MocksEvent.OpenEditEditor -> openEditEditor(rule = event.rule)
            MocksEvent.DismissEditor -> dismissEditor()
            is MocksEvent.SaveRule -> saveRule(
                rule = event.rule,
                onIntent = event.onIntent,
            )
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

    fun openCreateEditor() {
        _state.update { it.copy(showEditorScreen = true, editingRule = null) }
    }

    fun openEditEditor(rule: MockRule) {
        _state.update { it.copy(showEditorScreen = true, editingRule = rule) }
    }

    fun dismissEditor() {
        _state.update { it.copy(showEditorScreen = false, editingRule = null) }
    }

    fun saveRule(rule: MockRule, onIntent: (InspectorIntent) -> Unit) {
        onIntent(InspectorIntent.AddMockRule(rule = rule))
        dismissEditor()
    }

    fun toggleRule(id: String, onIntent: (InspectorIntent) -> Unit) {
        onIntent(InspectorIntent.ToggleMockRule(id = id))
    }

    fun deleteRule(id: String, onIntent: (InspectorIntent) -> Unit) {
        onIntent(InspectorIntent.RemoveMockRule(id = id))
    }
}
