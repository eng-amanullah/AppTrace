package com.apptrace.domain.repository

import com.apptrace.domain.model.DbTable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Repository contract for local database snapshots. */
interface LocalDbRepository {
    val tables: StateFlow<List<DbTable>>
    val isLoaded: StateFlow<Boolean> get() = MutableStateFlow(value = true)
    fun upsertTable(table: DbTable)
    fun removeTable(name: String)
    fun clearTableRows(name: String)
    fun clearAll()
}
