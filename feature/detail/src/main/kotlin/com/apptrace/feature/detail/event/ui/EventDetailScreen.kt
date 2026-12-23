package com.apptrace.feature.detail.event.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.domain.model.TraceEvent
import com.apptrace.feature.detail.event.contract.EventDetailEvent
import com.apptrace.feature.inspector.mvi.InspectorIntent

/**
 * Stateful Route for the Event Detail screen.
 * Owns [EventDetailViewModel], collects state, and delegates pure UI rendering to [EventDetailContent].
 */
@Composable
fun EventDetailScreen(
    event: TraceEvent,
    palette: AppTracePalette,
    onIntent: (InspectorIntent) -> Unit,
    viewModel: EventDetailViewModel = viewModel(),
) {
    BackHandler {
        viewModel.onEvent(
            event = EventDetailEvent.Close(onIntent = onIntent),
        )
    }

    LaunchedEffect(key1 = event) {
        viewModel.onEvent(
            event = EventDetailEvent.LoadEvent(event = event),
        )
    }

    val state by viewModel.state.collectAsState()

    EventDetailContent(
        event = event,
        state = state,
        palette = palette,
        onEvent = viewModel::onEvent,
        onIntent = onIntent,
    )
}
