package com.apptrace.feature.detail.network.ui

import androidx.lifecycle.ViewModel
import com.apptrace.core.common.extensions.containsIgnoreCase
import com.apptrace.core.common.extensions.equalsIgnoreCase
import com.apptrace.core.common.extensions.normalizeKey
import com.apptrace.core.common.utils.UrlUtils
import com.apptrace.domain.model.MockRule
import com.apptrace.domain.model.NetworkLog
import com.apptrace.feature.detail.network.contract.NetworkDetailState
import com.apptrace.feature.detail.network.contract.NetworkDetailEvent
import com.apptrace.feature.inspector.mvi.InspectorIntent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

/**
 * ViewModel holding search, share-sheet, endpoint mock filtering, and mock CRUD logic
 * for [com.apptrace.feature.detail.NetworkDetailScreen].
 */
class NetworkDetailViewModel : ViewModel() {
    private val _state = MutableStateFlow(value = NetworkDetailState())
    val state: StateFlow<NetworkDetailState> = _state.asStateFlow()

    fun onEvent(event: NetworkDetailEvent) {
        when (event) {
            NetworkDetailEvent.ToggleSearch -> toggleSearch()
            is NetworkDetailEvent.UpdateSearchQuery -> updateSearchQuery(query = event.query)
            NetworkDetailEvent.OpenShareSheet -> openShareSheet()
            NetworkDetailEvent.DismissShareSheet -> dismissShareSheet()
            is NetworkDetailEvent.EditMock -> editMock(rule = event.rule)
            NetworkDetailEvent.DismissMockEditor -> dismissMockEditor()
            is NetworkDetailEvent.SaveMock -> saveMock(
                rule = event.rule,
                onIntent = event.onIntent,
            )
            is NetworkDetailEvent.CreateMockFromResponse -> createMockFromResponse(
                log = event.log,
                onIntent = event.onIntent,
            )
            is NetworkDetailEvent.ToggleMock -> toggleMock(
                id = event.id,
                onIntent = event.onIntent,
            )
            is NetworkDetailEvent.DeleteMock -> deleteMock(
                id = event.id,
                onIntent = event.onIntent,
            )
            is NetworkDetailEvent.CopyCurl -> copyCurl(
                log = event.log,
                onIntent = event.onIntent,
            )
            is NetworkDetailEvent.ShareCurl -> shareCurl(
                log = event.log,
                onIntent = event.onIntent,
            )
        }
    }

    fun toggleSearch() {
        _state.update { current ->
            val nextShow = !current.showSearch
            current.copy(
                showSearch = nextShow,
                searchQuery = if (!nextShow) "" else current.searchQuery,
            )
        }
    }

    fun updateSearchQuery(query: String) {
        _state.update { it.copy(searchQuery = query) }
    }

    fun openShareSheet() {
        _state.update { it.copy(showShareSheet = true) }
    }

    fun dismissShareSheet() {
        _state.update { it.copy(showShareSheet = false) }
    }

    fun editMock(rule: MockRule) {
        _state.update { it.copy(editingMockRule = rule) }
    }

    fun dismissMockEditor() {
        _state.update { it.copy(editingMockRule = null) }
    }

    fun endpointPathFor(log: NetworkLog): String =
        UrlUtils.stripQuery(path = log.path)

    fun mocksForEndpoint(
        log: NetworkLog,
        allRules: List<MockRule>,
    ): List<MockRule> {
        val endpointPath = endpointPathFor(log = log)
        return allRules.filter { rule ->
            val methodMatch = rule.method == "*" || rule.method.equalsIgnoreCase(other = log.method)
            val pattern = rule.pathPattern.trim()
            val pathMatch = pattern.isNotEmpty() && (
                endpointPath.containsIgnoreCase(other = pattern) ||
                    log.url.containsIgnoreCase(other = pattern)
                )
            methodMatch && pathMatch
        }
    }

    fun groupMocksByEndpoint(rules: List<MockRule>): List<List<MockRule>> =
        rules.groupBy { it.pathPattern.normalizeKey() }.values.toList()

    fun activeMockCount(rules: List<MockRule>): Int =
        rules.count { it.enabled }

    fun shareTextFor(log: NetworkLog): String =
        log.toShareText()

    fun curlFor(log: NetworkLog): String =
        log.toCurl()

    fun copyCurl(log: NetworkLog, onIntent: (InspectorIntent) -> Unit) {
        onIntent(InspectorIntent.CopyText(label = "cURL", text = log.toCurl()))
    }

    fun shareCurl(log: NetworkLog, onIntent: (InspectorIntent) -> Unit) {
        onIntent(InspectorIntent.ShareText(subject = "cURL ${log.method}", text = log.toCurl()))
    }

    fun toggleMock(id: String, onIntent: (InspectorIntent) -> Unit) {
        onIntent(InspectorIntent.ToggleMockRule(id = id))
    }

    fun deleteMock(id: String, onIntent: (InspectorIntent) -> Unit) {
        onIntent(InspectorIntent.RemoveMockRule(id = id))
    }

    fun createMockFromResponse(
        log: NetworkLog,
        onIntent: (InspectorIntent) -> Unit,
    ) {
        val normalizedHeaders = log.responseHeaders
            .mapKeys { entry -> entry.key.trim().lowercase() }
            .filterKeys { key -> key.isNotEmpty() }
            .ifEmpty {
                mapOf("content-type" to (log.contentType ?: "application/json"))
            }
        val rule = MockRule(
            id = UUID.randomUUID().toString(),
            method = log.method,
            pathPattern = endpointPathFor(log = log),
            statusCode = log.statusCode ?: 200,
            responseBody = log.responseBody ?: "{}",
            responseHeaders = normalizedHeaders,
        )
        onIntent(InspectorIntent.AddMockRule(rule = rule))
    }

    fun saveMock(rule: MockRule, onIntent: (InspectorIntent) -> Unit) {
        onIntent(InspectorIntent.AddMockRule(rule = rule))
        dismissMockEditor()
    }
}
