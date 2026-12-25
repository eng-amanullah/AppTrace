package com.apptrace.feature.inspector

import com.apptrace.core.language.AppTraceLanguage
import com.apptrace.domain.model.AppTraceSettings
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.DbStoreType
import com.apptrace.domain.model.DbTable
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
import com.apptrace.domain.usecase.ObserveInspectorSnapshotUseCaseImpl
import com.apptrace.domain.usecase.RemoveMockRuleUseCaseImpl
import com.apptrace.domain.usecase.SaveMockRuleUseCaseImpl
import com.apptrace.domain.usecase.ToggleMockRuleUseCaseImpl
import com.apptrace.domain.usecase.UpdateSettingsUseCaseImpl
import com.apptrace.feature.inspector.mvi.FeedFilter
import com.apptrace.feature.inspector.mvi.InspectorEffect
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.mvi.InspectorState
import com.apptrace.feature.inspector.mvi.InspectorStore
import com.apptrace.feature.inspector.mvi.InspectorUserMessage
import com.apptrace.feature.inspector.navigation.EventDetailRoute
import com.apptrace.feature.inspector.navigation.NetworkDetailRoute
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class InspectorStoreTest {

    private class FakeHarness(scope: CoroutineScope) {
        val logsFlow = MutableStateFlow<List<NetworkLog>>(emptyList())
        val eventsFlow = MutableStateFlow<List<TraceEvent>>(emptyList())
        val rulesFlow = MutableStateFlow<List<MockRule>>(emptyList())
        val tablesFlow = MutableStateFlow<List<DbTable>>(emptyList())
        val settingsFlow = MutableStateFlow(AppTraceSettings())
        var pausedCallbackValue: Boolean? = null
        val seenCallbacks = mutableListOf<Set<String>>()

        private val logRepo = object : NetworkLogRepository {
            override val logs: StateFlow<List<NetworkLog>> = logsFlow
            override var maxLogs: Int = 500
            override fun add(log: NetworkLog) { logsFlow.value = listOf(log) + logsFlow.value }
            override fun clear() { logsFlow.value = emptyList() }
        }
        private val eventRepo = object : TraceEventRepository {
            override val events: StateFlow<List<TraceEvent>> = eventsFlow
            override var maxEvents: Int = 500
            override fun add(event: TraceEvent) { eventsFlow.value = listOf(event) + eventsFlow.value }
            override fun clear() { eventsFlow.value = emptyList() }
        }
        private val mockRepo = object : MockRuleRepository {
            override val rules: StateFlow<List<MockRule>> = rulesFlow
            override fun add(rule: MockRule) {
                rulesFlow.value = listOf(rule) + rulesFlow.value.filterNot { it.id == rule.id }
            }
            override fun toggle(id: String) {
                rulesFlow.value = rulesFlow.value.map { if (it.id == id) it.copy(enabled = !it.enabled) else it }
            }
            override fun remove(id: String) {
                rulesFlow.value = rulesFlow.value.filterNot { it.id == id }
            }
            override fun findMatch(method: String, url: String): MockRule? =
                rulesFlow.value.firstOrNull { it.matches(method, url) }
            override fun clear() { rulesFlow.value = emptyList() }
        }
        private val dbRepo = object : LocalDbRepository {
            override val tables: StateFlow<List<DbTable>> = tablesFlow
            override fun upsertTable(table: DbTable) { tablesFlow.value = tablesFlow.value + table }
            override fun removeTable(name: String) { tablesFlow.value = tablesFlow.value.filterNot { it.name == name } }
            override fun clearTableRows(name: String) {
                tablesFlow.value = tablesFlow.value.map { if (it.name == name) it.copy(rows = emptyList()) else it }
            }
            override fun clearAll() { tablesFlow.value = emptyList() }
        }
        private val settingsRepo = object : SettingsRepository {
            override val settings: StateFlow<AppTraceSettings> = settingsFlow
            override fun update(transform: (AppTraceSettings) -> AppTraceSettings) {
                settingsFlow.value = transform(settingsFlow.value)
            }
        }

        val store = InspectorStore(
            observeSnapshot = ObserveInspectorSnapshotUseCaseImpl(logRepo, eventRepo, mockRepo, dbRepo, settingsRepo),
            clearFeedUseCase = ClearFeedUseCaseImpl(logRepo, eventRepo),
            saveMockRuleUseCase = SaveMockRuleUseCaseImpl(mockRepo),
            toggleMockRuleUseCase = ToggleMockRuleUseCaseImpl(mockRepo),
            removeMockRuleUseCase = RemoveMockRuleUseCaseImpl(mockRepo),
            clearDbTableUseCase = ClearDbTableUseCaseImpl(dbRepo),
            updateSettingsUseCase = UpdateSettingsUseCaseImpl(settingsRepo),
            onPauseChanged = { pausedCallbackValue = it },
            onSeenItemIdsChanged = { seenCallbacks.add(it) },
            scope = scope,
        )
    }

    private val sampleLog = NetworkLog(
        id = "l1",
        method = "POST",
        url = "https://api.example.com/v1/checkout?dryRun=true",
        requestTimeMillis = 1_000L,
        responseTimeMillis = 1_250L,
        durationMs = 250L,
        statusCode = 406,
        statusMessage = "Not Acceptable",
        requestHeaders = mapOf("X-Transaction-ID" to "TXN-9988"),
        responseHeaders = mapOf("Content-Type" to "application/json"),
        requestBody = """{"cartId":"CART-42"}""",
        responseBody = """{"error":"Invalid coupon"}""",
        protocol = "h2",
    )

    private val sampleCrash = TraceEvent(
        id = "e1",
        type = TraceEventType.CRASH,
        title = "IllegalStateException",
        subtitle = "CheckoutScreen",
        timestampMillis = 2_000L,
    )

    @Test
    fun tabAndFeedPageSelectionClampBounds() = runTest(UnconfinedTestDispatcher()) {
        val h = FakeHarness(backgroundScope)

        h.store.dispatch(InspectorIntent.SelectHubTab(2))
        assertEquals(2, h.store.state.value.activeHubTab)

        h.store.dispatch(InspectorIntent.SelectFeedPage(3))
        assertEquals(3, h.store.state.value.activeFeedPageIndex)

        h.store.dispatch(InspectorIntent.SelectFeedPage(999))
        assertEquals(InspectorState.FEED_PAGES.lastIndex, h.store.state.value.activeFeedPageIndex)

        h.store.dispatch(InspectorIntent.SelectFeedPage(-5))
        assertEquals(0, h.store.state.value.activeFeedPageIndex)
    }

    @Test
    fun feedSearchMatchesBodyHeadersStatusAndEvents() = runTest(UnconfinedTestDispatcher()) {
        val h = FakeHarness(backgroundScope)
        h.logsFlow.value = listOf(sampleLog)
        h.eventsFlow.value = listOf(sampleCrash)

        // Match request header value
        h.store.dispatch(InspectorIntent.UpdateFeedSearch("TXN-9988"))
        assertEquals(1, h.store.state.value.filteredItemsFor(InspectorState.FEED_PAGES.first()).size)

        // Match request body
        h.store.dispatch(InspectorIntent.UpdateFeedSearch("CART-42"))
        assertEquals(1, h.store.state.value.filteredItemsFor(InspectorState.FEED_PAGES.first()).size)

        // Match response body
        h.store.dispatch(InspectorIntent.UpdateFeedSearch("Invalid coupon"))
        assertEquals(1, h.store.state.value.filteredItemsFor(InspectorState.FEED_PAGES.first()).size)

        // Match status message
        h.store.dispatch(InspectorIntent.UpdateFeedSearch("Not Acceptable"))
        assertEquals(1, h.store.state.value.filteredItemsFor(InspectorState.FEED_PAGES.first()).size)

        // Match event subtitle
        h.store.dispatch(InspectorIntent.UpdateFeedSearch("CheckoutScreen"))
        val matched = h.store.state.value.filteredItemsFor(InspectorState.FEED_PAGES.first())
        assertEquals(1, matched.size)
        assertEquals("ev_e1", matched.first().id)

        // Filter HTTP POST specifically
        h.store.dispatch(InspectorIntent.UpdateFeedSearch(""))
        val postIdx = InspectorState.pageIndexFor(FeedFilter.HTTP)
        assertEquals(1, h.store.state.value.filteredItemsFor(InspectorState.FEED_PAGES[postIdx]).size)
    }

    @Test
    fun togglePauseAndClearFeedWork() = runTest(UnconfinedTestDispatcher()) {
        val h = FakeHarness(backgroundScope)
        h.logsFlow.value = listOf(sampleLog)
        h.eventsFlow.value = listOf(sampleCrash)

        h.store.dispatch(InspectorIntent.TogglePause(true))
        assertTrue(h.store.state.value.isPaused)
        assertEquals(true, h.pausedCallbackValue)

        val effects = mutableListOf<InspectorEffect>()
        val job = launch(UnconfinedTestDispatcher()) { h.store.effects.collect { effects.add(it) } }

        h.store.dispatch(InspectorIntent.ClearFeed)
        assertTrue(h.store.state.value.logs.isEmpty())
        assertTrue(h.store.state.value.events.isEmpty())
        assertTrue(
            effects.any {
                it is InspectorEffect.ShowMessage && it.message == InspectorUserMessage.FeedCleared
            },
        )
        job.cancel()
    }

    @Test
    fun mockRuleAddEditToggleAndRemoveActionsWork() = runTest(UnconfinedTestDispatcher()) {
        val h = FakeHarness(backgroundScope)
        val rule = MockRule(id = "r1", method = "GET", pathPattern = "/users", statusCode = 200, responseBody = "{}")

        h.store.dispatch(InspectorIntent.AddMockRule(rule))
        assertEquals(1, h.store.state.value.mockRules.size)
        assertEquals(200, h.store.state.value.mockRules.first().statusCode)

        // Edit existing rule by same id
        h.store.dispatch(InspectorIntent.AddMockRule(rule.copy(statusCode = 500, delayMs = 250L)))
        assertEquals(1, h.store.state.value.mockRules.size)
        assertEquals(500, h.store.state.value.mockRules.first().statusCode)
        assertEquals(250L, h.store.state.value.mockRules.first().delayMs)

        // Toggle off
        h.store.dispatch(InspectorIntent.ToggleMockRule("r1"))
        assertFalse(h.store.state.value.mockRules.first().enabled)

        // Remove
        h.store.dispatch(InspectorIntent.RemoveMockRule("r1"))
        assertTrue(h.store.state.value.mockRules.isEmpty())
    }

    @Test
    fun dbSearchRevealAndClearActionsWork() = runTest(UnconfinedTestDispatcher()) {
        val h = FakeHarness(backgroundScope)
        h.tablesFlow.value = listOf(
            DbTable(
                name = "auth_tokens",
                type = DbStoreType.SECURE_STORAGE,
                columns = listOf("key", "value"),
                rows = listOf(mapOf("key" to "token", "value" to "secret")),
                updatedAtMillis = 1_000L,
                sensitive = true,
            ),
        )

        h.store.dispatch(InspectorIntent.UpdateDbSearch("token"))
        assertEquals("token", h.store.state.value.dbSearch)

        h.store.dispatch(InspectorIntent.ToggleDbReveal("auth_tokens"))
        assertTrue("auth_tokens" in h.store.state.value.revealedTables)

        h.store.dispatch(InspectorIntent.ToggleDbReveal("auth_tokens"))
        assertFalse("auth_tokens" in h.store.state.value.revealedTables)

        h.store.dispatch(InspectorIntent.ClearDbTable("auth_tokens"))
        assertEquals(0, h.store.state.value.dbTables.first().rowCount)
    }

    @Test
    fun updateSettingsPersistsAllFlags() = runTest(UnconfinedTestDispatcher()) {
        val h = FakeHarness(backgroundScope)

        h.store.dispatch(
            InspectorIntent.UpdateSettings {
                it.copy(
                    language = AppTraceLanguage.BANGLA,
                    themeMode = AppTraceThemeMode.DARK,
                    floatingBubbleEnabled = false,
                    persistentNotificationEnabled = false,
                    vibrateOnAlert = false,
                    confirmBeforeClear = false,
                )
            },
        )

        val s = h.store.state.value.settings
        assertEquals(AppTraceLanguage.BANGLA, s.language)
        assertEquals(AppTraceThemeMode.DARK, s.themeMode)
        assertFalse(s.floatingBubbleEnabled)
        assertFalse(s.persistentNotificationEnabled)
        assertFalse(s.vibrateOnAlert)
        assertFalse(s.confirmBeforeClear)
    }

    @Test
    fun routeStackPushAndPopWorks() = runTest(UnconfinedTestDispatcher()) {
        val h = FakeHarness(backgroundScope)

        h.store.dispatch(InspectorIntent.OpenNetworkDetail(sampleLog))
        assertEquals(NetworkDetailRoute(sampleLog), h.store.state.value.currentRoute)

        h.store.dispatch(InspectorIntent.OpenEventDetail(sampleCrash))
        assertEquals(EventDetailRoute(sampleCrash), h.store.state.value.currentRoute)
        assertEquals(2, h.store.state.value.routeStack.size)

        h.store.dispatch(InspectorIntent.PopRoute)
        assertEquals(NetworkDetailRoute(sampleLog), h.store.state.value.currentRoute)

        h.store.dispatch(InspectorIntent.PopRoute)
        assertNull(h.store.state.value.currentRoute)
    }

    @Test
    fun copyShareTextAndShareFileEmitExpectedEffects() = runTest(UnconfinedTestDispatcher()) {
        val h = FakeHarness(backgroundScope)
        val effects = mutableListOf<InspectorEffect>()
        val job = launch(UnconfinedTestDispatcher()) { h.store.effects.collect { effects.add(it) } }

        h.store.dispatch(InspectorIntent.CopyText("cURL", "curl https://api.example.com"))
        assertTrue(effects.any { it is InspectorEffect.CopyToClipboard && it.label == "cURL" })
        assertFalse(
            effects.any {
                it is InspectorEffect.ShowMessage &&
                    it.message == InspectorUserMessage.Copied(label = "cURL")
            },
        )

        h.store.dispatch(InspectorIntent.ShareText("Report", "body"))
        assertTrue(effects.any { it is InspectorEffect.SharePlainText && it.subject == "Report" && it.text == "body" })

        h.store.dispatch(InspectorIntent.ShareFile("HAR", "session.har", "application/json", "{}"))
        assertTrue(
            effects.any {
                it is InspectorEffect.ShareFileContent &&
                    it.fileName == "session.har" &&
                    it.mimeType == "application/json" &&
                    it.content == "{}"
            },
        )
        job.cancel()
    }

    @Test
    fun markItemSeenIsIdempotentAndInvokesCallbackOnce() = runTest(UnconfinedTestDispatcher()) {
        val h = FakeHarness(backgroundScope)

        h.store.dispatch(InspectorIntent.MarkItemSeen("log_l1"))
        assertEquals(setOf("log_l1"), h.store.state.value.seenItemIds)
        assertEquals(1, h.seenCallbacks.size)
        assertEquals(setOf("log_l1"), h.seenCallbacks.first())

        // Duplicate mark is a no-op and must not re-invoke callback.
        h.store.dispatch(InspectorIntent.MarkItemSeen("log_l1"))
        assertEquals(setOf("log_l1"), h.store.state.value.seenItemIds)
        assertEquals(1, h.seenCallbacks.size)

        h.store.dispatch(InspectorIntent.MarkItemSeen("ev_e1"))
        assertEquals(setOf("log_l1", "ev_e1"), h.store.state.value.seenItemIds)
        assertEquals(2, h.seenCallbacks.size)
    }

    @Test
    fun openDetailMarksItemsSeenAndPopClearsDetailTabs() = runTest(UnconfinedTestDispatcher()) {
        val h = FakeHarness(backgroundScope)

        h.store.dispatch(InspectorIntent.OpenNetworkDetail(sampleLog))
        assertTrue("log_${sampleLog.id}" in h.store.state.value.seenItemIds)
        assertEquals(setOf("log_${sampleLog.id}"), h.seenCallbacks.last())

        h.store.dispatch(InspectorIntent.SelectNetworkDetailTab(sampleLog.id, 2))
        assertEquals(2, h.store.state.value.networkDetailTabs[sampleLog.id])

        h.store.dispatch(InspectorIntent.OpenEventDetail(sampleCrash))
        assertTrue("ev_${sampleCrash.id}" in h.store.state.value.seenItemIds)
        h.store.dispatch(InspectorIntent.SelectEventDetailTab(sampleCrash.id, 1))
        assertEquals(1, h.store.state.value.eventDetailTabs[sampleCrash.id])

        // Pop event detail clears eventDetailTabs for that event.
        h.store.dispatch(InspectorIntent.PopRoute)
        assertNull(h.store.state.value.eventDetailTabs[sampleCrash.id])
        assertEquals(2, h.store.state.value.networkDetailTabs[sampleLog.id])

        // Pop network detail clears networkDetailTabs for that log.
        h.store.dispatch(InspectorIntent.PopRoute)
        assertNull(h.store.state.value.networkDetailTabs[sampleLog.id])
    }

    @Test
    fun clearAndDeleteFeedItemsUpdateSeenItemIds() = runTest(UnconfinedTestDispatcher()) {
        val h = FakeHarness(backgroundScope)
        h.logsFlow.value = listOf(sampleLog)
        h.eventsFlow.value = listOf(sampleCrash)

        h.store.dispatch(InspectorIntent.MarkItemSeen("log_${sampleLog.id}"))
        h.store.dispatch(InspectorIntent.MarkItemSeen("ev_${sampleCrash.id}"))

        h.store.dispatch(InspectorIntent.DeleteFeedItems(logIds = setOf(sampleLog.id), eventIds = emptySet()))
        assertEquals(setOf("ev_${sampleCrash.id}"), h.store.state.value.seenItemIds)
        assertEquals(setOf("ev_${sampleCrash.id}"), h.seenCallbacks.last())

        h.store.dispatch(InspectorIntent.ClearFeed)
        assertTrue(h.store.state.value.seenItemIds.isEmpty())
        assertTrue(h.seenCallbacks.last().isEmpty())
    }
}
