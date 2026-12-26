package com.apptrace.data.repository

import com.apptrace.domain.model.MockRule
import com.apptrace.domain.repository.MockRuleRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

/**
 * Thread-safe implementation of [MockRuleRepository].
 * Call [attachPersistence] to cache mock rules across crashes and restarts until
 * explicitly disabled or deleted. Disk I/O runs asynchronously on [Dispatchers.IO].
 */
class InMemoryMockRuleRepository(
    private var storageFile: File? = null,
) : MockRuleRepository {
    private val ioScope = CoroutineScope(context = SupervisorJob() + Dispatchers.IO)
    private var persistJob: Job? = null
    private val _rules = MutableStateFlow<List<MockRule>>(value = emptyList())
    override val rules: StateFlow<List<MockRule>> = _rules.asStateFlow()
    private val _isLoaded = MutableStateFlow(value = storageFile == null)
    override val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    init {
        storageFile?.let { file ->
            ioScope.launch {
                try {
                    val saved = AppTraceJsonStore.readList(file = file, serializer = MockRule.serializer())
                    if (saved.isNotEmpty()) {
                        _rules.update { current ->
                            (current + saved).distinctBy { it.id }
                        }
                    }
                } finally {
                    _isLoaded.value = true
                }
            }
        }
    }

    fun attachPersistence(file: File) {
        storageFile = file
        _isLoaded.value = false
        ioScope.launch {
            try {
                val saved = AppTraceJsonStore.readList(file = file, serializer = MockRule.serializer())
                if (saved.isNotEmpty()) {
                    _rules.update { current ->
                        (current + saved).distinctBy { it.id }
                    }
                }
            } finally {
                _isLoaded.value = true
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
        _rules.value.firstOrNull { it.matches(requestMethod = method, requestUrl = url) }

    override fun clear() {
        _rules.value = emptyList()
        persist(snapshot = emptyList())
    }

    private fun persist(snapshot: List<MockRule>) {
        val file = storageFile ?: return
        persistJob?.cancel()
        persistJob = ioScope.launch {
            delay(timeMillis = 200L)
            AppTraceJsonStore.writeList(file = file, serializer = MockRule.serializer(), items = snapshot)
        }
    }
}
