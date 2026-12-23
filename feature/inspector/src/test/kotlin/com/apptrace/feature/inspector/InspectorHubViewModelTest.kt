package com.apptrace.feature.inspector

import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.model.TraceEvent
import com.apptrace.domain.model.TraceEventType
import com.apptrace.feature.inspector.contract.InspectorHubEvent
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.ui.InspectorHubViewModel
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InspectorHubViewModelTest {
    @Test
    fun requestClearFeedRespectsConfirmSetting() {
        val viewModel = InspectorHubViewModel()
        val intents = mutableListOf<InspectorIntent>()

        viewModel.onEvent(
            event = InspectorHubEvent.RequestClearFeed(
                confirmBeforeClear = true,
                onIntent = { intents.add(it) },
            ),
        )
        assertTrue(viewModel.state.value.showClearConfirmSheet)
        assertTrue(intents.isEmpty())

        viewModel.onEvent(event = InspectorHubEvent.DismissClearConfirmSheet)
        viewModel.onEvent(
            event = InspectorHubEvent.RequestClearFeed(
                confirmBeforeClear = false,
                onIntent = { intents.add(it) },
            ),
        )
        assertFalse(viewModel.state.value.showClearConfirmSheet)
        assertTrue(intents.contains(InspectorIntent.ClearFeed))
    }

    @Test
    fun confirmClearFeedEmitsExpectedIntents() {
        val viewModel = InspectorHubViewModel()
        val intents = mutableListOf<InspectorIntent>()

        viewModel.onEvent(
            event = InspectorHubEvent.RequestClearFeed(
                confirmBeforeClear = true,
                onIntent = { intents.add(it) },
            ),
        )
        viewModel.onEvent(
            event = InspectorHubEvent.ConfirmClearFeed(
                doNotAskAgain = true,
                onIntent = { intents.add(it) },
            ),
        )

        assertFalse(viewModel.state.value.showClearConfirmSheet)
        assertTrue(intents.any { it is InspectorIntent.UpdateSettings })
        assertTrue(intents.any { it is InspectorIntent.ClearFeed })
    }

    @Test
    fun shareEventsEmitShareIntents() {
        val viewModel = InspectorHubViewModel()
        val intents = mutableListOf<InspectorIntent>()
        val logs = listOf(
            NetworkLog(
                id = "l1",
                method = "GET",
                url = "https://api.example.com/ping",
                requestTimeMillis = 1L,
                statusCode = 200,
            ),
        )
        val events = listOf(
            TraceEvent(
                id = "e1",
                type = TraceEventType.EVENT,
                title = "clicked",
                timestampMillis = 2L,
            ),
        )

        viewModel.onEvent(
            event = InspectorHubEvent.ShareQaSummary(
                logs = logs,
                events = events,
                onIntent = { intents.add(it) },
            ),
        )
        viewModel.onEvent(
            event = InspectorHubEvent.ShareSessionTextFile(
                logs = logs,
                events = events,
                onIntent = { intents.add(it) },
            ),
        )
        viewModel.onEvent(
            event = InspectorHubEvent.ShareHarArchive(
                logs = logs,
                onIntent = { intents.add(it) },
            ),
        )

        assertTrue(
            intents.any {
                it is InspectorIntent.ShareText &&
                    it.subject == "AppTrace QA Summary" &&
                    it.text.contains("API Calls:")
            },
        )
        assertTrue(
            intents.any {
                it is InspectorIntent.ShareFile &&
                    it.fileName.startsWith(prefix = "apptrace_session_") &&
                    it.fileName.endsWith(suffix = ".txt")
            },
        )
        assertTrue(
            intents.any {
                it is InspectorIntent.ShareFile &&
                    it.fileName.startsWith(prefix = "apptrace_session_") &&
                    it.fileName.endsWith(suffix = ".har")
            },
        )
    }
}
