package com.apptrace.feature.inspector.utils

import androidx.compose.runtime.Composable
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.mvi.InspectorState
import com.apptrace.feature.inspector.mvi.InspectorStore
import com.apptrace.feature.inspector.navigation.InspectorRouteRegistry

typealias HubTabContent = @Composable (
    state: InspectorState,
    palette: AppTracePalette,
    onIntent: (intent: InspectorIntent) -> Unit,
) -> Unit

/** Lightweight DI bridge keeping `:feature` decoupled from `:apptrace` and individual tab modules. */
object InspectorActivityHolder {
    var storeProvider: (() -> InspectorStore)? = null
    var domainProvider: (() -> Set<String>)? = null
    var onRefreshDb: (() -> Unit)? = null
    var feedTab: HubTabContent? = null
    var mocksTab: HubTabContent? = null
    var dbTab: HubTabContent? = null
    var curlTab: HubTabContent? = null
    var settingsTab: HubTabContent? = null
    val routes = InspectorRouteRegistry()
}
