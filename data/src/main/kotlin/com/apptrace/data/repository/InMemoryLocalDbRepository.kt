package com.apptrace.data.repository

import com.apptrace.domain.model.DbTable
import com.apptrace.domain.repository.LocalDbRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Thread-safe implementation of [LocalDbRepository]. */
class InMemoryLocalDbRepository : LocalDbRepository {
    private val _tables = MutableStateFlow<List<DbTable>>(emptyList())
    override val tables: StateFlow<List<DbTable>> = _tables.asStateFlow()

    override fun upsertTable(table: DbTable) {
        _tables.update { current ->
            val index = current.indexOfFirst { it.name == table.name }
            if (index >= 0) {
                current.toMutableList().apply { set(index, table) }
            } else {
                current + table
            }
        }
    }

    override fun removeTable(name: String) {
        _tables.update { current -> current.filterNot { it.name == name } }
    }

    override fun clearTableRows(name: String) {
        _tables.update { current ->
            current.map { table ->
                if (table.name == name) {
                    table.copy(rows = emptyList(), updatedAtMillis = System.currentTimeMillis())
                } else {
                    table
                }
            }
        }
    }

    override fun clearAll() {
        _tables.value = emptyList()
    }
}
