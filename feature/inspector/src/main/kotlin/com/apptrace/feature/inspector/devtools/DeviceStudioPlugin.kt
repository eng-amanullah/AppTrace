package com.apptrace.feature.inspector.devtools

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.feature.inspector.mvi.InspectorIntent

/**
 * Contract implemented by each Device Studio tab module
 * (`:feature:logcat`, `:feature:leaks`, `:feature:profiler`, and built-in tabs).
 */
interface DeviceStudioPlugin {
    val key: String
    val label: String
    val description: String
    val icon: ImageVector
    val artifactId: String

    /** True when this tab shows a Search action in the Device Studio top bar. */
    val supportsSearch: Boolean get() = false

    /** True when this tab shows a Clear action in the Device Studio top bar. */
    val supportsClear: Boolean get() = false

    @Composable
    fun Content(
        palette: AppTracePalette,
        onIntent: (intent: InspectorIntent) -> Unit,
    )

    @Composable
    fun Content(
        palette: AppTracePalette,
        searchVisible: Boolean,
        clearTrigger: Int,
        onIntent: (intent: InspectorIntent) -> Unit,
    ) {
        Content(palette = palette, onIntent = onIntent)
    }

    /** Called when the user navigates back out of Device Studio (not on minimize/tab switch). */
    fun onClose() {}
}

/**
 * Metadata for a known optional module so Device Studio can show install instructions
 * when the module is not on the host app's classpath.
 */
data class DeviceStudioModuleSpec(
    val key: String,
    val label: String,
    val description: String,
    val artifactId: String,
    val pluginClassName: String,
)

/**
 * Auto-discovers optional Device Studio modules on the classpath via reflection
 * with zero hard dependency from `:apptrace` on optional artifacts.
 */
object DeviceStudioRegistry {
    val knownModules: List<DeviceStudioModuleSpec> = listOf(
        DeviceStudioModuleSpec(
            key = "logcat",
            label = "Logcat",
            description = "Live host-app logs filtered by level, tag, and message.",
            artifactId = "apptrace",
            pluginClassName = "com.apptrace.logcat.LogcatPlugin",
        ),
        DeviceStudioModuleSpec(
            key = "leaks",
            label = "Leaks",
            description = "Detects destroyed Activities retained in memory after GC.",
            artifactId = "apptrace",
            pluginClassName = "com.apptrace.leaks.LeaksPlugin",
        ),
        DeviceStudioModuleSpec(
            key = "profiler",
            label = "Profiler",
            description = "Live FPS, dropped frames, JVM/native heap, and thread count.",
            artifactId = "apptrace",
            pluginClassName = "com.apptrace.profiler.ProfilerPlugin",
        ),
        DeviceStudioModuleSpec(
            key = "recomposition",
            label = "Compose",
            description = "Tracks recomposition count, rate, and stability by composable name.",
            artifactId = "apptrace",
            pluginClassName = "com.apptrace.feature.recomposition.RecompositionPlugin",
        ),
        DeviceStudioModuleSpec(
            key = "lifecycle",
            label = "Lifecycle",
            description = "Records Activity lifecycle transitions and foreground durations.",
            artifactId = "apptrace",
            pluginClassName = "com.apptrace.feature.lifecycle.LifecyclePlugin",
        ),
        DeviceStudioModuleSpec(
            key = "tools",
            label = "Tools",
            description = "Device/build info, deeplink launcher, file browser, flags, and layout snapshot.",
            artifactId = "apptrace",
            pluginClassName = "com.apptrace.feature.tools.ToolsPlugin",
        ),
    )

    private val manualPlugins = mutableListOf<DeviceStudioPlugin>()

    /** Allows a host app to register custom [DeviceStudioPlugin] implementations manually. */
    fun register(plugin: DeviceStudioPlugin) {
        if (manualPlugins.none { it.key == plugin.key }) {
            manualPlugins.add(plugin)
        }
    }

    /** Returns all available plugins discovered on the classpath or registered manually. */
    fun discoverPlugins(): List<DeviceStudioPlugin> {
        val discovered = knownModules.mapNotNull { spec ->
            runCatching {
                val clazz = Class.forName(spec.pluginClassName)
                clazz.getDeclaredConstructor().newInstance() as? DeviceStudioPlugin
            }.getOrNull()
        }
        return (discovered + manualPlugins).distinctBy { it.key }
    }
}
