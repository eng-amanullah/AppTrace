package com.apptrace.leaks.ui

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonEmptyState
import com.apptrace.core.ui.common.CommonScrollJumpBox
import com.apptrace.core.ui.common.CommonSummaryBar
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.ui.LocalAppTraceSettings
import com.apptrace.leaks.composable.LeakGroupCard
import com.apptrace.leaks.composable.LeakReportRow
import com.apptrace.leaks.utils.LeakReport
import com.apptrace.leaks.utils.LeakWatcher

@Composable
fun LeaksScreen(
    palette: AppTracePalette,
    onIntent: (intent: InspectorIntent) -> Unit,
) {
    val context = LocalContext.current
    LaunchedEffect(key1 = context) {
        (context.applicationContext as? Application)?.let { app ->
            LeakWatcher.install(application = app)
        }
    }
    val leaks by LeakWatcher.leaks.collectAsState()
    val watchingCount by LeakWatcher.watchingCount.collectAsState()

    LeaksContent(
        leaks = leaks,
        watchingCount = watchingCount,
        palette = palette,
        onCheckNow = { LeakWatcher.checkNow() },
        onClear = { LeakWatcher.clear() },
        onIntent = onIntent,
    )
}

@Composable
fun LeaksContent(
    leaks: List<LeakReport>,
    watchingCount: Int,
    palette: AppTracePalette,
    onCheckNow: () -> Unit,
    onClear: () -> Unit,
    onIntent: (intent: InspectorIntent) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(color = palette.surface),
    ) {
        CommonSummaryBar(
            title = "Watching $watchingCount · ${leaks.size} leaks",
            titleColor = if (leaks.isNotEmpty()) palette.error else palette.onSurfaceVariant,
            palette = palette,
            trailing = {
                TextButton(
                    onClick = onCheckNow,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "Check Now",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primary,
                    )
                }
                if (leaks.isNotEmpty()) {
                    TextButton(
                        onClick = onClear,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = "Clear",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.onSurfaceVariant,
                        )
                    }
                }
            },
        )
        HorizontalDivider(
            thickness = 1.dp,
            color = palette.outlineVariant.copy(alpha = 0.6f),
        )

        if (leaks.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(all = 24.dp),
            ) {
                CommonEmptyState(
                    icon = Icons.Rounded.BugReport,
                    title = stringResource(id = R.string.apptrace_leaks_empty_title),
                    subtitle = stringResource(id = R.string.apptrace_leaks_empty_subtitle),
                    palette = palette,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else {
            val listState = rememberLazyListState()
            val groupEnabled = LocalAppTraceSettings.current.groupLeaksItemsEnabled
            val expandedGroups = remember { mutableStateMapOf<String, Boolean>() }
            val groupedLeaks = remember(key1 = leaks, key2 = groupEnabled) {
                if (groupEnabled) leaks.groupBy { it.className }.entries.toList() else emptyList()
            }
            CommonScrollJumpBox(listState = listState, palette = palette) {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(all = 0.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    if (groupEnabled) {
                        items(
                            items = groupedLeaks,
                            key = { it.key },
                        ) { (className, reports) ->
                            if (reports.size > 1) {
                                val isExpanded = expandedGroups[className] ?: false
                                LeakGroupCard(
                                    reports = reports,
                                    isExpanded = isExpanded,
                                    palette = palette,
                                    onToggleExpanded = { expandedGroups[className] = !isExpanded },
                                    onCopy = { report ->
                                        val summary = buildString {
                                            appendLine("Memory Leak Detected")
                                            appendLine("Class: ${report.className}")
                                            appendLine("Reason: ${report.reason}")
                                            appendLine("Retained: ${report.retainedMillis} ms")
                                            appendLine("Heap: ${report.heapUsedMb} MB")
                                        }
                                        onIntent(
                                            InspectorIntent.CopyText(
                                                label = "Leak Report",
                                                text = summary,
                                            ),
                                        )
                                    },
                                )
                            } else {
                                val report = reports.first()
                                LeakReportRow(
                                    report = report,
                                    palette = palette,
                                    onCopy = {
                                        val summary = buildString {
                                            appendLine("Memory Leak Detected")
                                            appendLine("Class: ${report.className}")
                                            appendLine("Reason: ${report.reason}")
                                            appendLine("Retained: ${report.retainedMillis} ms")
                                            appendLine("Heap: ${report.heapUsedMb} MB")
                                        }
                                        onIntent(
                                            InspectorIntent.CopyText(
                                                label = "Leak Report",
                                                text = summary,
                                            ),
                                        )
                                    },
                                )
                            }
                        }
                    } else {
                        items(
                            items = leaks,
                            key = { report -> report.id },
                        ) { report ->
                            LeakReportRow(
                                report = report,
                                palette = palette,
                                onCopy = {
                                    val summary = buildString {
                                        appendLine("Memory Leak Detected")
                                        appendLine("Class: ${report.className}")
                                        appendLine("Reason: ${report.reason}")
                                        appendLine("Retained: ${report.retainedMillis} ms")
                                        appendLine("Heap: ${report.heapUsedMb} MB")
                                    }
                                    onIntent(
                                        InspectorIntent.CopyText(
                                            label = "Leak Report",
                                            text = summary,
                                        ),
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

private val previewLeaks = listOf(
    LeakReport(
        id = 1L,
        className = "com.example.app.ui.CheckoutActivity",
        reason = "Activity destroyed",
        retainedMillis = 6_420L,
        detectedAtMillis = 1_797_901_700_000L,
        heapUsedMb = 148L,
    ),
)

@Preview(name = "LeaksContent — Light", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun LeaksContentLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        LeaksContent(
            leaks = previewLeaks,
            watchingCount = 2,
            palette = LocalAppTracePalette.current,
            onCheckNow = {},
            onClear = {},
            onIntent = {},
        )
    }
}

@Preview(name = "LeaksContent — Empty Dark", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun LeaksContentDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        LeaksContent(
            leaks = emptyList(),
            watchingCount = 1,
            palette = LocalAppTracePalette.current,
            onCheckNow = {},
            onClear = {},
            onIntent = {},
        )
    }
}
