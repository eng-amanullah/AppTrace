package com.apptrace.data.repository

import com.apptrace.domain.model.DbTable
import com.apptrace.domain.repository.LocalDbRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File

/**
 * Thread-safe implementation of [LocalDbRepository].
 * Call [attachPersistence] to retain registered DB snapshots across crashes and restarts.
 */
class InMemoryLocalDbRepository(
    private var storageFile: File? = null,
) : LocalDbRepository {
    private val _tables = MutableStateFlow<List<DbTable>>(emptyList())
    override val tables: StateFlow<List<DbTable>> = _tables.asStateFlow()

    init {
        storageFile?.let { file ->
            val saved = AppTraceJsonStore.readList(file, DbTable.serializer())
            if (saved.isNotEmpty()) _tables.value = saved
        }
    }

    fun attachPersistence(file: File) {
        storageFile = file
        val saved = AppTraceJsonStore.readList(file, DbTable.serializer())
        if (saved.isNotEmpty()) {
            _tables.update { current ->
                (current + saved).distinctBy { it.name }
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
        persist(emptyList())
    }

    private fun persist(snapshot: List<DbTable>) {
        storageFile?.let { AppTraceJsonStore.writeList(it, DbTable.serializer(), snapshot) }
    }
}
