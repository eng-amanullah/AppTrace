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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.common.CommonScaffold
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.inspector.devtools.ActivityLifecycleTracker
import com.apptrace.feature.inspector.devtools.DeviceStudioModuleSpec
import com.apptrace.feature.inspector.devtools.DeviceStudioPlugin
import com.apptrace.feature.inspector.devtools.DeviceStudioRegistry
import com.apptrace.feature.inspector.devtools.RecompositionTracker
import com.apptrace.feature.inspector.mvi.InspectorIntent

private const val JITPACK_GROUP = "com.github.eng-amanullah.apptrace-android"
private const val JITPACK_VERSION = "1.0.1"

/**
 * Modular developer toolkit ("AppTrace Device Studio") launched from Settings.
 * Automatically discovers whichever optional JitPack modules (`apptrace-logcat`,
 * `apptrace-leaks`, `apptrace-profiler`) are on the host app's classpath, and displays
 * dependency snippets for any module not added yet.
 */
@Composable
fun DeviceStudioScreen(
    palette: AppTracePalette,
    onBack: () -> Unit,
    onIntent: (InspectorIntent) -> Unit,
) {
    val discoveredPlugins = remember {
        (DeviceStudioRegistry.discoverPlugins() + BuiltInLifecyclePlugin + BuiltInRecompositionPlugin)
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
        title = "Device Studio",
        subtitle = selectedPlugin?.label,
        palette = palette,
        onBackClick = onLeaveStudio,
        actions = {
            if (selectedPlugin?.supportsSearch == true) {
                IconButton(onClick = { searchVisible = !searchVisible }) {
                    Icon(
                        imageVector = if (searchVisible) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = if (searchVisible) "Close search" else "Search",
                        tint = headerIconTint,
                    )
                }
            }
            if (selectedPlugin?.supportsClear == true) {
                IconButton(onClick = { clearTrigger++ }) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = "Clear",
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

private object BuiltInLifecyclePlugin : DeviceStudioPlugin {
    override val key: String = "lifecycle"
    override val label: String = "Lifecycle"
    override val description: String = "Automatic host-app Activity lifecycle events."
    override val icon: ImageVector = Icons.Rounded.History
    override val artifactId: String = "apptrace"
    override val supportsSearch: Boolean = true
    override val supportsClear: Boolean = true

    @Composable
    override fun Content(
        palette: AppTracePalette,
        onIntent: (InspectorIntent) -> Unit,
    ) {
        LifecycleEventsScreen(palette = palette, onIntent = onIntent)
    }

    @Composable
    override fun Content(
        palette: AppTracePalette,
        searchVisible: Boolean,
        clearTrigger: Int,
        onIntent: (InspectorIntent) -> Unit,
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

@Composable
private fun StudioModulesPanel(
    knownSpecs: List<DeviceStudioModuleSpec>,
    installedPlugins: List<DeviceStudioPlugin>,
    disabledKeys: Set<String>,
    palette: AppTracePalette,
    onToggleEnabled: (String, Boolean) -> Unit,
    onOpenPlugin: (String) -> Unit,
    onCopyDependency: (DeviceStudioModuleSpec) -> Unit,
) {
    val installedByKey = remember(key1 = installedPlugins) {
        installedPlugins.associateBy { it.key }
    }
    val dividerColor = palette.outlineVariant.copy(alpha = 0.6f)

    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "studio_modules_header") {
            Column(
                verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(color = palette.surfaceContainerLow)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Text(
                    text = "OPTIONAL JITPACK MODULES",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp,
                    color = palette.primary,
                )
                Text(
                    text = "Add only the modules your app needs. Included modules are auto-detected and shown in the bottom bar.",
                    fontSize = 12.sp,
                    color = palette.onSurfaceVariant,
                )
            }
            HorizontalDivider(thickness = 1.dp, color = dividerColor)
        }

        items(
            items = knownSpecs,
            key = { spec -> spec.key },
        ) { spec ->
            val plugin = installedByKey[spec.key]
            val isInstalled = plugin != null
            val isEnabled = isInstalled && spec.key !in disabledKeys
            val depLine = """debugImplementation("$JITPACK_GROUP:${spec.artifactId}:$JITPACK_VERSION")"""

            Column(
                verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = plugin?.icon ?: Icons.Rounded.Extension,
                        contentDescription = null,
                        tint = if (isEnabled) palette.primary else palette.onSurfaceVariant,
                        modifier = Modifier.size(size = 24.dp),
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 2.dp),
                        modifier = Modifier.weight(weight = 1f),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                        ) {
                            Text(
                                text = spec.label,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.onSurface,
                            )
                            Text(
                                text = when {
                                    isEnabled -> "ACTIVE"
                                    isInstalled -> "DISABLED"
                                    else -> "NOT ADDED"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = when {
                                    isEnabled -> palette.success
                                    isInstalled -> palette.warning
                                    else -> palette.onSurfaceVariant
                                },
                            )
                        }
                        Text(
                            text = spec.description,
                            fontSize = 12.sp,
                            color = palette.onSurfaceVariant,
                        )
                    }
                }

                if (isInstalled) {
                    Row(
                        horizontalArrangement = Arrangement.End,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (isEnabled) {
                            TextButton(
                                onClick = { onOpenPlugin(spec.key) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = "Open",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.primary,
                                )
                            }
                        }
                        TextButton(
                            onClick = { onToggleEnabled(spec.key, !isEnabled) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = if (isEnabled) "Hide" else "Show",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isEnabled) palette.onSurfaceVariant else palette.primary,
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(size = 8.dp),
                        color = palette.surfaceContainerLow,
                        border = BorderStroke(width = 1.dp, color = dividerColor),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = depLine,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = palette.onSurfaceVariant,
                                modifier = Modifier
                                    .weight(weight = 1f)
                                    .padding(end = 8.dp),
                            )
                            TextButton(
                                onClick = { onCopyDependency(spec) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = null,
                                    tint = palette.primary,
                                    modifier = Modifier
                                        .padding(end = 4.dp)
                                        .size(size = 14.dp),
                                )
                                Text(
                                    text = "Copy",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.primary,
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(thickness = 1.dp, color = dividerColor)
        }
    }
}

@Composable
private fun StudioBottomNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    palette: AppTracePalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val fg = if (selected) palette.primary else palette.onSurfaceVariant
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = fg,
            modifier = Modifier.size(size = 20.dp),
        )
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = fg,
            maxLines = 1,
        )
    }
}

@Preview(name = "DeviceStudio — Modules Light", showBackground = true, widthDp = 390, heightDp = 760)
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
