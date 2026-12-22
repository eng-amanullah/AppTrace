package com.apptrace.domain.repository

import com.apptrace.domain.model.MockRule
import kotlinx.coroutines.flow.StateFlow

/** Repository contract for API mock rules. */
interface MockRuleRepository {
    val rules: StateFlow<List<MockRule>>
    fun add(rule: MockRule)
    fun toggle(id: String)
    fun remove(id: String)
    fun findMatch(method: String, url: String): MockRule?
    fun clear()
}
