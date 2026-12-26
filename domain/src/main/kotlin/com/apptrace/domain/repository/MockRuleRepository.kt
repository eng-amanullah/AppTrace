package com.apptrace.domain.repository

import com.apptrace.domain.model.MockRule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Repository contract for API mock rules. */
interface MockRuleRepository {
    val rules: StateFlow<List<MockRule>>
    val isLoaded: StateFlow<Boolean> get() = MutableStateFlow(value = true)
    fun add(rule: MockRule)
    fun toggle(id: String)
    fun remove(id: String)
    fun findMatch(method: String, url: String): MockRule?
    fun clear()
}
