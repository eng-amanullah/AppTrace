package com.apptrace.domain.repository

import com.apptrace.domain.model.DbTable
import kotlinx.coroutines.flow.StateFlow

/** Repository contract for local database snapshots. */
interface LocalDbRepository {
    val tables: StateFlow<List<DbTable>>
    fun upsertTable(table: DbTable)
    fun removeTable(name: String)
    fun clearTableRows(name: String)
    fun clearAll()
}
