package com.apptrace.feature.detail.network.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.format.AppTraceFormat
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonScaffold
import com.apptrace.core.ui.common.CommonSearchField
import com.apptrace.core.ui.common.CommonShareSheet
import com.apptrace.core.ui.common.CommonTabBar
import com.apptrace.core.ui.common.CommonTabItem
import com.apptrace.core.ui.components.MockRuleGroupCard
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.export.HarFormatter
import com.apptrace.domain.model.AppTraceInterfaceMode
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.MockRule
import com.apptrace.domain.model.NetworkLog
import com.apptrace.feature.detail.network.composable.CurlTabContent
import com.apptrace.feature.detail.network.composable.DetailMockHeaderCard
import com.apptrace.feature.detail.network.composable.overviewTabContent
import com.apptrace.feature.detail.network.composable.payloadTabContent
import com.apptrace.feature.detail.network.contract.NetworkDetailState
import com.apptrace.feature.detail.network.contract.NetworkDetailEvent
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.utils.PreviewSampleData
import kotlinx.coroutines.launch

/**
 * Pure stateless UI for the Network Detail screen.
 * Receives immutable [NetworkDetailState] and emits [NetworkDetailEvent] / [InspectorIntent].
 */
@Composable
fun NetworkDetailContent(
    log: NetworkLog,
    state: NetworkDetailState,
    interfaceMode: AppTraceInterfaceMode,
    endpointPath: String,
    endpointMocks: List<MockRule>,
    groupedMocks: List<List<MockRule>>,
    activeMockCount: Int,
    shareText: String,
    curl: String,
    palette: AppTracePalette,
    onEvent: (NetworkDetailEvent) -> Unit,
    onIntent: (InspectorIntent) -> Unit,
) {
    val classicModeEnabled = interfaceMode == AppTraceInterfaceMode.CHUCKER_CLASSIC
    val canShare = shareText.isNotBlank()
    val tabs = listOf(
        CommonTabItem(label = stringResource(id = R.string.apptrace_detail_tab_overview)),
        CommonTabItem(label = stringResource(id = R.string.apptrace_detail_tab_request)),
        CommonTabItem(label = stringResource(id = R.string.apptrace_detail_tab_response)),
        CommonTabItem(label = "cURL"),
        CommonTabItem(
            label = stringResource(id = R.string.apptrace_detail_tab_mock),
            count = endpointMocks.size.takeIf { it > 0 },
        ),
    )
    val pagerState = rememberPagerState(pageCount = { tabs.size })
    val scope = rememberCoroutineScope()

    CommonScaffold(
        title = "${log.method} ${log.path}",
        subtitle = log.host,
        palette = palette,
        subtitleLeading = {
            Icon(
                imageVector = if (log.isHttps) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                contentDescription = null,
                tint = if (log.isHttps) palette.success else palette.warning,
                modifier = Modifier.size(size = 12.dp),
            )
        },
        onBackClick = { onIntent(InspectorIntent.CloseDetail) },
        actions = {
            IconButton(onClick = { onEvent(NetworkDetailEvent.ToggleSearch) }) {
                Icon(
                    imageVector = if (state.showSearch) Icons.Rounded.Close else Icons.Rounded.Search,
                    contentDescription = stringResource(id = R.string.apptrace_action_search),
                    tint = palette.onSurface,
                )
            }
            IconButton(onClick = { onEvent(NetworkDetailEvent.CopyCurl(log = log, onIntent = onIntent)) }) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = stringResource(id = R.string.apptrace_action_copy_curl),
                    tint = palette.onSurface,
                )
            }
            IconButton(
                onClick = { onEvent(NetworkDetailEvent.OpenShareSheet) },
                enabled = canShare,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = stringResource(id = R.string.apptrace_action_share),
                    tint = palette.onSurface.copy(alpha = if (canShare) 1f else 0.35f),
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(color = palette.background)
                .padding(paddingValues = innerPadding),
        ) {
            AnimatedVisibility(visible = state.showSearch) {
                CommonSearchField(
                    value = state.searchQuery,
                    onValueChange = { onEvent(NetworkDetailEvent.UpdateSearchQuery(query = it)) },
                    placeholder = stringResource(id = R.string.apptrace_detail_search_hint),
                    palette = palette,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                )
            }

            CommonTabBar(
                tabs = tabs,
                selectedIndex = pagerState.currentPage,
                palette = palette,
                onTabSelected = { idx -> scope.launch { pagerState.animateScrollToPage(page = idx) } },
            )

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(weight = 1f),
            ) { page ->
                LazyColumn(
                    contentPadding = PaddingValues(all = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(space = 12.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    when (page) {
                        0 -> overviewTabContent(
                            log = log,
                            palette = palette,
                            onIntent = onIntent,
                            canShare = canShare,
                            onOpenShare = { onEvent(NetworkDetailEvent.OpenShareSheet) },
                            classicMode = classicModeEnabled,
                        )

                        1 -> payloadTabContent(
                            label = "Request",
                            headers = log.requestHeaders,
                            body = log.requestBody,
                            error = null,
                            searchQuery = state.searchQuery,
                            palette = palette,
                            onIntent = onIntent,
                            classicMode = classicModeEnabled,
                        )

                        2 -> payloadTabContent(
                            label = "Response",
                            headers = log.responseHeaders,
                            body = log.responseBody,
                            error = log.error,
                            searchQuery = state.searchQuery,
                            palette = palette,
                            onIntent = onIntent,
                            classicMode = classicModeEnabled,
                        )

                        3 -> item {
                            CurlTabContent(
                                curl = curl,
                                palette = palette,
                                onCopy = { onEvent(NetworkDetailEvent.CopyCurl(log = log, onIntent = onIntent)) },
                                onShare = { onEvent(NetworkDetailEvent.ShareCurl(log = log, onIntent = onIntent)) },
                            )
                        }

                        4 -> {
                            item {
                                DetailMockHeaderCard(
                                    method = log.method,
                                    endpointPath = endpointPath,
                                    totalCount = endpointMocks.size,
                                    activeCount = activeMockCount,
                                    palette = palette,
                                    onCreateMock = {
                                        onEvent(NetworkDetailEvent.CreateMockFromResponse(log = log, onIntent = onIntent))
                                    },
                                )
                            }
                            groupedMocks.forEach { rules ->
                                val matchesThisRequest = rules.any {
                                    it.matches(requestMethod = log.method, requestUrl = log.url)
                                }
                                item(
                                    key = "mock_group_${rules.first().pathPattern.trim().lowercase()}",
                                ) {
                                    MockRuleGroupCard(
                                        rules = rules,
                                        palette = palette,
                                        highlightMatch = matchesThisRequest,
                                        onEdit = { onEvent(NetworkDetailEvent.EditMock(rule = it, onIntent = onIntent)) },
                                        onToggle = { id -> onEvent(NetworkDetailEvent.ToggleMock(id = id, onIntent = onIntent)) },
                                        onDelete = { id -> onEvent(NetworkDetailEvent.DeleteMock(id = id, onIntent = onIntent)) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.showShareSheet) {
        CommonShareSheet(
            subtitle = "${log.method} ${log.path}",
            palette = palette,
            onDismissRequest = { onEvent(NetworkDetailEvent.DismissShareSheet) },
            onShareText = {
                onIntent(InspectorIntent.ShareText(subject = "${log.method} ${log.path}", text = shareText))
            },
            onShareCurl = {
                onEvent(NetworkDetailEvent.ShareCurl(log = log, onIntent = onIntent))
            },
            onShareFile = {
                onIntent(
                    InspectorIntent.ShareFile(
                        subject = "${log.method} ${log.path}",
                        fileName = AppTraceFormat.safeFilename(prefix = log.method, extension = "txt"),
                        mimeType = "text/plain",
                        content = shareText,
                    ),
                )
            },
            onShareHar = {
                onIntent(
                    InspectorIntent.ShareFile(
                        subject = "${log.method} ${log.path} (HAR)",
                        fileName = AppTraceFormat.safeFilename(prefix = log.method, extension = "har"),
                        mimeType = "application/json",
                        content = HarFormatter.toHar(logs = listOf(log)),
                    ),
                )
            },
        )
    }
}

@Preview(name = "NetworkDetailContent — AppTrace", showBackground = true, widthDp = 412, heightDp = 760)
@Composable
private fun NetworkDetailContentAppTracePreview() {
    val log = PreviewSampleData.errorLog
    val mocks = PreviewSampleData.sampleMockRules
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        NetworkDetailContent(
            log = log,
            state = NetworkDetailState(),
            interfaceMode = AppTraceInterfaceMode.APPTRACE,
            endpointPath = log.path.substringBefore(delimiter = "?").trim(),
            endpointMocks = mocks,
            groupedMocks = mocks.groupBy { it.pathPattern }.values.toList(),
            activeMockCount = mocks.count { it.enabled },
            shareText = log.toShareText(),
            curl = log.toCurl(),
            palette = LocalAppTracePalette.current,
            onEvent = {},
            onIntent = {},
        )
    }
}

@Preview(name = "NetworkDetailContent — Chucker Classic", showBackground = true, widthDp = 412, heightDp = 760)
@Composable
private fun NetworkDetailContentChuckerClassicPreview() {
    val log = PreviewSampleData.errorLog
    val mocks = PreviewSampleData.sampleMockRules
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        NetworkDetailContent(
            log = log,
            state = NetworkDetailState(showSearch = true, searchQuery = "error"),
            interfaceMode = AppTraceInterfaceMode.CHUCKER_CLASSIC,
            endpointPath = log.path.substringBefore(delimiter = "?").trim(),
            endpointMocks = mocks,
            groupedMocks = mocks.groupBy { it.pathPattern }.values.toList(),
            activeMockCount = mocks.count { it.enabled },
            shareText = log.toShareText(),
            curl = log.toCurl(),
            palette = LocalAppTracePalette.current,
            onEvent = {},
            onIntent = {},
        )
    }
}
