package com.apptrace.logcat.ui

import android.os.Process
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowDown
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowUp
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.common.extensions.containsIgnoreCase
import com.apptrace.core.ui.common.CommonEmptyState
import com.apptrace.core.ui.common.CommonSearchField
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.logcat.composable.LogcatRow
import com.apptrace.logcat.utils.LogcatEntry
import com.apptrace.logcat.utils.LogcatParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.atomic.AtomicLong

@Composable
fun LogcatScreen(
    palette: AppTracePalette,
    onIntent: (InspectorIntent) -> Unit,
) {
    val entries = remember { mutableStateListOf<LogcatEntry>() }
    val nextId = remember { AtomicLong(1L) }

    DisposableEffect(key1 = Unit) {
        val scope = CoroutineScope(context = SupervisorJob() + Dispatchers.IO)
        var process: java.lang.Process? = null
        scope.launch {
            runCatching {
                val pid = Process.myPid()
                val proc = ProcessBuilder(
                    "logcat",
                    "-v",
                    "time",
                    "-T",
                    "200",
                    "--pid=$pid",
                ).redirectErrorStream(true).start()
                process = proc
                BufferedReader(InputStreamReader(proc.inputStream)).use { reader ->
                    while (isActive) {
                        val line = reader.readLine() ?: break
                        val parsed = LogcatParser.parseLine(
                            id = nextId.getAndIncrement(),
                            line = line,
                        )
                        if (parsed != null) {
                            withContext(context = Dispatchers.Main) {
                                entries.add(index = 0, element = parsed)
                                if (entries.size > LogcatParser.MAX_LINES) {
                                    entries.removeAt(index = entries.lastIndex)
                                }
                            }
                        }
                    }
                }
            }
        }
        onDispose {
            scope.cancel()
            runCatching { process?.destroy() }
        }
    }

    LogcatContent(
        entries = entries,
        palette = palette,
        onClear = { entries.clear() },
        onIntent = onIntent,
    )
}

@Composable
fun LogcatContent(
    entries: List<LogcatEntry>,
    palette: AppTracePalette,
    onClear: () -> Unit,
    onIntent: (InspectorIntent) -> Unit,
) {
    var selectedLevel by remember { mutableStateOf(value = "ALL") }
    var searchVisible by remember { mutableStateOf(value = false) }
    var searchQuery by remember { mutableStateOf(value = "") }
    var expandedId by remember { mutableStateOf<Long?>(value = null) }
    var visibleCount by remember(key1 = selectedLevel, key2 = searchQuery) {
        mutableIntStateOf(value = AppTraceConstants.DEFAULT_PAGE_SIZE)
    }

    val latestId = entries.firstOrNull()?.id
    val filtered = remember(key1 = latestId, key2 = selectedLevel, key3 = searchQuery) {
        val q = searchQuery.trim()
        entries.filter { entry ->
            val levelOk = selectedLevel == "ALL" ||
                entry.level.equals(other = selectedLevel, ignoreCase = true) ||
                (selectedLevel == "E" && (entry.level == "A" || entry.level == "F"))
            val queryOk = q.isEmpty() ||
                entry.tag.containsIgnoreCase(other = q) ||
                entry.message.containsIgnoreCase(other = q)
            levelOk && queryOk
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(color = palette.surface),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .background(color = palette.surfaceContainerLow)
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                modifier = Modifier
                    .weight(weight = 1f)
                    .horizontalScroll(state = rememberScrollState()),
            ) {
                LogcatParser.LEVELS.forEach { level ->
                    val active = selectedLevel == level
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(shape = CircleShape)
                            .background(color = if (active) palette.primary else palette.surfaceContainer)
                            .clickable { selectedLevel = level }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = level,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (active) palette.onPrimary else palette.onSurfaceVariant,
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        searchVisible = !searchVisible
                        if (!searchVisible) searchQuery = ""
                    },
                    modifier = Modifier.size(size = 36.dp),
                ) {
                    Icon(
                        imageVector = if (searchVisible) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = "Search Logcat",
                        tint = palette.onSurfaceVariant,
                        modifier = Modifier.size(size = 18.dp),
                    )
                }
                TextButton(
                    onClick = onClear,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "Clear",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primary,
                    )
                }
            }
        }

        AnimatedVisibility(visible = searchVisible) {
            CommonSearchField(
                value = searchQuery,
                onValueChange = { query -> searchQuery = query },
                placeholder = "Filter by tag or message...",
                palette = palette,
                autoFocus = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }

        HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant)

        if (filtered.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(all = 24.dp),
            ) {
                CommonEmptyState(
                    icon = Icons.Rounded.Terminal,
                    title = "No Logcat Entries",
                    subtitle = "Logs printed by this app (Log.d / i / w / e) will appear here live.",
                    palette = palette,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else {
            val coroutineScope = rememberCoroutineScope()
            val scrolledDown by remember(key1 = listState) {
                derivedStateOf { listState.firstVisibleItemIndex > 2 }
            }
            val canJump by remember(key1 = listState, key2 = scrolledDown) {
                derivedStateOf { scrolledDown || listState.canScrollForward }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(bottom = 72.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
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

                if (canJump) {
                    SmallFloatingActionButton(
                        onClick = {
                            coroutineScope.launch {
                                val target = if (scrolledDown) {
                                    0
                                } else {
                                    pagedEntries.lastIndex.coerceAtLeast(minimumValue = 0)
                                }
                                listState.animateScrollToItem(index = target)
                            }
                        },
                        containerColor = palette.primary,
                        contentColor = palette.onPrimary,
                        shape = CircleShape,
                        modifier = Modifier
                            .align(alignment = Alignment.BottomEnd)
                            .padding(all = 16.dp),
                    ) {
                        Icon(
                            imageVector = if (scrolledDown) {
                                Icons.Rounded.KeyboardDoubleArrowUp
                            } else {
                                Icons.Rounded.KeyboardDoubleArrowDown
                            },
                            contentDescription = if (scrolledDown) "Jump to latest" else "Jump to bottom",
                            modifier = Modifier.size(size = 20.dp),
                        )
                    }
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
            onClear = {},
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
            onClear = {},
            onIntent = {},
        )
    }
}
