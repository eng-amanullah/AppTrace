package com.apptrace.data.repository

import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.repository.NetworkLogRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File

/**
 * Thread-safe newest-first ring buffer implementation of [NetworkLogRepository].
 * Call [attachPersistence] to survive app crashes and restarts automatically.
 */
class InMemoryNetworkLogRepository(
    override var maxLogs: Int = 500,
    private var storageFile: File? = null,
) : NetworkLogRepository {
    private val _logs = MutableStateFlow<List<NetworkLog>>(emptyList())
    override val logs: StateFlow<List<NetworkLog>> = _logs.asStateFlow()

    init {
        storageFile?.let { file ->
            val saved = AppTraceJsonStore.readList(file, NetworkLog.serializer())
            if (saved.isNotEmpty()) _logs.value = saved.take(maxLogs.coerceAtLeast(1))
        }
    }

    fun attachPersistence(file: File) {
        storageFile = file
        val saved = AppTraceJsonStore.readList(file, NetworkLog.serializer())
        if (saved.isNotEmpty()) {
            _logs.update { current ->
                val merged = (current + saved).distinctBy { it.id }
                    .sortedByDescending { it.requestTimeMillis }
                    .take(maxLogs.coerceAtLeast(1))
                merged
            }
        }
    }

    override fun add(log: NetworkLog) {
        var snapshot: List<NetworkLog> = emptyList()
        _logs.update { current ->
            snapshot = (listOf(log) + current).take(maxLogs.coerceAtLeast(1))
            snapshot
        }
        storageFile?.let { AppTraceJsonStore.writeList(it, NetworkLog.serializer(), snapshot) }
    }

    override fun removeByIds(ids: Set<String>) {
        if (ids.isEmpty()) return
        var changed = false
        var snapshot: List<NetworkLog> = emptyList()
        _logs.update { current ->
            val filtered = current.filterNot { it.id in ids }
            changed = filtered.size != current.size
            snapshot = filtered
            filtered
        }
        if (changed) {
            storageFile?.let { AppTraceJsonStore.writeList(it, NetworkLog.serializer(), snapshot) }
        }
    }

    override fun clear() {
        _logs.value = emptyList()
        storageFile?.let { AppTraceJsonStore.writeList(it, NetworkLog.serializer(), emptyList()) }
    }

    /** Removes logs older than [cutoffMillis] from memory and disk cache. */
    fun pruneOlderThan(cutoffMillis: Long) {
        var changed = false
        var snapshot: List<NetworkLog> = emptyList()
        _logs.update { current ->
            val filtered = current.filter { it.requestTimeMillis >= cutoffMillis }
            changed = filtered.size != current.size
            snapshot = filtered
            filtered
        }
        if (changed) {
            storageFile?.let { AppTraceJsonStore.writeList(it, NetworkLog.serializer(), snapshot) }
        }
    }
}
