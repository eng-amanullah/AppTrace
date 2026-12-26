package com.apptrace.feature.inspector.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.TextSnippet
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.ClearFeedConfirmSheet
import com.apptrace.core.ui.common.CommonActionSheet
import com.apptrace.core.ui.common.CommonScaffold
import com.apptrace.core.ui.common.CommonSearchField
import com.apptrace.core.ui.common.CommonSheetAction
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.inspector.composable.MinimalBottomNavBar
import com.apptrace.feature.inspector.contract.InspectorHubEvent
import com.apptrace.feature.inspector.contract.InspectorHubState
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.mvi.InspectorState
import com.apptrace.feature.inspector.utils.HubTabContent
import com.apptrace.feature.inspector.utils.InspectorActivityHolder
import com.apptrace.feature.inspector.utils.PreviewSampleData
import kotlinx.coroutines.launch

/**
 * Pure stateless UI for the Inspector Hub shell matching the AppTrace Minimal design:
 * solid primary top bar (light) / surface top bar (dark), flat bottom tab bar with
 * a `2.dp` top active indicator bar.
 */
@Composable
fun InspectorHubContent(
    state: InspectorState,
    hubState: InspectorHubState,
    title: String,
    showSettingsTab: Boolean,
    palette: AppTracePalette,
    feedTab: HubTabContent?,
    mocksTab: HubTabContent?,
    dbTab: HubTabContent?,
    curlTab: HubTabContent?,
    settingsTab: HubTabContent?,
    onEvent: (event: InspectorHubEvent) -> Unit,
    onIntent: (intent: InspectorIntent) -> Unit,
) {
    val tabCount = if (showSettingsTab) 5 else 4
    val clampedTab = state.activeHubTab.coerceIn(minimumValue = 0, maximumValue = tabCount - 1)
    val hubPagerState = rememberPagerState(initialPage = clampedTab, pageCount = { tabCount })
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val headerIconTint = if (palette.isDark) palette.onSurfaceVariant else palette.onPrimary
    var showFeedSearch by remember { mutableStateOf(value = false) }
    LaunchedEffect(key1 = showFeedSearch) {
        if (!showFeedSearch) {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
            if (state.feedSearch.isNotEmpty()) {
                onIntent(InspectorIntent.UpdateFeedSearch(query = ""))
            }
        }
    }
    LaunchedEffect(key1 = clampedTab) {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        if (clampedTab != 0 && showFeedSearch) {
            showFeedSearch = false
        }
    }
    LaunchedEffect(key1 = hubPagerState.isScrollInProgress) {
        if (hubPagerState.isScrollInProgress) {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
        }
    }

    LaunchedEffect(key1 = hubPagerState.settledPage) {
        if (hubPagerState.settledPage != state.activeHubTab) {
            onEvent(
                InspectorHubEvent.SelectTab(
                    index = hubPagerState.settledPage,
                    onIntent = onIntent,
                ),
            )
        }
    }
    LaunchedEffect(key1 = clampedTab) {
        if (hubPagerState.settledPage != clampedTab && !hubPagerState.isScrollInProgress) {
            hubPagerState.scrollToPage(page = clampedTab)
        }
    }

    val context = LocalContext.current
    val hostAppName = remember(key1 = context) {
        runCatching {
            context.applicationInfo.loadLabel(context.packageManager).toString()
        }.getOrDefault(defaultValue = "")
    }
    val activeTabLabel = when (clampedTab) {
        0 -> stringResource(id = R.string.apptrace_tab_feed)
        1 -> stringResource(id = R.string.apptrace_tab_mocks)
        2 -> stringResource(id = R.string.apptrace_tab_db)
        else -> stringResource(id = R.string.apptrace_tab_settings)
    }
    val activeSubtitle = hostAppName.ifBlank { activeTabLabel }

    CommonScaffold(
        title = title,
        subtitle = activeSubtitle,
        palette = palette,
        titleLeading = {
            Image(
                painter = painterResource(id = R.drawable.ic_apptrace_logo),
                contentDescription = title,
                modifier = Modifier
                    .size(size = 40.dp)
                    .clip(shape = RoundedCornerShape(size = 8.dp))
                    .background(color = Color.White)
                    .padding(all = 2.dp),
            )
        },
        actions = {
            val canShareSession = state.logs.isNotEmpty() || state.events.isNotEmpty()
            when (clampedTab) {
                0 -> {
                    IconButton(
                        onClick = {
                            val next = !showFeedSearch
                            showFeedSearch = next
                            if (!next) {
                                onIntent(InspectorIntent.UpdateFeedSearch(query = ""))
                            }
                        },
                    ) {
                        Icon(
                            imageVector = if (showFeedSearch) Icons.Rounded.Close else Icons.Rounded.Search,
                            contentDescription = stringResource(id = R.string.apptrace_action_search),
                            tint = headerIconTint,
                            modifier = Modifier.size(size = 20.dp),
                        )
                    }
                    IconButton(
                        onClick = { onEvent(InspectorHubEvent.OpenExportSheet) },
                        enabled = canShareSession,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = stringResource(id = R.string.apptrace_action_export),
                            tint = headerIconTint.copy(alpha = if (canShareSession) 1f else 0.4f),
                            modifier = Modifier.size(size = 20.dp),
                        )
                    }
                    IconButton(
                        onClick = {
                            onEvent(
                                InspectorHubEvent.RequestClearFeed(
                                    confirmBeforeClear = state.settings.confirmBeforeClear,
                                    onIntent = onIntent,
                                ),
                            )
                        },
                        enabled = canShareSession,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = stringResource(id = R.string.apptrace_clear),
                            tint = headerIconTint.copy(alpha = if (canShareSession) 1f else 0.4f),
                            modifier = Modifier.size(size = 20.dp),
                        )
                    }
                }

                1 -> Unit

                2 -> {
                    IconButton(
                        onClick = { InspectorActivityHolder.onRefreshDb?.invoke() },
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(id = R.string.apptrace_refresh_db_cd),
                            tint = headerIconTint,
                            modifier = Modifier.size(size = 20.dp),
                        )
                    }
                    IconButton(
                        onClick = { onEvent(InspectorHubEvent.OpenExportSheet) },
                        enabled = canShareSession,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = stringResource(id = R.string.apptrace_action_export),
                            tint = headerIconTint.copy(alpha = if (canShareSession) 1f else 0.4f),
                            modifier = Modifier.size(size = 20.dp),
                        )
                    }
                }

                3 -> Unit

                else -> {
                    Text(
                        text = "v1.0.10",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = headerIconTint,
                        modifier = Modifier.padding(end = 12.dp),
                    )
                }
            }
        },
        headerBottomContent = {
            AnimatedVisibility(visible = clampedTab == 0 && showFeedSearch) {
                CommonSearchField(
                    value = state.feedSearch,
                    onValueChange = { query ->
                        onIntent(InspectorIntent.UpdateFeedSearch(query = query))
                    },
                    placeholder = stringResource(id = R.string.apptrace_search_feed_hint),
                    palette = palette,
                    autoFocus = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(color = palette.surface)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        },
        bottomBar = {
            MinimalBottomNavBar(
                selectedIndex = hubPagerState.currentPage,
                showSettingsTab = showSettingsTab,
                palette = palette,
                onTabSelected = { index ->
                    onEvent(InspectorHubEvent.SelectTab(index = index, onIntent = onIntent))
                    scope.launch { hubPagerState.scrollToPage(page = index) }
                },
            )
        },
    ) { innerPadding ->
        HorizontalPager(
            state = hubPagerState,
            userScrollEnabled = false,
            modifier = Modifier
                .fillMaxSize()
                .background(color = palette.surface)
                .padding(paddingValues = innerPadding),
        ) { page ->
            when (page) {
                0 -> feedTab?.invoke(state, palette, onIntent)
                1 -> mocksTab?.invoke(state, palette, onIntent)
                2 -> dbTab?.invoke(state, palette, onIntent)
                3 -> curlTab?.invoke(state, palette, onIntent)
                else -> settingsTab?.invoke(state, palette, onIntent)
            }
        }
    }

    if (hubState.showClearConfirmSheet) {
        ClearFeedConfirmSheet(
            apiCount = state.logs.size,
            eventCount = state.events.size,
            palette = palette,
            onDismiss = { onEvent(InspectorHubEvent.DismissClearConfirmSheet) },
            onConfirmClear = { dontAskAgain ->
                onEvent(
                    InspectorHubEvent.ConfirmClearFeed(
                        doNotAskAgain = dontAskAgain,
                        onIntent = onIntent,
                    ),
                )
            },
        )
    }

    if (hubState.showExportSheet) {
        CommonActionSheet(
            title = stringResource(id = R.string.apptrace_export_session_title),
            subtitle = stringResource(
                id = R.string.apptrace_export_session_subtitle,
                state.logs.size,
                state.events.size,
            ),
            palette = palette,
            onDismissRequest = { onEvent(InspectorHubEvent.DismissExportSheet) },
            actions = listOf(
                CommonSheetAction(
                    title = stringResource(id = R.string.apptrace_export_text_title),
                    subtitle = stringResource(id = R.string.apptrace_export_text_subtitle),
                    icon = Icons.AutoMirrored.Rounded.TextSnippet,
                    tint = palette.primary,
                    onClick = {
                        onEvent(
                            InspectorHubEvent.ShareQaSummary(
                                logs = state.logs,
                                events = state.events,
                                onIntent = onIntent,
                            ),
                        )
                    },
                ),
                CommonSheetAction(
                    title = stringResource(id = R.string.apptrace_export_file_title),
                    subtitle = stringResource(id = R.string.apptrace_export_file_subtitle),
                    icon = Icons.Rounded.Description,
                    tint = palette.success,
                    onClick = {
                        onEvent(
                            InspectorHubEvent.ShareSessionTextFile(
                                logs = state.logs,
                                events = state.events,
                                onIntent = onIntent,
                            ),
                        )
                    },
                ),
                CommonSheetAction(
                    title = stringResource(id = R.string.apptrace_export_har_title),
                    subtitle = if (state.logs.isEmpty()) {
                        stringResource(id = R.string.apptrace_export_har_empty)
                    } else {
                        stringResource(id = R.string.apptrace_export_har_subtitle)
                    },
                    icon = Icons.Rounded.DataObject,
                    tint = palette.warning,
                    enabled = state.logs.isNotEmpty(),
                    onClick = {
                        onEvent(
                            InspectorHubEvent.ShareHarArchive(
                                logs = state.logs,
                                onIntent = onIntent,
                            ),
                        )
                    },
                ),
            ),
        )
    }
}

