package com.apptrace.feature.inspector.devtools

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonTabBar
import com.apptrace.core.ui.common.CommonTabItem
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.feature.inspector.mvi.InspectorIntent

/**
 * Composite [DeviceStudioPlugin] unifying **Lifecycle** (Activity, Fragment, and Screen
 * timeline) and **Compose** (recomposition counts & stability) under one **Screens** tab
 * so Device Studio stays a clean 5-tab bar without hiding daily tools behind a menu.
 */
internal class ScreensStudioPlugin(
    private val lifecyclePlugin: DeviceStudioPlugin,
    private val recompositionPlugin: DeviceStudioPlugin,
) : DeviceStudioPlugin {
    override val key: String = KEY
    override val label: String = "Screens"
    override val description: String = "Lifecycle timeline (Activity, Fragment, Screen) and Compose recompositions."
    override val icon: ImageVector = Icons.Rounded.Layers
    override val artifactId: String = "apptrace"
    override val supportsSearch: Boolean = true
    override val supportsClear: Boolean = true

    override fun onClose() {
        lifecyclePlugin.onClose()
        recompositionPlugin.onClose()
    }

    @Composable
    override fun Content(
        palette: AppTracePalette,
        onIntent: (intent: InspectorIntent) -> Unit,
    ) {
        Content(
            palette = palette,
            searchVisible = false,
            clearTrigger = 0,
            onIntent = onIntent,
        )
    }

    @Composable
    override fun Content(
        palette: AppTracePalette,
        searchVisible: Boolean,
        clearTrigger: Int,
        onIntent: (intent: InspectorIntent) -> Unit,
    ) {
        var selectedSubTab by remember { mutableIntStateOf(value = 0) }
        val tabs = listOf(
            CommonTabItem(label = stringResource(id = R.string.apptrace_studio_tab_lifecycle)),
            CommonTabItem(label = stringResource(id = R.string.apptrace_studio_tab_compose)),
        )
        val activePlugin = if (selectedSubTab == 0) lifecyclePlugin else recompositionPlugin

        Column(modifier = Modifier.fillMaxSize()) {
            CommonTabBar(
                tabs = tabs,
                selectedIndex = selectedSubTab,
                palette = palette,
                onTabSelected = { index -> selectedSubTab = index },
            )
            Box(modifier = Modifier.weight(weight = 1f)) {
                activePlugin.Content(
                    palette = palette,
                    searchVisible = searchVisible,
                    clearTrigger = clearTrigger,
                    onIntent = onIntent,
                )
            }
        }
    }

    companion object {
        const val KEY = "screens"
    }
}
