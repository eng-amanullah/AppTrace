package com.apptrace.feature.db.contract

import com.apptrace.domain.model.DbTable
import com.apptrace.feature.inspector.mvi.InspectorIntent

/**
 * UI state for [com.apptrace.feature.db.ui.DatabaseTab].
 */
data class DatabaseState(
    val selectedLocalTableIndex: Int = 0,
    val selectedPrefTableIndex: Int = 0,
)

/**
 * User events for [com.apptrace.feature.db.ui.DatabaseTab].
 */
sealed interface DatabaseEvent {
    data class SelectTable(val isPreferenceTab: Boolean, val index: Int) : DatabaseEvent
    data class ToggleReveal(val tableName: String, val onIntent: (intent: InspectorIntent) -> Unit) : DatabaseEvent
    data class CopyTableJson(val table: DbTable, val onIntent: (intent: InspectorIntent) -> Unit) : DatabaseEvent
    data class ClearTable(val tableName: String, val onIntent: (intent: InspectorIntent) -> Unit) : DatabaseEvent
}
