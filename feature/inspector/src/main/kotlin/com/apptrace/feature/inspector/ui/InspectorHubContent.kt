package com.apptrace.feature.inspector.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TextSnippet
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Troubleshoot
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.ClearFeedConfirmSheet
import com.apptrace.core.ui.common.CommonActionSheet
import com.apptrace.core.ui.common.CommonScaffold
import com.apptrace.core.ui.common.CommonSheetAction
import com.apptrace.core.ui.components.AppTraceToneBadge
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.AppTraceTone
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceInterfaceMode
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.inspector.contract.InspectorHubEvent
import com.apptrace.feature.inspector.contract.InspectorHubState
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.mvi.InspectorState
import com.apptrace.feature.inspector.utils.HubTabContent
import com.apptrace.feature.inspector.utils.PreviewSampleData
import kotlinx.coroutines.launch

/**
 * Pure stateless UI for the Inspector Hub shell.
 * Receives [InspectorState] and [InspectorHubState], emits [InspectorHubEvent].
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
    settingsTab: HubTabContent?,
    onEvent: (InspectorHubEvent) -> Unit,
    onIntent: (InspectorIntent) -> Unit,
) {
    val tabCount = if (showSettingsTab) 4 else 3
    val clampedTab = state.activeHubTab.coerceIn(minimumValue = 0, maximumValue = tabCount - 1)
    val hubPagerState = rememberPagerState(initialPage = clampedTab, pageCount = { tabCount })
    val scope = rememberCoroutineScope()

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

    CommonScaffold(
        title = title,
        palette = palette,
        titleLeading = {
            Image(
                painter = painterResource(id = R.drawable.ic_apptrace_logo),
                contentDescription = title,
                modifier = Modifier
                    .size(size = 26.dp)
                    .clip(shape = RoundedCornerShape(size = 8.dp)),
            )
        },
        titleBadge = {
            AppTraceToneBadge(
                label = if (state.isPaused) {
                    stringResource(id = R.string.apptrace_paused)
                } else {
                    stringResource(id = R.string.apptrace_live)
                },
                tone = if (state.isPaused) AppTraceTone.WARNING else AppTraceTone.SUCCESS,
                palette = palette,
            )
        },
        actions = {
            val canShareSession = state.logs.isNotEmpty() || state.events.isNotEmpty()
            IconButton(
                onClick = { onEvent(InspectorHubEvent.OpenExportSheet) },
                enabled = canShareSession,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = stringResource(id = R.string.apptrace_action_export),
                    tint = palette.onSurfaceVariant.copy(alpha = if (canShareSession) 1f else 0.35f),
                )
            }
            IconButton(
                onClick = {
                    onEvent(
                        InspectorHubEvent.TogglePause(
                            currentPaused = state.isPaused,
                            onIntent = onIntent,
                        ),
                    )
                },
            ) {
                Icon(
                    imageVector = if (state.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                    contentDescription = stringResource(id = R.string.apptrace_action_pause_resume),
                    tint = palette.onSurfaceVariant,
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
                    imageVector = Icons.Rounded.DeleteSweep,
                    contentDescription = stringResource(id = R.string.apptrace_clear),
                    tint = palette.onSurfaceVariant.copy(alpha = if (canShareSession) 1f else 0.35f),
                )
            }
        },
        bottomBar = {
            NavigationBar(
                modifier = Modifier.imePadding(),
                containerColor = palette.surface,
            ) {
                NavigationBarItem(
                    selected = hubPagerState.currentPage == 0,
                    onClick = {
                        onEvent(InspectorHubEvent.SelectTab(index = 0, onIntent = onIntent))
                        scope.launch { hubPagerState.scrollToPage(page = 0) }
                    },
                    icon = { Icon(imageVector = Icons.Rounded.Troubleshoot, contentDescription = null) },
                    label = { Text(text = stringResource(id = R.string.apptrace_tab_feed)) },
                )
                NavigationBarItem(
                    selected = hubPagerState.currentPage == 1,
                    onClick = {
                        onEvent(InspectorHubEvent.SelectTab(index = 1, onIntent = onIntent))
                        scope.launch { hubPagerState.scrollToPage(page = 1) }
                    },
                    icon = { Icon(imageVector = Icons.Rounded.DataObject, contentDescription = null) },
                    label = { Text(text = stringResource(id = R.string.apptrace_tab_mocks)) },
                )
                NavigationBarItem(
                    selected = hubPagerState.currentPage == 2,
                    onClick = {
                        onEvent(InspectorHubEvent.SelectTab(index = 2, onIntent = onIntent))
                        scope.launch { hubPagerState.scrollToPage(page = 2) }
                    },
                    icon = { Icon(imageVector = Icons.Rounded.Storage, contentDescription = null) },
                    label = { Text(text = stringResource(id = R.string.apptrace_tab_db)) },
                )
                if (showSettingsTab) {
                    NavigationBarItem(
                        selected = hubPagerState.currentPage == 3,
                        onClick = {
                            onEvent(InspectorHubEvent.SelectTab(index = 3, onIntent = onIntent))
                            scope.launch { hubPagerState.scrollToPage(page = 3) }
                        },
                        icon = { Icon(imageVector = Icons.Rounded.Tune, contentDescription = null) },
                        label = { Text(text = stringResource(id = R.string.apptrace_tab_settings)) },
                    )
                }
            }
        },
    ) { innerPadding ->
        HorizontalPager(
            state = hubPagerState,
            modifier = Modifier
                .fillMaxSize()
                .background(color = palette.background)
                .padding(paddingValues = innerPadding),
        ) { page ->
            when (page) {
                0 -> feedTab?.invoke(state, palette, onIntent)
                1 -> mocksTab?.invoke(state, palette, onIntent)
                2 -> dbTab?.invoke(state, palette, onIntent)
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
                id = R.string.apptrace_counts_pair,
                pluralStringResource(
                    id = R.plurals.apptrace_api_call_count,
                    count = state.logs.size,
                    state.logs.size,
                ),
                pluralStringResource(
                    id = R.plurals.apptrace_event_count,
                    count = state.events.size,
                    state.events.size,
                ),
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
    name = "InspectorHubContent — AppTrace",
    showBackground = true,
    widthDp = 412,
    heightDp = 915,
)
@Composable
private fun InspectorHubContentAppTracePreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        InspectorHubContent(
            state = InspectorState(
                logs = listOf(PreviewSampleData.successLog),
                events = listOf(PreviewSampleData.crashEvent),
            ),
            hubState = InspectorHubState(),
            title = "AppTrace",
            showSettingsTab = true,
            palette = LocalAppTracePalette.current,
            feedTab = null,
            mocksTab = null,
            dbTab = null,
            settingsTab = null,
            onEvent = {},
            onIntent = {},
        )
    }
}

@Preview(
    name = "InspectorHubContent — Chucker Classic",
    showBackground = true,
    widthDp = 412,
    heightDp = 915,
)
@Composable
private fun InspectorHubContentChuckerClassicPreview() {
    val baseState = InspectorState(
        logs = listOf(PreviewSampleData.successLog),
        events = listOf(PreviewSampleData.crashEvent),
    )
    val state = baseState.copy(
        settings = baseState.settings.copy(
            interfaceMode = AppTraceInterfaceMode.CHUCKER_CLASSIC,
        ),
    )
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        InspectorHubContent(
            state = state,
            hubState = InspectorHubState(),
            title = "AppTrace",
            showSettingsTab = true,
            palette = LocalAppTracePalette.current,
            feedTab = null,
            mocksTab = null,
            dbTab = null,
            settingsTab = null,
            onEvent = {},
            onIntent = {},
        )
    }
}