@Preview(
    name = "InspectorHubContent — Light",
    showBackground = true,
    widthDp = 390,
    heightDp = 844,
)
@Composable
private fun InspectorHubContentLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        InspectorHubContent(
            state = InspectorState(
                logs = listOf(PreviewSampleData.successLog),
                events = listOf(PreviewSampleData.crashEvent),
            ),
            hubState = InspectorHubState(),
            title = stringResource(id = R.string.apptrace_app_name),
            showSettingsTab = true,
            palette = LocalAppTracePalette.current,
            feedTab = null,
            mocksTab = null,
            dbTab = null,
            curlTab = null,
            settingsTab = null,
            onEvent = {},
            onIntent = {},
        )
    }
}

@Preview(
    name = "InspectorHubContent — Dark",
    showBackground = true,
    widthDp = 390,
    heightDp = 844,
)
@Composable
private fun InspectorHubContentDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        InspectorHubContent(
            state = InspectorState(
                logs = listOf(PreviewSampleData.successLog),
                events = listOf(PreviewSampleData.crashEvent),
            ),
            hubState = InspectorHubState(),
            title = stringResource(id = R.string.apptrace_app_name),
            showSettingsTab = true,
            palette = LocalAppTracePalette.current,
            feedTab = null,
            mocksTab = null,
            dbTab = null,
            curlTab = null,
            settingsTab = null,
            onEvent = {},
            onIntent = {},
        )
    }
}
