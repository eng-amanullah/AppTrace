package com.apptrace.data.repository

import com.apptrace.domain.model.DbTable
import com.apptrace.domain.repository.LocalDbRepository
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
 * Thread-safe implementation of [LocalDbRepository].
 * Call [attachPersistence] to retain registered DB snapshots across crashes and restarts.
 * Disk I/O runs asynchronously on [Dispatchers.IO] so startup and UI stay responsive.
 */
class InMemoryLocalDbRepository(
    private var storageFile: File? = null,
) : LocalDbRepository {
    private val ioScope = CoroutineScope(context = SupervisorJob() + Dispatchers.IO)
    private var persistJob: Job? = null
    private val _tables = MutableStateFlow<List<DbTable>>(value = emptyList())
    override val tables: StateFlow<List<DbTable>> = _tables.asStateFlow()
    private val _isLoaded = MutableStateFlow(value = storageFile == null)
    override val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    init {
        storageFile?.let { file ->
            ioScope.launch {
                try {
                    val saved = AppTraceJsonStore.readList(file = file, serializer = DbTable.serializer())
                    if (saved.isNotEmpty()) {
                        _tables.update { current ->
                            (current + saved).distinctBy { it.name }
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
                val saved = AppTraceJsonStore.readList(file = file, serializer = DbTable.serializer())
                if (saved.isNotEmpty()) {
                    _tables.update { current ->
                        (current + saved).distinctBy { it.name }
                    }
                }
            } finally {
                _isLoaded.value = true
            }
        }
    }

    override fun upsertTable(table: DbTable) {
        var snapshot: List<DbTable> = emptyList()
        _tables.update { current ->
            val index = current.indexOfFirst { it.name == table.name }
            snapshot = if (index >= 0) {
                current.toMutableList().apply { set(index, table) }
            } else {
                current + table
            }
            snapshot
        }
        persist(snapshot)
    }

    override fun removeTable(name: String) {
        var snapshot: List<DbTable> = emptyList()
        _tables.update { current ->
            snapshot = current.filterNot { it.name == name }
            snapshot
        }
        persist(snapshot)
    }

    override fun clearTableRows(name: String) {
        var snapshot: List<DbTable> = emptyList()
        _tables.update { current ->
            snapshot = current.map { table ->
                if (table.name == name) {
                    table.copy(rows = emptyList(), updatedAtMillis = System.currentTimeMillis())
                } else {
                    table
                }
            }
            snapshot
        }
        persist(snapshot)
    }

    override fun clearAll() {
        _tables.value = emptyList()
        persist(snapshot = emptyList())
    }

    private fun persist(snapshot: List<DbTable>) {
        val file = storageFile ?: return
        persistJob?.cancel()
        persistJob = ioScope.launch {
            delay(timeMillis = 200L)
            AppTraceJsonStore.writeList(file = file, serializer = DbTable.serializer(), items = snapshot)
        }
    }
}
