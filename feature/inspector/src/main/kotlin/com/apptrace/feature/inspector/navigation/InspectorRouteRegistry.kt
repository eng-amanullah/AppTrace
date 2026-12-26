package com.apptrace.feature.inspector.navigation

import androidx.compose.runtime.Composable
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.mvi.InspectorState
import kotlin.reflect.KClass

typealias RouteRenderer = @Composable (
    route: InspectorRoute,
    state: InspectorState,
    palette: AppTracePalette,
    onIntent: (intent: InspectorIntent) -> Unit,
) -> Unit

/**
 * Maps each [InspectorRoute] class to the composable that renders it.
 * Registering a new route is the only wiring a new full-screen interface needs.
 */
class InspectorRouteRegistry {

    private val renderers = mutableMapOf<KClass<out InspectorRoute>, RouteRenderer>()

    fun <R : InspectorRoute> register(
        type: KClass<R>,
        content: @Composable (route: R, state: InspectorState, palette: AppTracePalette, onIntent: (intent: InspectorIntent) -> Unit) -> Unit,
    ) {
        @Suppress("UNCHECKED_CAST")
        renderers[type] = { route, state, palette, onIntent ->
            content(route as R, state, palette, onIntent)
        }
    }

    @Composable
    fun Render(
        route: InspectorRoute,
        state: InspectorState,
        palette: AppTracePalette,
        onIntent: (intent: InspectorIntent) -> Unit,
    ) {
        renderers[route::class]?.invoke(route, state, palette, onIntent)
    }
}
