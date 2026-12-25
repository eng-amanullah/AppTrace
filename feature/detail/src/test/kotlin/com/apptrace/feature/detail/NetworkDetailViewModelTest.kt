package com.apptrace.feature.detail

import com.apptrace.domain.model.MockRule
import com.apptrace.domain.model.NetworkLog
import com.apptrace.feature.detail.network.contract.NetworkDetailEvent
import com.apptrace.feature.detail.network.ui.NetworkDetailViewModel
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.navigation.MockEditorRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkDetailViewModelTest {

    private val sampleLog = NetworkLog(
        id = "n1",
        method = "GET",
        url = "https://api.example.com/v1/products?limit=20",
        requestTimeMillis = 1_000L,
        statusCode = 200,
        responseHeaders = mapOf("Content-Type" to "application/json"),
        responseBody = """{"items":[]}""",
        contentType = "application/json",
    )

    @Test
    fun searchToggleClearsQueryWhenHidden() {
        val vm = NetworkDetailViewModel()

        vm.toggleSearch()
        assertTrue(vm.state.value.showSearch)

        vm.updateSearchQuery("token")
        assertEquals("token", vm.state.value.searchQuery)

        vm.toggleSearch()
        assertFalse(vm.state.value.showSearch)
        assertEquals("", vm.state.value.searchQuery)
    }

    @Test
    fun shareSheetOpenAndDismissWork() {
        val vm = NetworkDetailViewModel()
        vm.onEvent(NetworkDetailEvent.OpenShareSheet)
        assertTrue(vm.state.value.showShareSheet)
        vm.onEvent(NetworkDetailEvent.DismissShareSheet)
        assertFalse(vm.state.value.showShareSheet)
    }

    @Test
    fun mocksForEndpointMatchesPathAndGroupsCorrectly() {
        val vm = NetworkDetailViewModel()
        val match = MockRule(id = "m1", method = "GET", pathPattern = "/v1/products", statusCode = 200, enabled = true)
        val other = MockRule(id = "m2", method = "GET", pathPattern = "/v1/users", statusCode = 200, enabled = false)

        val matched = vm.mocksForEndpoint(sampleLog, listOf(match, other))
        assertEquals(listOf(match), matched)
        assertEquals("/v1/products", vm.endpointPathFor(sampleLog))
        assertEquals(1, vm.activeMockCount(listOf(match, other)))
    }

    @Test
    fun createMockFromResponseBuildsNormalizedDraftRoute() {
        val vm = NetworkDetailViewModel()
        val intents = mutableListOf<InspectorIntent>()

        vm.onEvent(NetworkDetailEvent.CreateMockFromResponse(sampleLog) { intents.add(it) })
        val push = intents.single() as InspectorIntent.PushRoute
        val route = push.route as MockEditorRoute
        val draft = route.draft!!

        assertEquals("GET", draft.method)
        assertEquals("/v1/products", draft.pathPattern)
        assertEquals(200, draft.statusCode)
        assertEquals("""{"items":[]}""", draft.responseBody)
        assertEquals("application/json", draft.responseHeaders["content-type"])
    }
}
