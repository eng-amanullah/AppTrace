package com.apptrace.feature.feed

import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.model.TraceEvent
import com.apptrace.domain.model.TraceEventType
import com.apptrace.feature.feed.contract.FeedEvent
import com.apptrace.feature.feed.ui.FeedViewModel
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.mvi.InspectorState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedViewModelTest {

    private val getLog = NetworkLog(
        id = "1",
        method = "GET",
        url = "https://api.example.com/a",
        requestTimeMillis = 1L,
    )
    private val postLog = NetworkLog(
        id = "2",
        method = "post",
        url = "https://api.example.com/b",
        requestTimeMillis = 2L,
    )
    private val event = TraceEvent(
        id = "e1",
        type = TraceEventType.EVENT,
        title = "Screen opened",
        timestampMillis = 3L,
    )

    @Test
    fun methodCountIsCaseInsensitiveAndSupportsAll() {
        val vm = FeedViewModel(pageSize = 2)
        val state = InspectorState(logs = listOf(getLog, postLog))

        assertEquals(2, vm.methodCount(state, "ALL"))
        assertEquals(1, vm.methodCount(state, "GET"))
        assertEquals(1, vm.methodCount(state, "POST"))
        assertEquals(0, vm.methodCount(state, "DELETE"))
    }

    @Test
    fun loadMoreClampsToTotalCountAndResetRestoresPageSize() {
        val vm = FeedViewModel(pageSize = 10)

        vm.loadMore(pageIndex = 0, totalCount = 15)
        assertEquals(15, vm.state.value.pageVisibleCounts[0])

        vm.loadMore(pageIndex = 0, totalCount = 15)
        assertEquals(15, vm.state.value.pageVisibleCounts[0])

        vm.resetPagination(pageIndex = 0)
        assertEquals(10, vm.state.value.pageVisibleCounts[0])
    }

    @Test
    fun onEventDispatchesNavigationAndPaginationIntents() {
        val vm = FeedViewModel(pageSize = 5)
        val intents = mutableListOf<InspectorIntent>()

        vm.onEvent(FeedEvent.LoadMore(pageIndex = 1, totalCount = 20))
        assertEquals(10, vm.state.value.pageVisibleCounts[1])

        vm.onEvent(FeedEvent.ResetPagination(pageIndex = 1))
        assertEquals(5, vm.state.value.pageVisibleCounts[1])

        vm.onEvent(FeedEvent.OpenNetwork(log = getLog, onIntent = { intents.add(it) }))
        vm.onEvent(FeedEvent.OpenEvent(event = event, onIntent = { intents.add(it) }))

        assertEquals(2, intents.size)
        assertTrue(intents[0] is InspectorIntent.OpenNetworkDetail)
        assertTrue(intents[1] is InspectorIntent.OpenEventDetail)
    }
}
