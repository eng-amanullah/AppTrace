package com.apptrace.profiler

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.feature.inspector.devtools.DeviceStudioPlugin
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.profiler.ui.ProfilerScreen

/**
 * Optional JitPack module (`apptrace-profiler`) providing live FPS, jank,
 * JVM/native heap memory, and active thread profiling.
 */
class ProfilerPlugin : DeviceStudioPlugin {
    override val key: String = "profiler"
    override val label: String = "Profiler"
    override val description: String = "Live FPS, dropped frames, JVM/native heap, and thread count."
    override val icon: ImageVector = Icons.Rounded.Speed
    override val artifactId: String = "apptrace-profiler"

    @Composable
    override fun Content(
        palette: AppTracePalette,
        onIntent: (InspectorIntent) -> Unit,
    ) {
        ProfilerScreen(palette = palette)
    }
}
