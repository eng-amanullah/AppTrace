package com.apptrace.feature.lifecycle

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.feature.inspector.devtools.ActivityLifecycleTracker
import com.apptrace.feature.inspector.devtools.DeviceStudioPlugin
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.lifecycle.ui.LifecycleEventsScreen

class LifecyclePlugin : DeviceStudioPlugin {
    override val key: String = "lifecycle"
    override val label: String = "Lifecycle"
    override val description: String = "Records Activity lifecycle transitions and foreground durations."
    override val icon: ImageVector = Icons.Rounded.Timeline
    override val artifactId: String = "apptrace"
    override val supportsSearch: Boolean = true
    override val supportsClear: Boolean = true

    @Composable
    override fun Content(
        palette: AppTracePalette,
        onIntent: (intent: InspectorIntent) -> Unit,
    ) {
        LifecycleEventsScreen(palette = palette, onIntent = onIntent)
    }

    @Composable
    override fun Content(
        palette: AppTracePalette,
        searchVisible: Boolean,
        clearTrigger: Int,
        onIntent: (intent: InspectorIntent) -> Unit,
    ) {
        LifecycleEventsScreen(
            palette = palette,
            searchVisible = searchVisible,
            clearTrigger = clearTrigger,
            onIntent = onIntent,
        )
    }

    override fun onClose() {
        ActivityLifecycleTracker.clear()
    }
}
