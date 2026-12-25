package com.apptrace.feature.inspector.navigation

import com.apptrace.domain.model.DbTable
import com.apptrace.domain.model.MockRule
import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.model.TraceEvent

/**
 * A full-screen destination of the Inspector Hub.
 * Routes are pushed onto [com.apptrace.feature.inspector.mvi.InspectorState.routeStack] and
 * rendered by the renderer registered for their class in [InspectorRouteRegistry].
 */
interface InspectorRoute

data class NetworkDetailRoute(val log: NetworkLog) : InspectorRoute

data class EventDetailRoute(val event: TraceEvent) : InspectorRoute

data class MockEditorRoute(
    val existingRule: MockRule? = null,
    val draft: MockRule? = null,
) : InspectorRoute

data class DbTableDetailRoute(
    val table: DbTable,
    val isPreference: Boolean = false,
) : InspectorRoute

data class PreferenceValueDetailRoute(
    val storeName: String,
    val prefKey: String,
    val prefValue: String,
    val valueType: String,
) : InspectorRoute

data object DeviceStudioRoute : InspectorRoute

data object SecurityPermissionsRoute : InspectorRoute
