package com.apptrace.feature.mock

import com.apptrace.domain.model.MockRule
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.mock.contract.MocksEvent
import com.apptrace.feature.mock.ui.MocksViewModel
import org.junit.Assert.assertEquals
import org.junit.Test

class MocksViewModelTest {

    private val r1 = MockRule(id = "1", method = "GET", pathPattern = "/v1/Users", statusCode = 200, enabled = true)
    private val r2 = MockRule(id = "2", method = "POST", pathPattern = "/v1/users", statusCode = 201, enabled = false)
    private val r3 = MockRule(id = "3", method = "GET", pathPattern = "/v1/orders", statusCode = 200, enabled = true)

    @Test
    fun groupRulesByEndpointNormalizesKeysAndCountsActive() {
        val vm = MocksViewModel()
        val groups = vm.groupRulesByEndpoint(listOf(r1, r2, r3))

        assertEquals(2, groups.size)
        assertEquals(2, groups.first().size)
        assertEquals(1, groups.last().size)
        assertEquals(2, vm.activeCount(listOf(r1, r2, r3)))
    }

    @Test
    fun onEventDispatchesToggleAndDeleteIntents() {
        val vm = MocksViewModel()
        val intents = mutableListOf<InspectorIntent>()

        vm.onEvent(MocksEvent.ToggleRule(id = "1", onIntent = { intents.add(it) }))
        vm.onEvent(MocksEvent.DeleteRule(id = "2", onIntent = { intents.add(it) }))

        assertEquals(
            listOf(
                InspectorIntent.ToggleMockRule(id = "1"),
                InspectorIntent.RemoveMockRule(id = "2"),
            ),
            intents,
        )
    }
}
