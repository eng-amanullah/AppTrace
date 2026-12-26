package com.apptrace.feature.recomposition

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.feature.inspector.devtools.DeviceStudioPlugin
import com.apptrace.feature.recomposition.tracker.RecompositionTracker
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.recomposition.ui.RecompositionScreen

class RecompositionPlugin : DeviceStudioPlugin {
    override val key: String = "recomposition"
    override val label: String = "Compose"
    override val description: String = "Tracks recomposition count, rate, and stability by composable name."
    override val icon: ImageVector = Icons.Rounded.Speed
    override val artifactId: String = "apptrace"
    override val supportsSearch: Boolean = true
    override val supportsClear: Boolean = true

    @Composable
    override fun Content(
        palette: AppTracePalette,
        onIntent: (intent: InspectorIntent) -> Unit,
    ) {
        RecompositionScreen(palette = palette, onIntent = onIntent)
    }

    @Composable
    override fun Content(
        palette: AppTracePalette,
        searchVisible: Boolean,
        clearTrigger: Int,
        onIntent: (intent: InspectorIntent) -> Unit,
    ) {
        RecompositionScreen(
            palette = palette,
            searchVisible = searchVisible,
            clearTrigger = clearTrigger,
            onIntent = onIntent,
        )
    }

    override fun onClose() {
        RecompositionTracker.clear()
    }
}
