package com.apptrace.data.repository

import com.apptrace.domain.model.MockRule
import com.apptrace.domain.repository.MockRuleRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Thread-safe implementation of [MockRuleRepository]. */
class InMemoryMockRuleRepository : MockRuleRepository {
    private val _rules = MutableStateFlow<List<MockRule>>(emptyList())
    override val rules: StateFlow<List<MockRule>> = _rules.asStateFlow()

    override fun add(rule: MockRule) {
        _rules.update { current ->
            val withoutSame = current.filterNot { it.id == rule.id }
            listOf(rule) + withoutSame
        }
    }

    override fun toggle(id: String) {
        _rules.update { current ->
            current.map { if (it.id == id) it.copy(enabled = !it.enabled) else it }
        }
    }

    override fun remove(id: String) {
        _rules.update { current -> current.filterNot { it.id == id } }
    }

    override fun findMatch(method: String, url: String): MockRule? =
        _rules.value.firstOrNull { it.matches(method, url) }

    override fun clear() {
        _rules.value = emptyList()
    }
}
