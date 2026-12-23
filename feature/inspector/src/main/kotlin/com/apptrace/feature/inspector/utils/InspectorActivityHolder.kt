package com.apptrace.feature.inspector.utils

import androidx.compose.runtime.Composable
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.domain.model.AppTraceInterfaceMode
import com.apptrace.domain.model.MockRule
import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.model.TraceEvent
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.mvi.InspectorState
import com.apptrace.feature.inspector.mvi.InspectorStore

typealias HubTabContent = @Composable (
    state: InspectorState,
    palette: AppTracePalette,
    onIntent: (InspectorIntent) -> Unit,
) -> Unit

typealias NetworkDetailContent = @Composable (
    log: NetworkLog,
    mockRules: List<MockRule>,
    interfaceMode: AppTraceInterfaceMode,
    palette: AppTracePalette,
    onIntent: (InspectorIntent) -> Unit,
) -> Unit

typealias MockEditorContent = @Composable (
    existingRule: MockRule?,
    draft: MockRule?,
    palette: AppTracePalette,
    onIntent: (InspectorIntent) -> Unit,
) -> Unit

typealias EventDetailContent = @Composable (
    event: TraceEvent,
    palette: AppTracePalette,
    onIntent: (InspectorIntent) -> Unit,
) -> Unit

/** Lightweight DI bridge keeping `:feature` decoupled from `:apptrace` and individual tab modules. */
object InspectorActivityHolder {
    var storeProvider: (() -> InspectorStore)? = null
    var domainProvider: (() -> Set<String>)? = null
    var onRefreshDb: (() -> Unit)? = null
    var feedTab: HubTabContent? = null
    var mocksTab: HubTabContent? = null
    var dbTab: HubTabContent? = null
    var settingsTab: HubTabContent? = null
    var networkDetail: NetworkDetailContent? = null
    var eventDetail: EventDetailContent? = null
    var mockEditor: MockEditorContent? = null
}
