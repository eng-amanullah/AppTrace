package com.apptrace.feature.inspector.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonScaffold
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.inspector.composable.StudioBottomNavItem
import com.apptrace.feature.inspector.composable.StudioModulesPanel
import com.apptrace.feature.inspector.devtools.ActivityLifecycleTracker
import com.apptrace.feature.inspector.devtools.DeviceStudioModuleSpec
import com.apptrace.feature.inspector.devtools.DeviceStudioPlugin
import com.apptrace.feature.inspector.devtools.DeviceStudioRegistry
import com.apptrace.feature.inspector.devtools.RecompositionTracker
import com.apptrace.feature.inspector.mvi.InspectorIntent

private const val JITPACK_GROUP = "com.github.eng-amanullah.apptrace-android"
private const val JITPACK_VERSION = "1.0.0"

/**
 * Developer toolkit ("AppTrace Device Studio") launched from Settings.
 * Includes Logcat, Leaks, Profiler, Lifecycle, and Compose Recomposition tabs.
 */
@Composable
fun DeviceStudioScreen(
    palette: AppTracePalette,
    onBack: () -> Unit,
    onIntent: (InspectorIntent) -> Unit,
) {
    val discoveredPlugins = remember {
        (DeviceStudioRegistry.discoverPlugins() + BuiltInRecompositionPlugin + BuiltInDeviceToolsPlugin)
            .distinctBy { it.key }
    }
    var selectedKey by remember(key1 = discoveredPlugins) {
        mutableStateOf<String?>(value = discoveredPlugins.firstOrNull()?.key)
    }
    val selectedPlugin = discoveredPlugins.firstOrNull { it.key == selectedKey }
    var searchVisible by remember(key1 = selectedKey) { mutableStateOf(value = false) }
    var clearTrigger by remember(key1 = selectedKey) { mutableIntStateOf(value = 0) }
    val headerIconTint = if (palette.isDark) palette.onSurface else palette.onPrimary

    val onLeaveStudio: () -> Unit = {
        discoveredPlugins.forEach { it.onClose() }
        onBack()
    }
    BackHandler(onBack = onLeaveStudio)

    CommonScaffold(
        title = stringResource(id = R.string.apptrace_studio_title),
        subtitle = selectedPlugin?.label,
        palette = palette,
        onBackClick = onLeaveStudio,
        actions = {
            if (selectedPlugin?.supportsSearch == true) {
                IconButton(onClick = { searchVisible = !searchVisible }) {
                    Icon(
                        imageVector = if (searchVisible) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = stringResource(
                            id = if (searchVisible) {
                                R.string.apptrace_studio_close_search
                            } else {
                                R.string.apptrace_studio_search
                            },
                        ),
                        tint = headerIconTint,
                    )
                }
            }
            if (selectedPlugin?.supportsClear == true) {
                IconButton(onClick = { clearTrigger++ }) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = stringResource(id = R.string.apptrace_studio_clear),
                        tint = headerIconTint,
                    )
                }
            }
        },
        bottomBar = {
            if (discoveredPlugins.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(color = palette.surface)
                        .navigationBarsPadding(),
                ) {
                    HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant)
                    Row(modifier = Modifier.fillMaxWidth()) {
                        discoveredPlugins.forEach { plugin ->
                            StudioBottomNavItem(
                                label = plugin.label,
                                icon = plugin.icon,
                                selected = selectedPlugin?.key == plugin.key,
                                palette = palette,
                                onClick = { selectedKey = plugin.key },
                                modifier = Modifier.weight(weight = 1f),
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(color = palette.surface)
                .padding(paddingValues = innerPadding),
        ) {
            if (selectedPlugin != null) {
                selectedPlugin.Content(
                    palette = palette,
                    searchVisible = searchVisible,
                    clearTrigger = clearTrigger,
                    onIntent = onIntent,
                )
            } else {
                StudioModulesPanel(
                    knownSpecs = DeviceStudioRegistry.knownModules,
                    installedPlugins = discoveredPlugins,
                    disabledKeys = emptySet(),
                    palette = palette,
                    onToggleEnabled = { _, _ -> },
                    onOpenPlugin = { key -> selectedKey = key },
                    onCopyDependency = { spec ->
                        val snippet = """debugImplementation("$JITPACK_GROUP:${spec.artifactId}:$JITPACK_VERSION")"""
                        onIntent(
                            InspectorIntent.CopyText(
                                label = spec.artifactId,
                                text = snippet,
                            ),
                        )
                    },
                )
            }
        }
    }
}

private object BuiltInRecompositionPlugin : DeviceStudioPlugin {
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
        onIntent: (InspectorIntent) -> Unit,
    ) {
        RecompositionScreen(palette = palette, onIntent = onIntent)
    }

    @Composable
    override fun Content(
        palette: AppTracePalette,
        searchVisible: Boolean,
        clearTrigger: Int,
        onIntent: (InspectorIntent) -> Unit,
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

private object BuiltInDeviceToolsPlugin : DeviceStudioPlugin {
    override val key: String = "tools"
    override val label: String = "Tools"
    override val description: String = "Device/build info, deeplink launcher, and quick app cache/info actions."
    override val icon: ImageVector = Icons.Rounded.Devices
    override val artifactId: String = "apptrace"

    @Composable
    override fun Content(
        palette: AppTracePalette,
        onIntent: (InspectorIntent) -> Unit,
    ) {
        DeviceToolsScreen(palette = palette, onIntent = onIntent)
    }
}

@Composable
private fun DeviceStudioLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        StudioModulesPanel(
            knownSpecs = DeviceStudioRegistry.knownModules,
            installedPlugins = emptyList(),
            disabledKeys = emptySet(),
            palette = LocalAppTracePalette.current,
            onToggleEnabled = { _, _ -> },
            onOpenPlugin = {},
            onCopyDependency = {},
        )
    }
}

@Preview(name = "DeviceStudio — Modules Dark", showBackground = true, widthDp = 390, heightDp = 760)
@Composable
private fun DeviceStudioDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        StudioModulesPanel(
            knownSpecs = DeviceStudioRegistry.knownModules,
            installedPlugins = emptyList(),
            disabledKeys = emptySet(),
            palette = LocalAppTracePalette.current,
            onToggleEnabled = { _, _ -> },
            onOpenPlugin = {},
            onCopyDependency = {},
        )
    }
}
