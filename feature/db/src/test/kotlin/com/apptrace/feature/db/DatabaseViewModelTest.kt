package com.apptrace.feature.db

import com.apptrace.domain.model.DbStoreType
import com.apptrace.domain.model.DbTable
import com.apptrace.feature.db.contract.DatabaseEvent
import com.apptrace.feature.db.ui.DatabaseViewModel
import com.apptrace.feature.inspector.mvi.InspectorIntent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DatabaseViewModelTest {

    private val roomTable = DbTable(
        name = "users",
        type = DbStoreType.ROOM,
        columns = listOf("id", "name"),
        rows = listOf(
            mapOf("id" to "1", "name" to "Amina"),
            mapOf("id" to "2", "name" to "Rahim"),
        ),
        updatedAtMillis = 1L,
        sensitive = false,
    )

    private val securePrefs = DbTable(
        name = "auth_prefs",
        type = DbStoreType.SECURE_STORAGE,
        columns = listOf("key", "value"),
        rows = listOf(mapOf("key" to "token", "value" to "secret-value")),
        updatedAtMillis = 2L,
        sensitive = true,
    )

    @Test
    fun splitsLocalDbAndPreferenceTables() {
        val vm = DatabaseViewModel()
        val all = listOf(roomTable, securePrefs)

        assertEquals(listOf(roomTable), vm.localDbTables(all))
        assertEquals(listOf(securePrefs), vm.preferenceTables(all))
    }

    @Test
    fun tableSelectionAndClampingWork() {
        val vm = DatabaseViewModel()
        vm.selectTable(isPreferenceTab = false, index = 5)
        assertEquals(1, vm.selectedTableIndex(isPreferenceTab = false, tableCount = 2))
        assertEquals(0, vm.selectedTableIndex(isPreferenceTab = false, tableCount = 0))

        vm.onEvent(DatabaseEvent.SelectTable(isPreferenceTab = true, index = 1))
        assertEquals(1, vm.selectedTableIndex(isPreferenceTab = true, tableCount = 3))
    }

    @Test
    fun filterRowsMatchesKeysAndValuesCaseInsensitively() {
        val vm = DatabaseViewModel()

        assertEquals(2, vm.filterRows(roomTable, "").size)
        assertEquals(1, vm.filterRows(roomTable, "amina").size)
        assertEquals(2, vm.filterRows(roomTable, "NAME").size)
        assertTrue(vm.filterRows(roomTable, "missing").isEmpty())
    }

    @Test
    fun maskingAndActionEventsWork() {
        val vm = DatabaseViewModel()
        assertFalse(vm.isTableMasked(roomTable, revealedTables = emptySet()))
        assertTrue(vm.isTableMasked(securePrefs, revealedTables = emptySet()))
        assertFalse(vm.isTableMasked(securePrefs, revealedTables = setOf("auth_prefs")))

        val intents = mutableListOf<InspectorIntent>()
        vm.onEvent(DatabaseEvent.ToggleReveal("auth_prefs") { intents.add(it) })
        vm.onEvent(DatabaseEvent.CopyTableJson(roomTable) { intents.add(it) })
        vm.onEvent(DatabaseEvent.ClearTable("users") { intents.add(it) })

        assertTrue(intents[0] is InspectorIntent.ToggleDbReveal)
        assertTrue(intents[1] is InspectorIntent.CopyText)
        assertTrue(intents[2] is InspectorIntent.ClearDbTable)
    }
}
