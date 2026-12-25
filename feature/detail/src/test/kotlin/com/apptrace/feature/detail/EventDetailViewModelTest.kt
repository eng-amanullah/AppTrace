package com.apptrace.feature.detail

import com.apptrace.domain.model.TraceEvent
import com.apptrace.domain.model.TraceEventType
import com.apptrace.feature.detail.event.contract.EventDetailEvent
import com.apptrace.feature.detail.event.ui.EventDetailViewModel
import com.apptrace.feature.inspector.mvi.InspectorIntent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EventDetailViewModelTest {

    private val event = TraceEvent(
        id = "ev1",
        type = TraceEventType.CRASH,
        title = "NullPointerException",
        subtitle = "MainActivity",
        details = "at MainActivity.kt:42",
        timestampMillis = 1_000L,
    )

    @Test
    fun loadEventPopulatesShareStateAndActionsDispatchExpectedIntents() {
        val vm = EventDetailViewModel()
        val intents = mutableListOf<InspectorIntent>()

        vm.onEvent(EventDetailEvent.LoadEvent(event))
        assertTrue(vm.state.value.canShare)
        assertTrue(vm.state.value.shareText.contains("NullPointerException"))

        vm.onEvent(EventDetailEvent.Share(event) { intents.add(it) })
        vm.onEvent(EventDetailEvent.CopyStackTrace("trace-text") { intents.add(it) })
        vm.onEvent(EventDetailEvent.Close { intents.add(it) })

        assertTrue(intents[0] is InspectorIntent.ShareText)
        assertEquals(
            InspectorIntent.CopyText(label = "Stack Trace", text = "trace-text"),
            intents[1],
        )
        assertEquals(InspectorIntent.PopRoute, intents[2])
    }
}
