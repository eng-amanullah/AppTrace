package com.apptrace.feature.db.ui

import androidx.lifecycle.ViewModel
import com.apptrace.core.common.extensions.containsIgnoreCase
import com.apptrace.domain.model.DbStoreType
import com.apptrace.domain.model.DbTable
import com.apptrace.feature.db.contract.DatabaseState
import com.apptrace.feature.db.contract.DatabaseEvent
import com.apptrace.feature.inspector.mvi.InspectorIntent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * ViewModel holding category splitting, table selection, search filtering, and
 * masking logic for [com.apptrace.feature.db.DatabaseTab].
 */
class DatabaseViewModel : ViewModel() {
    private val _state = MutableStateFlow(value = DatabaseState())
    val state: StateFlow<DatabaseState> = _state.asStateFlow()

    fun onEvent(event: DatabaseEvent) {
        when (event) {
            is DatabaseEvent.SelectTable -> selectTable(
                isPreferenceTab = event.isPreferenceTab,
                index = event.index,
            )
            is DatabaseEvent.ToggleReveal -> toggleReveal(
                tableName = event.tableName,
                onIntent = event.onIntent,
            )
            is DatabaseEvent.CopyTableJson -> copyTableJson(
                table = event.table,
                onIntent = event.onIntent,
            )
            is DatabaseEvent.ClearTable -> clearTable(
                tableName = event.tableName,
                onIntent = event.onIntent,
            )
        }
    }

    fun localDbTables(tables: List<DbTable>): List<DbTable> =
        tables.filterNot { it.type in PREFERENCE_STORE_TYPES }

    fun preferenceTables(tables: List<DbTable>): List<DbTable> =
        tables.filter { it.type in PREFERENCE_STORE_TYPES }

    fun selectedTableIndex(
        isPreferenceTab: Boolean,
        tableCount: Int,
    ): Int {
        if (tableCount <= 0) return 0
        val raw = if (isPreferenceTab) {
            _state.value.selectedPrefTableIndex
        } else {
            _state.value.selectedLocalTableIndex
        }
        return raw.coerceIn(minimumValue = 0, maximumValue = tableCount - 1)
    }

    fun selectTable(
        isPreferenceTab: Boolean,
        index: Int,
    ) {
        _state.update { current ->
            if (isPreferenceTab) current.copy(selectedPrefTableIndex = index)
            else current.copy(selectedLocalTableIndex = index)
        }
    }

    fun filterRows(
        table: DbTable,
        searchQuery: String,
    ): List<Map<String, String?>> {
        val q = searchQuery.trim()
        if (q.isEmpty()) return table.rows
        return table.rows.filter { row ->
            row.any { (k, v) ->
                k.containsIgnoreCase(other = q) || (v?.containsIgnoreCase(other = q) == true)
            }
        }
    }

    fun isTableMasked(table: DbTable, revealedTables: Set<String>): Boolean =
        table.sensitive && table.name !in revealedTables

    fun toggleReveal(tableName: String, onIntent: (intent: InspectorIntent) -> Unit) {
        onIntent(InspectorIntent.ToggleDbReveal(tableName = tableName))
    }

    fun copyTableJson(table: DbTable, onIntent: (intent: InspectorIntent) -> Unit) {
        onIntent(InspectorIntent.CopyText(label = table.name, text = table.toPrettyJson()))
    }

    fun clearTable(tableName: String, onIntent: (intent: InspectorIntent) -> Unit) {
        onIntent(InspectorIntent.ClearDbTable(name = tableName))
    }

    companion object {
        val PREFERENCE_STORE_TYPES: Set<DbStoreType> = setOf(
            DbStoreType.SHARED_PREFS,
            DbStoreType.DATA_STORE,
            DbStoreType.SECURE_STORAGE,
            DbStoreType.USER_DEFAULTS,
            DbStoreType.KEYCHAIN,
            DbStoreType.LOCAL_STORAGE,
            DbStoreType.SESSION_STORAGE,
            DbStoreType.COOKIES,
            DbStoreType.CACHE_STORAGE,
        )
    }
}
