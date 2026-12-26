package com.apptrace.feature.tools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.feature.inspector.devtools.DeviceStudioPlugin
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.tools.ui.DeviceToolsScreen

class ToolsPlugin : DeviceStudioPlugin {
    override val key: String = "tools"
    override val label: String = "Tools"
    override val description: String = "Device/build info, deeplink launcher, file browser, flags, and layout snapshot."
    override val icon: ImageVector = Icons.Rounded.Devices
    override val artifactId: String = "apptrace"

    @Composable
    override fun Content(
        palette: AppTracePalette,
        onIntent: (intent: InspectorIntent) -> Unit,
    ) {
        DeviceToolsScreen(palette = palette, onIntent = onIntent)
    }
}
