package com.apptrace.data.repository

import com.apptrace.domain.model.TraceEvent
import com.apptrace.domain.repository.TraceEventRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File

/**
 * Thread-safe newest-first ring buffer implementation of [TraceEventRepository].
 * Call [attachPersistence] to flush crashes, ANRs, and events to disk immediately
 * so they survive app crashes and restarts.
 */
class InMemoryTraceEventRepository(
    override var maxEvents: Int = 500,
    private var storageFile: File? = null,
) : TraceEventRepository {
    private val _events = MutableStateFlow<List<TraceEvent>>(emptyList())
    override val events: StateFlow<List<TraceEvent>> = _events.asStateFlow()

    init {
        storageFile?.let { file ->
            val saved = AppTraceJsonStore.readList(file, TraceEvent.serializer())
            if (saved.isNotEmpty()) _events.value = saved.take(maxEvents.coerceAtLeast(1))
        }
    }

    fun attachPersistence(file: File) {
        storageFile = file
        val saved = AppTraceJsonStore.readList(file, TraceEvent.serializer())
        if (saved.isNotEmpty()) {
            _events.update { current ->
                (current + saved).distinctBy { it.id }
                    .sortedByDescending { it.timestampMillis }
                    .take(maxEvents.coerceAtLeast(1))
            }
        }
    }

    override fun add(event: TraceEvent) {
        var snapshot: List<TraceEvent> = emptyList()
        _events.update { current ->
            snapshot = (listOf(event) + current).take(maxEvents.coerceAtLeast(1))
            snapshot
        }
        // Write synchronously so uncaught crash events are persisted before process death.
        storageFile?.let { AppTraceJsonStore.writeList(it, TraceEvent.serializer(), snapshot) }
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
            storageFile?.let { AppTraceJsonStore.writeList(it, TraceEvent.serializer(), snapshot) }
        }
    }

    override fun clear() {
        _events.value = emptyList()
        storageFile?.let { AppTraceJsonStore.writeList(it, TraceEvent.serializer(), emptyList()) }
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
            storageFile?.let { AppTraceJsonStore.writeList(it, TraceEvent.serializer(), snapshot) }
        }
    }
}
