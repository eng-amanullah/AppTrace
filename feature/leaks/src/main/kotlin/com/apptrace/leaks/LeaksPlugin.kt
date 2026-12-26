package com.apptrace.leaks

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.feature.inspector.devtools.DeviceStudioPlugin
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.leaks.ui.LeaksScreen
import com.apptrace.leaks.utils.LeakWatcher

/**
 * Built-in Device Studio tab (`:feature:leaks`) providing lightweight Activity/object
 * memory leak detection inside AppTrace Device Studio.
 */
class LeaksPlugin : DeviceStudioPlugin {
    override val key: String = "leaks"
    override val label: String = "Leaks"
    override val description: String = "Detects destroyed Activities retained in memory after GC."
    override val icon: ImageVector = Icons.Rounded.BugReport
    override val artifactId: String = "apptrace"

    @Composable
    override fun Content(
        palette: AppTracePalette,
        onIntent: (intent: InspectorIntent) -> Unit,
    ) {
        LeaksScreen(palette = palette, onIntent = onIntent)
    }

    override fun onClose() {
        LeakWatcher.clear()
    }
}
