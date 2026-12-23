package com.apptrace.data.repository

import com.apptrace.domain.model.MockRule
import com.apptrace.domain.repository.MockRuleRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File

/**
 * Thread-safe implementation of [MockRuleRepository].
 * Call [attachPersistence] to cache mock rules across crashes and restarts until
 * explicitly disabled or deleted.
 */
class InMemoryMockRuleRepository(
    private var storageFile: File? = null,
) : MockRuleRepository {
    private val _rules = MutableStateFlow<List<MockRule>>(emptyList())
    override val rules: StateFlow<List<MockRule>> = _rules.asStateFlow()

    init {
        storageFile?.let { file ->
            val saved = AppTraceJsonStore.readList(file, MockRule.serializer())
            if (saved.isNotEmpty()) _rules.value = saved
        }
    }

    fun attachPersistence(file: File) {
        storageFile = file
        val saved = AppTraceJsonStore.readList(file, MockRule.serializer())
        if (saved.isNotEmpty()) {
            _rules.update { current ->
                (current + saved).distinctBy { it.id }
            }
        }
    }

    override fun add(rule: MockRule) {
        var snapshot: List<MockRule> = emptyList()
        _rules.update { current ->
            val withoutSame = current.filterNot { it.id == rule.id }
            snapshot = listOf(rule) + withoutSame
            snapshot
        }
        persist(snapshot)
    }

    override fun toggle(id: String) {
        var snapshot: List<MockRule> = emptyList()
        _rules.update { current ->
            snapshot = current.map { if (it.id == id) it.copy(enabled = !it.enabled) else it }
            snapshot
        }
        persist(snapshot)
    }

    override fun remove(id: String) {
        var snapshot: List<MockRule> = emptyList()
        _rules.update { current ->
            snapshot = current.filterNot { it.id == id }
            snapshot
        }
        persist(snapshot)
    }

    override fun findMatch(method: String, url: String): MockRule? =
        _rules.value.firstOrNull { it.matches(method, url) }

    override fun clear() {
        _rules.value = emptyList()
        persist(emptyList())
    }

    private fun persist(snapshot: List<MockRule>) {
        storageFile?.let { AppTraceJsonStore.writeList(it, MockRule.serializer(), snapshot) }
    }
}
