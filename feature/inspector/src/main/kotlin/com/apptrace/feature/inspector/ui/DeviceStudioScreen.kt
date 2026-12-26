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
import androidx.compose.material.icons.rounded.MoreHoriz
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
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
import com.apptrace.feature.inspector.composable.StudioMoreToolItem
import com.apptrace.feature.inspector.composable.StudioMoreToolsSheet
import com.apptrace.feature.inspector.composable.StudioModulesPanel
import com.apptrace.feature.inspector.devtools.DeviceStudioModuleSpec
import com.apptrace.feature.inspector.devtools.DeviceStudioPlugin
import com.apptrace.feature.inspector.devtools.DeviceStudioRegistry
import com.apptrace.feature.inspector.devtools.ScreensStudioPlugin
import com.apptrace.feature.inspector.mvi.InspectorIntent

private const val JITPACK_GROUP = "com.github.eng-amanullah.apptrace-android"
private const val JITPACK_VERSION = "1.0.12"

@Composable
private fun localizedStudioPluginLabel(plugin: DeviceStudioPlugin): String = when (plugin.key) {
    "logcat" -> stringResource(id = R.string.apptrace_studio_tab_logcat)
    "leaks" -> stringResource(id = R.string.apptrace_studio_tab_leaks)
    "profiler" -> stringResource(id = R.string.apptrace_studio_tab_profiler)
    "recomposition" -> stringResource(id = R.string.apptrace_studio_tab_compose)
    "lifecycle" -> stringResource(id = R.string.apptrace_studio_tab_lifecycle)
    ScreensStudioPlugin.KEY -> stringResource(id = R.string.apptrace_studio_tab_screens)
    "tools" -> stringResource(id = R.string.apptrace_studio_tab_tools)
    else -> plugin.label
}

/**
 * Developer toolkit ("AppTrace Device Studio") launched from Settings.
 * Includes Logcat, Leaks, Profiler, Lifecycle, and Compose Recomposition tabs.
 */
@Composable
fun DeviceStudioScreen(
    palette: AppTracePalette,
    onBack: () -> Unit,
    onIntent: (intent: InspectorIntent) -> Unit,
) {
    val discoveredPlugins = remember {
        val raw = DeviceStudioRegistry.discoverPlugins().distinctBy { it.key }
        val lifecycle = raw.firstOrNull { it.key == "lifecycle" }
        val recomposition = raw.firstOrNull { it.key == "recomposition" }
        if (lifecycle != null && recomposition != null) {
            val combined = ScreensStudioPlugin(
                lifecyclePlugin = lifecycle,
                recompositionPlugin = recomposition,
            )
            buildList {
                var inserted = false
                raw.forEach { plugin ->
                    if (plugin.key == "lifecycle" || plugin.key == "recomposition") {
                        if (!inserted) {
                            add(combined)
                            inserted = true
                        }
                    } else {
                        add(plugin)
                    }
                }
            }
        } else {
            raw
        }
    }
    var selectedKey by remember(key1 = discoveredPlugins) {
        mutableStateOf<String?>(value = discoveredPlugins.firstOrNull()?.key)
    }
    val selectedPlugin = discoveredPlugins.firstOrNull { it.key == selectedKey }
    var searchVisible by remember(key1 = selectedKey) { mutableStateOf(value = false) }
    var clearTrigger by remember(key1 = selectedKey) { mutableIntStateOf(value = 0) }
    var showMoreSheet by remember { mutableStateOf(value = false) }
    val primaryPlugins = remember(key1 = discoveredPlugins) {
        if (discoveredPlugins.size <= 5) discoveredPlugins else discoveredPlugins.take(n = 4)
    }
    val overflowPlugins = remember(key1 = discoveredPlugins) {
        if (discoveredPlugins.size <= 5) emptyList() else discoveredPlugins.drop(n = 4)
    }
    val isOverflowSelected = overflowPlugins.any { it.key == selectedKey }
    val headerIconTint = if (palette.isDark) palette.onSurface else palette.onPrimary
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val dismissKeyboard: () -> Unit = {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    val onLeaveStudio: () -> Unit = {
        dismissKeyboard()
        discoveredPlugins.forEach { it.onClose() }
        onBack()
    }
    BackHandler(onBack = onLeaveStudio)

    CommonScaffold(
        title = stringResource(id = R.string.apptrace_studio_title),
        subtitle = selectedPlugin?.let { localizedStudioPluginLabel(plugin = it) },
        palette = palette,
        onBackClick = onLeaveStudio,
        actions = {
            if (selectedPlugin?.supportsSearch == true) {
                IconButton(
                    onClick = {
                        val next = !searchVisible
                        if (!next) dismissKeyboard()
                        searchVisible = next
                    },
                ) {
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
                IconButton(
                    onClick = {
                        dismissKeyboard()
                        clearTrigger++
                    },
                ) {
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
                        primaryPlugins.forEach { plugin ->
                            StudioBottomNavItem(
                                label = localizedStudioPluginLabel(plugin = plugin),
                                icon = plugin.icon,
                                selected = selectedPlugin?.key == plugin.key,
                                palette = palette,
                                onClick = {
                                    dismissKeyboard()
                                    selectedKey = plugin.key
                                },
                                modifier = Modifier.weight(weight = 1f),
                            )
                        }
                        if (overflowPlugins.isNotEmpty()) {
                            StudioBottomNavItem(
                                label = stringResource(id = R.string.apptrace_studio_tab_more),
                                icon = Icons.Rounded.MoreHoriz,
                                selected = isOverflowSelected,
                                palette = palette,
                                onClick = {
                                    dismissKeyboard()
                                    showMoreSheet = true
                                },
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
        if (showMoreSheet && overflowPlugins.isNotEmpty()) {
            val moduleSpecs = remember {
                DeviceStudioRegistry.knownModules.associateBy { it.key }
            }
            StudioMoreToolsSheet(
                title = stringResource(id = R.string.apptrace_studio_tab_more),
                items = overflowPlugins.map { plugin ->
                    StudioMoreToolItem(
                        key = plugin.key,
                        label = localizedStudioPluginLabel(plugin = plugin),
                        description = moduleSpecs[plugin.key]?.description.orEmpty(),
                        icon = plugin.icon,
                        selected = plugin.key == selectedKey,
                    )
                },
                palette = palette,
                onSelect = { key ->
                    showMoreSheet = false
                    dismissKeyboard()
                    selectedKey = key
                },
                onDismissRequest = { showMoreSheet = false },
            )
        }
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
