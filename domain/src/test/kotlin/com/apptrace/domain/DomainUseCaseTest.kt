package com.apptrace.domain

import com.apptrace.domain.model.AppTraceSettings
import com.apptrace.domain.model.DbStoreType
import com.apptrace.domain.model.DbTable
import com.apptrace.domain.model.FloatingMode
import com.apptrace.domain.model.MockRule
import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.model.TraceEvent
import com.apptrace.domain.model.TraceEventType
import com.apptrace.domain.repository.LocalDbRepository
import com.apptrace.domain.repository.MockRuleRepository
import com.apptrace.domain.repository.NetworkLogRepository
import com.apptrace.domain.repository.SettingsRepository
import com.apptrace.domain.repository.TraceEventRepository
import com.apptrace.domain.usecase.ClearDbTableUseCaseImpl
import com.apptrace.domain.usecase.ClearFeedUseCaseImpl
import com.apptrace.domain.usecase.ExportHarUseCaseImpl
import com.apptrace.domain.usecase.ExportQaSummaryUseCaseImpl
import com.apptrace.domain.usecase.ObserveInspectorSnapshotUseCaseImpl
import com.apptrace.domain.usecase.RemoveMockRuleUseCaseImpl
import com.apptrace.domain.usecase.SaveMockRuleUseCaseImpl
import com.apptrace.domain.usecase.ToggleMockRuleUseCaseImpl
import com.apptrace.domain.usecase.UpdateSettingsUseCaseImpl
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainUseCaseTest {
    private class Fakes {
        val logsFlow = MutableStateFlow<List<NetworkLog>>(emptyList())
        val eventsFlow = MutableStateFlow<List<TraceEvent>>(emptyList())
        val rulesFlow = MutableStateFlow<List<MockRule>>(emptyList())
        val tablesFlow = MutableStateFlow<List<DbTable>>(emptyList())
        val settingsFlow = MutableStateFlow(AppTraceSettings())

        val logs = object : NetworkLogRepository {
            override val logs: StateFlow<List<NetworkLog>> = logsFlow
            override var maxLogs: Int = 500
            override fun add(log: NetworkLog) { logsFlow.value = listOf(log) + logsFlow.value }
            override fun clear() { logsFlow.value = emptyList() }
        }
        val events = object : TraceEventRepository {
            override val events: StateFlow<List<TraceEvent>> = eventsFlow
            override var maxEvents: Int = 500
            override fun add(event: TraceEvent) { eventsFlow.value = listOf(event) + eventsFlow.value }
            override fun clear() { eventsFlow.value = emptyList() }
        }
        val rules = object : MockRuleRepository {
            override val rules: StateFlow<List<MockRule>> = rulesFlow
            override fun add(rule: MockRule) {
                rulesFlow.value = listOf(rule) + rulesFlow.value.filterNot { it.id == rule.id }
            }
            override fun toggle(id: String) {
                rulesFlow.value = rulesFlow.value.map { if (it.id == id) it.copy(enabled = !it.enabled) else it }
            }
            override fun remove(id: String) { rulesFlow.value = rulesFlow.value.filterNot { it.id == id } }
            override fun findMatch(method: String, url: String): MockRule? =
                rulesFlow.value.firstOrNull { it.matches(method, url) }
            override fun clear() { rulesFlow.value = emptyList() }
        }
        val tables = object : LocalDbRepository {
            override val tables: StateFlow<List<DbTable>> = tablesFlow
            override fun upsertTable(table: DbTable) { tablesFlow.value = tablesFlow.value + table }
            override fun removeTable(name: String) { tablesFlow.value = tablesFlow.value.filterNot { it.name == name } }
            override fun clearTableRows(name: String) {
                tablesFlow.value = tablesFlow.value.map { if (it.name == name) it.copy(rows = emptyList()) else it }
            }
            override fun clearAll() { tablesFlow.value = emptyList() }
        }
        val settings = object : SettingsRepository {
            override val settings: StateFlow<AppTraceSettings> = settingsFlow
            override fun update(transform: (AppTraceSettings) -> AppTraceSettings) {
                settingsFlow.value = transform(settingsFlow.value)
            }
        }
    }

    @Test
    fun allUseCasesDelegateAndEmitSnapshotsCorrectly() = runTest {
        val f = Fakes()
        val log = NetworkLog(
            id = "l1",
            method = "GET",
            url = "https://api.example.com/v1/orders?status=open",
            requestTimeMillis = 1_000L,
            durationMs = 120L,
            statusCode = 200,
            requestSizeBytes = 100L,
            responseSizeBytes = 400L,
            protocol = "h2",
        )
        val event = TraceEvent(
            id = "e1",
            type = TraceEventType.ANR,
            title = "Main thread blocked",
            timestampMillis = 2_000L,
            blockedMs = 5_200L,
        )
        f.logs.add(log)
        f.events.add(event)
        f.tables.upsertTable(
            DbTable(
                name = "orders",
                type = DbStoreType.ROOM,
                rows = listOf(mapOf("id" to "1", "total" to "50")),
                updatedAtMillis = 1_000L,
            ),
        )

        val saveRule = SaveMockRuleUseCaseImpl(f.rules)
        val toggleRule = ToggleMockRuleUseCaseImpl(f.rules)
        val removeRule = RemoveMockRuleUseCaseImpl(f.rules)
        val clearTable = ClearDbTableUseCaseImpl(f.tables)
        val updateSettings = UpdateSettingsUseCaseImpl(f.settings)
        val observe = ObserveInspectorSnapshotUseCaseImpl(f.logs, f.events, f.rules, f.tables, f.settings)
        val clearFeed = ClearFeedUseCaseImpl(f.logs, f.events)
        val exportHar = ExportHarUseCaseImpl()
        val exportQa = ExportQaSummaryUseCaseImpl()

        val rule = MockRule(id = "r1", method = "ANY", pathPattern = "/orders", statusCode = 201)
        saveRule(rule)
        assertTrue(f.rules.findMatch("POST", "https://api.example.com/v1/orders") != null)
        toggleRule("r1")
        assertFalse(f.rules.rules.value.first().enabled)
        removeRule("r1")
        assertTrue(f.rules.rules.value.isEmpty())

        updateSettings { it.copy(floatingMode = FloatingMode.SYSTEM_BUBBLE, confirmBeforeClear = false) }
        val snap = observe().first()
        assertEquals(FloatingMode.SYSTEM_BUBBLE, snap.settings.floatingMode)
        assertFalse(snap.settings.confirmBeforeClear)
        assertEquals(1, snap.logs.size)
        assertEquals(1, snap.events.size)

        assertTrue(exportHar(listOf(log)).contains("HTTP/2.0"))
        assertTrue(exportQa(listOf(log), listOf(event)).contains("ANRs: 1"))

        clearTable("orders")
        assertEquals(0, f.tables.tables.value.first().rowCount)

        clearFeed()
        assertTrue(f.logs.logs.value.isEmpty())
        assertTrue(f.events.events.value.isEmpty())
    }

    @Test
    fun domainModelHelpersWorkProperly() {
        val log = NetworkLog(
            id = "1",
            method = "POST",
            url = "https://shop.example.com/cart?item=2",
            requestTimeMillis = 1_000L,
            statusCode = 404,
            requestSizeBytes = 50L,
            responseSizeBytes = 150L,
        )
        assertEquals("shop.example.com", log.host)
        assertEquals("/cart?item=2", log.path)
        assertTrue(log.isHttps)
        assertEquals(200L, log.totalSizeBytes)
        assertTrue(log.isClientError)
        assertFalse(log.isSuccess)
        assertTrue(log.toCurl().contains("curl -X POST"))
        assertTrue(log.toShareText().contains("404"))

        val anr = TraceEvent(id = "a1", type = TraceEventType.ANR, title = "Freeze", timestampMillis = 1L, blockedMs = 4_500L)
        assertEquals("4.5s", anr.secondaryLabel)
        assertTrue(anr.toShareText().contains("Blocked: 4500 ms"))
    }
}
