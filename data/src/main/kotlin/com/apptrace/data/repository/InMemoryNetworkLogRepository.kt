package com.apptrace.data.repository

import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.repository.NetworkLogRepository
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
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Thread-safe newest-first ring buffer implementation of [NetworkLogRepository].
 * Call [attachPersistence] to survive app crashes and restarts automatically.
 *
 * Metadata is persisted in `network_logs.json` (tiny, loads instantly alongside
 * `trace_events.json`) while large request/response bodies are stored separately
 * under `network_bodies/` and hydrated lazily via [loadBodies].
 */
class InMemoryNetworkLogRepository(
    override var maxLogs: Int = 500,
    private var storageFile: File? = null,
) : NetworkLogRepository {
    private val ioScope = CoroutineScope(context = SupervisorJob() + Dispatchers.IO)
    private var persistJob: Job? = null
    private val _logs = MutableStateFlow<List<NetworkLog>>(value = emptyList())
    override val logs: StateFlow<List<NetworkLog>> = _logs.asStateFlow()
    private val _isLoaded = MutableStateFlow(value = storageFile == null)
    override val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    init {
        storageFile?.let { file ->
            loadIndexFromDisk(file = file)
        }
    }

    fun attachPersistence(file: File) {
        storageFile = file
        _isLoaded.value = false
        loadIndexFromDisk(file = file)
    }

    override fun add(log: NetworkLog) {
        var snapshot: List<NetworkLog> = emptyList()
        _logs.update { current ->
            snapshot = (listOf(log) + current).take(n = maxLogs.coerceAtLeast(minimumValue = 1))
            snapshot
        }
        val file = storageFile ?: return
        val bodyDir = NetworkBodyStore.dirFor(indexFile = file)
        ioScope.launch {
            NetworkBodyStore.writeBodies(dir = bodyDir, log = log)
        }
        persistIndexAsync(snapshot = snapshot)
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
            storageFile?.let { file ->
                val bodyDir = NetworkBodyStore.dirFor(indexFile = file)
                ioScope.launch {
                    NetworkBodyStore.deleteBodies(dir = bodyDir, ids = ids)
                }
            }
            persistIndexAsync(snapshot = snapshot)
        }
    }

    override fun clear() {
        _logs.value = emptyList()
        storageFile?.let { file ->
            val bodyDir = NetworkBodyStore.dirFor(indexFile = file)
            ioScope.launch {
                NetworkBodyStore.clearAll(dir = bodyDir)
            }
        }
        persistIndexAsync(snapshot = emptyList())
    }

    override suspend fun loadBodies(log: NetworkLog): NetworkLog {
        val file = storageFile ?: return log
        if (log.requestBody != null && log.responseBody != null) return log
        val bodyDir = NetworkBodyStore.dirFor(indexFile = file)
        return withContext(context = Dispatchers.IO) {
            val req = log.requestBody ?: NetworkBodyStore.readBody(dir = bodyDir, id = log.id, isRequest = true)
            val res = log.responseBody ?: NetworkBodyStore.readBody(dir = bodyDir, id = log.id, isRequest = false)
            if (req === log.requestBody && res === log.responseBody) {
                log
            } else {
                log.copy(requestBody = req, responseBody = res)
            }
        }
    }

    /** Removes logs older than [cutoffMillis] from memory and disk cache. */
    fun pruneOlderThan(cutoffMillis: Long) {
        var removedIds: List<String> = emptyList()
        var snapshot: List<NetworkLog> = emptyList()
        _logs.update { current ->
            val (kept, removed) = current.partition { it.requestTimeMillis >= cutoffMillis }
            removedIds = removed.map { it.id }
            snapshot = kept
            kept
        }
        if (removedIds.isNotEmpty()) {
            storageFile?.let { file ->
                val bodyDir = NetworkBodyStore.dirFor(indexFile = file)
                ioScope.launch {
                    NetworkBodyStore.deleteBodies(dir = bodyDir, ids = removedIds)
                }
            }
            persistIndexAsync(snapshot = snapshot)
        }
    }

    private fun loadIndexFromDisk(file: File) {
        ioScope.launch {
            try {
                val saved = AppTraceJsonStore.readList(file = file, serializer = NetworkLog.serializer())
                if (saved.isEmpty()) return@launch

                val bodyDir = NetworkBodyStore.dirFor(indexFile = file)
                var migratedLegacyBodies = false
                val metadataOnly = saved.map { log ->
                    if (log.requestBody != null || log.responseBody != null) {
                        migratedLegacyBodies = true
                        NetworkBodyStore.writeBodies(dir = bodyDir, log = log)
                        NetworkBodyStore.stripBodies(log = log)
                    } else {
                        log
                    }
                }

                _logs.update { current ->
                    (current + metadataOnly).distinctBy { it.id }
                        .sortedByDescending { it.requestTimeMillis }
                        .take(n = maxLogs.coerceAtLeast(minimumValue = 1))
                }

                if (migratedLegacyBodies) {
                    AppTraceJsonStore.writeList(file = file, serializer = NetworkLog.serializer(), items = metadataOnly)
                }
            } finally {
                _isLoaded.value = true
            }
        }
    }

    private fun persistIndexAsync(snapshot: List<NetworkLog>) {
        val file = storageFile ?: return
        val metadataOnly = snapshot.map { NetworkBodyStore.stripBodies(log = it) }
        persistJob?.cancel()
        persistJob = ioScope.launch {
            delay(timeMillis = 250L)
            AppTraceJsonStore.writeList(file = file, serializer = NetworkLog.serializer(), items = metadataOnly)
        }
    }
}
