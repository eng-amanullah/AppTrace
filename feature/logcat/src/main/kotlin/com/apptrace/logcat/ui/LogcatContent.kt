package com.apptrace.logcat.ui

import com.apptrace.core.common.extensions.equalsIgnoreCase

import android.os.Process
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowDown
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowUp
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.common.extensions.containsIgnoreCase
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonScrollJumpControls
import com.apptrace.core.ui.common.CommonEmptyState
import com.apptrace.core.ui.common.CommonSearchField
import com.apptrace.core.ui.common.CommonTabBar
import com.apptrace.core.ui.common.CommonTabItem
import com.apptrace.core.ui.common.DeleteConfirmBottomSheet
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.ui.LocalAppTraceSettings
import com.apptrace.logcat.composable.LogcatGroupCard
import com.apptrace.logcat.composable.LogcatRow
import com.apptrace.logcat.utils.LogcatBuffer
import com.apptrace.logcat.utils.LogcatEntry
import com.apptrace.logcat.utils.LogcatParser
import kotlinx.coroutines.launch

@Composable
fun LogcatScreen(
    palette: AppTracePalette,
    onIntent: (intent: InspectorIntent) -> Unit,
    searchVisible: Boolean = false,
    clearTrigger: Int = 0,
) {
    val context = LocalContext.current
    val packageName = remember(key1 = context) { context.packageName }
    val pid = remember { Process.myPid() }
    val entries by LogcatBuffer.entries.collectAsState()
    var showClearConfirm by remember { mutableStateOf(value = false) }

    LaunchedEffect(key1 = clearTrigger) {
        if (clearTrigger > 0 && entries.isNotEmpty()) {
            showClearConfirm = true
        }
    }

    LaunchedEffect(key1 = pid) {
        LogcatBuffer.start(pid = pid)
    }

    LogcatContent(
        entries = entries,
        palette = palette,
        packageName = packageName,
        pid = pid,
        searchVisible = searchVisible,
        onIntent = onIntent,
    )

    if (showClearConfirm) {
        DeleteConfirmBottomSheet(
            title = stringResource(id = R.string.apptrace_studio_logcat_clear_title),
            message = stringResource(id = R.string.apptrace_studio_logcat_clear_message, entries.size),
            palette = palette,
            confirmLabel = stringResource(id = R.string.apptrace_studio_clear),
            onConfirm = {
                showClearConfirm = false
                LogcatBuffer.clear()
            },
            onDismissRequest = { showClearConfirm = false },
        )
    }
}

