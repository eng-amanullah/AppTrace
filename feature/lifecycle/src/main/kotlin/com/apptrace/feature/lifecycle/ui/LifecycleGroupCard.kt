package com.apptrace.feature.lifecycle.ui

import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.common.CommonExpandableGroupCard
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.lifecycle.tracker.LifecycleEventEntry
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Expandable card grouping lifecycle transitions for the same Activity, Fragment,
 * or Compose screen when Lifecycle grouping is enabled in Settings.
 */
@Composable
internal fun LifecycleGroupCard(
    entries: List<LifecycleEventEntry>,
    isExpanded: Boolean,
    timeFormatter: SimpleDateFormat,
    palette: AppTracePalette,
    onToggleExpanded: () -> Unit,
    onEntryClick: (LifecycleEventEntry) -> Unit,
    onEntryCopy: (LifecycleEventEntry) -> Unit,
) {
    val latest = entries.first()
    val badge = when (latest.kind) {
        LifecycleEventEntry.KIND_FRAGMENT -> "FRG"
        LifecycleEventEntry.KIND_SCREEN -> "SCR"
        else -> "ACT"
    }
    CommonExpandableGroupCard(
        title = latest.activityName,
        badgeLabel = badge,
        subtitle = "Latest: ${latest.event} • ${timeFormatter.format(Date(latest.timestampMillis))}",
        countLabel = "×${entries.size}",
        isExpanded = isExpanded,
        palette = palette,
        onToggleExpanded = onToggleExpanded,
    ) {
        entries.forEachIndexed { index, entry ->
            LifecycleEventRow(
                entry = entry,
                formattedTime = timeFormatter.format(Date(entry.timestampMillis)),
                palette = palette,
                onClick = { onEntryClick(entry) },
                onCopy = { onEntryCopy(entry) },
            )
            if (index < entries.lastIndex) {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = palette.outlineVariant.copy(alpha = 0.5f),
                )
            }
        }
    }
}

@Preview(name = "LifecycleGroupCard — Collapsed Light", showBackground = true, widthDp = 390)
@Composable
private fun LifecycleGroupCardPreview() {
    val sample = listOf(
        LifecycleEventEntry(1L, "MainActivity", "com.apptrace.sample.MainActivity", "RESUMED", 1_700_000_002_000L),
        LifecycleEventEntry(2L, "MainActivity", "com.apptrace.sample.MainActivity", "STARTED", 1_700_000_001_500L),
    )
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        LifecycleGroupCard(
            entries = sample,
            isExpanded = false,
            timeFormatter = SimpleDateFormat("HH:mm:ss.SSS", Locale.US),
            palette = LocalAppTracePalette.current,
            onToggleExpanded = {},
            onEntryClick = {},
            onEntryCopy = {},
        )
    }
}
