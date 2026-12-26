package com.apptrace.logcat.composable

import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.common.CommonExpandableGroupCard
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.logcat.utils.LogcatEntry

/**
 * Expandable card grouping Logcat entries by tag when Logcat grouping is enabled in Settings.
 */
@Composable
internal fun LogcatGroupCard(
    tag: String,
    entries: List<LogcatEntry>,
    isExpanded: Boolean,
    expandedEntryId: Long?,
    palette: AppTracePalette,
    onToggleGroupExpanded: () -> Unit,
    onToggleEntryExpanded: (Long) -> Unit,
    onCopy: (LogcatEntry) -> Unit,
) {
    val latest = entries.first()
    val hasError = entries.any { it.level == "E" || it.level == "A" || it.level == "F" }
    val accentColor = if (hasError) palette.error else palette.primary
    CommonExpandableGroupCard(
        title = tag.ifBlank { "Logcat" },
        badgeLabel = latest.level,
        subtitle = latest.message,
        countLabel = "×${entries.size}",
        isExpanded = isExpanded,
        highlighted = hasError,
        accentColor = accentColor,
        palette = palette,
        onToggleExpanded = onToggleGroupExpanded,
    ) {
        entries.forEachIndexed { index, entry ->
            LogcatRow(
                entry = entry,
                expanded = entry.id == expandedEntryId,
                palette = palette,
                onToggleExpand = { onToggleEntryExpanded(entry.id) },
                onCopy = { onCopy(entry) },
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

@Preview(name = "LogcatGroupCard — Collapsed Light", showBackground = true, widthDp = 390)
@Composable
private fun LogcatGroupCardPreview() {
    val sample = listOf(
        LogcatEntry(1L, "12:00:01.100", "E", "NetworkClient", "Timeout after 10s", "E/NetworkClient: Timeout after 10s"),
        LogcatEntry(2L, "12:00:00.900", "D", "NetworkClient", "GET /v1/users", "D/NetworkClient: GET /v1/users"),
    )
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        LogcatGroupCard(
            tag = "NetworkClient",
            entries = sample,
            isExpanded = false,
            expandedEntryId = null,
            palette = LocalAppTracePalette.current,
            onToggleGroupExpanded = {},
            onToggleEntryExpanded = {},
            onCopy = {},
        )
    }
}