@Composable
fun LogcatContent(
    entries: List<LogcatEntry>,
    palette: AppTracePalette,
    onIntent: (intent: InspectorIntent) -> Unit,
    packageName: String = "",
    pid: Int? = null,
    searchVisible: Boolean = false,
) {
    val levels = LogcatParser.LEVELS
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { levels.size })
    val coroutineScope = rememberCoroutineScope()
    var searchQuery by remember { mutableStateOf(value = "") }
    LaunchedEffect(key1 = searchVisible) {
        if (!searchVisible) searchQuery = ""
    }
    var expandedId by remember { mutableStateOf<Long?>(value = null) }
    val expandedGroups = remember { mutableStateMapOf<String, Boolean>() }
    val groupEnabled = LocalAppTraceSettings.current.groupLogcatItemsEnabled

    val latestId = entries.firstOrNull()?.id
    val tabs = remember {
        levels.map { level -> CommonTabItem(label = level) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(color = palette.surface),
    ) {
        CommonTabBar(
            tabs = tabs,
            selectedIndex = pagerState.currentPage,
            palette = palette,
            onTabSelected = { index ->
                coroutineScope.launch { pagerState.scrollToPage(page = index) }
            },
        )

        AnimatedVisibility(visible = searchVisible) {
            CommonSearchField(
                value = searchQuery,
                onValueChange = { query -> searchQuery = query },
                placeholder = stringResource(id = R.string.apptrace_studio_logcat_search_hint),
                palette = palette,
                autoFocus = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }

        if (packageName.isNotBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(color = palette.surfaceContainerLow.copy(alpha = 0.6f))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            ) {
                Text(
                    text = if (pid != null) "$packageName (PID $pid)" else packageName,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = palette.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }

        HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant)

        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = (pagerState.pageCount - 1).coerceAtLeast(minimumValue = 0),
            modifier = Modifier
                .fillMaxWidth()
                .weight(weight = 1f),
        ) { pageIndex ->
            val pageLevel = levels[pageIndex]
            var visibleCount by remember(key1 = pageLevel, key2 = searchQuery) {
                mutableIntStateOf(value = AppTraceConstants.DEFAULT_PAGE_SIZE)
            }
            val filtered = remember(
                latestId,
                pageLevel,
                searchQuery,
            ) {
                val q = searchQuery.trim()
                entries.filter { entry ->
                    val noiseOk = !LogcatParser.isSystemNoise(entry = entry)
                    val levelOk = pageLevel == "ALL" ||
                        entry.level.equalsIgnoreCase(pageLevel) ||
                        (pageLevel == "E" && (entry.level == "A" || entry.level == "F"))
                    val queryOk = q.isEmpty() ||
                        entry.tag.containsIgnoreCase(other = q) ||
                        entry.message.containsIgnoreCase(other = q)
                    noiseOk && levelOk && queryOk
                }
            }
            val listState = rememberLazyListState()
            val pagedEntries = remember(key1 = filtered, key2 = visibleCount) {
                filtered.take(n = visibleCount)
            }
            val shouldLoadMore by remember(key1 = listState, key2 = pagedEntries.size, key3 = filtered.size) {
                derivedStateOf {
                    val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                    pagedEntries.size < filtered.size && lastVisible >= pagedEntries.size - 3
                }
            }
            LaunchedEffect(key1 = shouldLoadMore) {
                if (shouldLoadMore) {
                    visibleCount += AppTraceConstants.DEFAULT_PAGE_SIZE
                }
            }

            if (filtered.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(all = 24.dp),
                ) {
                    val emptySubtitle = if (packageName.isNotBlank()) {
                        stringResource(id = R.string.apptrace_studio_logcat_empty_pkg, packageName)
                    } else {
                        stringResource(id = R.string.apptrace_studio_logcat_empty_default)
                    }
                    CommonEmptyState(
                        icon = Icons.Rounded.Terminal,
                        title = stringResource(id = R.string.apptrace_studio_logcat_empty_title),
                        subtitle = emptySubtitle,
                        palette = palette,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else {
                val scrolledDown by remember(key1 = listState) {
                    derivedStateOf { listState.firstVisibleItemIndex > 2 }
                }
                val canJump by remember(key1 = listState, key2 = scrolledDown) {
                    derivedStateOf { scrolledDown || listState.canScrollForward }
                }

                val groupedEntries = remember(key1 = pagedEntries, key2 = groupEnabled) {
                    if (groupEnabled) {
                        pagedEntries.groupBy { it.tag.ifBlank { "Logcat" } }.entries.toList()
                    } else {
                        emptyList()
                    }
                }
                Box(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(all = 0.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        if (groupEnabled) {
                            itemsIndexed(
                                items = groupedEntries,
                                key = { _, pair -> pair.key },
                            ) { _, (tag, groupList) ->
                                if (groupList.size > 1) {
                                    val isExpanded = expandedGroups[tag] ?: false
                                    LogcatGroupCard(
                                        tag = tag,
                                        entries = groupList,
                                        isExpanded = isExpanded,
                                        expandedEntryId = expandedId,
                                        palette = palette,
                                        onToggleGroupExpanded = { expandedGroups[tag] = !isExpanded },
                                        onToggleEntryExpanded = { id ->
                                            expandedId = if (expandedId == id) null else id
                                        },
                                        onCopy = { entry ->
                                            onIntent(
                                                InspectorIntent.CopyText(
                                                    label = entry.tag,
                                                    text = entry.raw,
                                                ),
                                            )
                                        },
                                    )
                                } else {
                                    val entry = groupList.first()
                                    LogcatRow(
                                        entry = entry,
                                        expanded = entry.id == expandedId,
                                        palette = palette,
                                        onToggleExpand = {
                                            expandedId = if (entry.id == expandedId) null else entry.id
                                        },
                                        onCopy = {
                                            onIntent(
                                                InspectorIntent.CopyText(
                                                    label = entry.tag,
                                                    text = entry.raw,
                                                ),
                                            )
                                        },
                                    )
                                }
                            }
                        } else {
                            itemsIndexed(
                                items = pagedEntries,
                                key = { _, item -> item.id },
                            ) { _, entry ->
                                LogcatRow(
                                    entry = entry,
                                    expanded = entry.id == expandedId,
                                    palette = palette,
                                    onToggleExpand = {
                                        expandedId = if (entry.id == expandedId) null else entry.id
                                    },
                                    onCopy = {
                                        onIntent(
                                            InspectorIntent.CopyText(
                                                label = entry.tag,
                                                text = entry.raw,
                                            ),
                                        )
                                    },
                                )
                            }
                        }
                    }

                    CommonScrollJumpControls(
                        listState = listState,
                        palette = palette,
                        modifier = Modifier
                            .align(alignment = Alignment.CenterEnd)
                            .padding(end = 12.dp),
                    )
                }
            }
        }
    }
}

private val previewLogcatEntries = listOf(
    LogcatEntry(1L, "19:14:22.104", "E", "OkHttp", "HTTP 406 Not Acceptable /oauth2/token", "12-23 19:14:22.104 E/OkHttp(1234): HTTP 406"),
    LogcatEntry(2L, "19:14:21.840", "W", "AppTrace", "Slow request detected: 1,420 ms", "12-23 19:14:21.840 W/AppTrace(1234): Slow request"),
    LogcatEntry(3L, "19:14:21.512", "I", "MainActivity", "AppTrace initialized successfully", "12-23 19:14:21.512 I/MainActivity(1234): AppTrace initialized"),
)

@Preview(name = "LogcatContent — Light", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun LogcatContentLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        LogcatContent(
            entries = previewLogcatEntries,
            palette = LocalAppTracePalette.current,
            onIntent = {},
        )
    }
}

@Preview(name = "LogcatContent — Dark", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun LogcatContentDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        LogcatContent(
            entries = previewLogcatEntries,
            palette = LocalAppTracePalette.current,
            onIntent = {},
        )
    }
}
