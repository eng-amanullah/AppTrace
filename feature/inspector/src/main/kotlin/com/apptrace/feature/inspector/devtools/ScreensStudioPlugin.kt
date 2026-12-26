package com.apptrace.feature.inspector.devtools

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonTabBar
import com.apptrace.core.ui.common.CommonTabItem
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.feature.inspector.mvi.InspectorIntent
import kotlinx.coroutines.launch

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
        val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
        val scope = rememberCoroutineScope()
        val tabs = listOf(
            CommonTabItem(label = stringResource(id = R.string.apptrace_studio_tab_lifecycle)),
            CommonTabItem(label = stringResource(id = R.string.apptrace_studio_tab_compose)),
        )

        Column(modifier = Modifier.fillMaxSize()) {
            CommonTabBar(
                tabs = tabs,
                selectedIndex = pagerState.currentPage,
                palette = palette,
                onTabSelected = { index ->
                    scope.launch { pagerState.animateScrollToPage(page = index) }
                },
            )
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(weight = 1f),
            ) { page ->
                val plugin = if (page == 0) lifecyclePlugin else recompositionPlugin
                Box(modifier = Modifier.fillMaxSize()) {
                    plugin.Content(
                        palette = palette,
                        searchVisible = searchVisible,
                        clearTrigger = clearTrigger,
                        onIntent = onIntent,
                    )
                }
            }
        }
    }

    companion object {
        const val KEY = "screens"
    }
}
