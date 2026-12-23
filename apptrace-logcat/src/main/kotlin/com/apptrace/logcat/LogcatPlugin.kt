package com.apptrace.logcat

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.feature.inspector.devtools.DeviceStudioPlugin
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.logcat.ui.LogcatScreen

/**
 * Optional JitPack module (`apptrace-logcat`) providing a live host-app Logcat viewer.
 */
class LogcatPlugin : DeviceStudioPlugin {
    override val key: String = "logcat"
    override val label: String = "Logcat"
    override val description: String = "Live host-app logs filtered by level, tag, and message."
    override val icon: ImageVector = Icons.Rounded.Terminal
    override val artifactId: String = "apptrace-logcat"

    @Composable
    override fun Content(
        palette: AppTracePalette,
        onIntent: (InspectorIntent) -> Unit,
    ) {
        LogcatScreen(palette = palette, onIntent = onIntent)
    }
}
