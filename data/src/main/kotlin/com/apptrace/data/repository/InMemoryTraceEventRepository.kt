package com.apptrace.data.repository

import com.apptrace.domain.model.TraceEvent
import com.apptrace.domain.model.TraceEventType
import com.apptrace.domain.repository.TraceEventRepository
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
 * Thread-safe newest-first ring buffer implementation of [TraceEventRepository].
 * Call [attachPersistence] to flush crashes, ANRs, and events to disk so they
 * survive app crashes and restarts. Non-crash disk I/O runs on [Dispatchers.IO].
 */
class InMemoryTraceEventRepository(
    override var maxEvents: Int = 500,
    private var storageFile: File? = null,
) : TraceEventRepository {
    private val ioScope = CoroutineScope(context = SupervisorJob() + Dispatchers.IO)
    private var persistJob: Job? = null
    private val _events = MutableStateFlow<List<TraceEvent>>(value = emptyList())
    override val events: StateFlow<List<TraceEvent>> = _events.asStateFlow()
    private val _isLoaded = MutableStateFlow(value = storageFile == null)
    override val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    init {
        storageFile?.let { file ->
            ioScope.launch {
                try {
                    val saved = AppTraceJsonStore.readList(file = file, serializer = TraceEvent.serializer())
                    if (saved.isNotEmpty()) {
                        _events.update { current ->
                            (current + saved).distinctBy { it.id }
                                .sortedByDescending { it.timestampMillis }
                                .take(n = maxEvents.coerceAtLeast(minimumValue = 1))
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
                val saved = AppTraceJsonStore.readList(file = file, serializer = TraceEvent.serializer())
                if (saved.isNotEmpty()) {
                    _events.update { current ->
                        (current + saved).distinctBy { it.id }
                            .sortedByDescending { it.timestampMillis }
                            .take(n = maxEvents.coerceAtLeast(minimumValue = 1))
                    }
                }
            } finally {
                _isLoaded.value = true
            }
        }
    }

    override fun add(event: TraceEvent) {
        var snapshot: List<TraceEvent> = emptyList()
        _events.update { current ->
            snapshot = (listOf(event) + current).take(n = maxEvents.coerceAtLeast(minimumValue = 1))
            snapshot
        }
        val file = storageFile ?: return
        if (event.type == TraceEventType.CRASH) {
            // Write synchronously so uncaught crash events are persisted before process death.
            AppTraceJsonStore.writeList(file = file, serializer = TraceEvent.serializer(), items = snapshot)
        } else {
            persistAsync(snapshot)
        }
    }

    override fun removeByIds(ids: Set<String>) {
        if (ids.isEmpty()) return
        var changed = false
        var snapshot: List<TraceEvent> = emptyList()
        _events.update { current ->
            val filtered = current.filterNot { it.id in ids }
            changed = filtered.size != current.size
            snapshot = filtered
            filtered
        }
        if (changed) {
            persistAsync(snapshot)
        }
    }

    override fun clear() {
        _events.value = emptyList()
        persistAsync(emptyList())
    }

    /** Removes events older than [cutoffMillis] from memory and disk cache. */
    fun pruneOlderThan(cutoffMillis: Long) {
        var changed = false
        var snapshot: List<TraceEvent> = emptyList()
        _events.update { current ->
            val filtered = current.filter { it.timestampMillis >= cutoffMillis }
            changed = filtered.size != current.size
            snapshot = filtered
            filtered
        }
        if (changed) {
            persistAsync(snapshot)
        }
    }

    private fun persistAsync(snapshot: List<TraceEvent>) {
        val file = storageFile ?: return
        persistJob?.cancel()
        persistJob = ioScope.launch {
            delay(timeMillis = 200L)
            AppTraceJsonStore.writeList(file = file, serializer = TraceEvent.serializer(), items = snapshot)
        }
    }
}
