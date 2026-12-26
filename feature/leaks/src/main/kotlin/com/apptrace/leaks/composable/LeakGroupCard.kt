package com.apptrace.leaks.composable

import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.common.CommonExpandableGroupCard
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.leaks.utils.LeakReport

/**
 * Expandable card grouping memory leak reports for the same retained class name
 * when Memory Leaks grouping is enabled in Settings.
 */
@Composable
internal fun LeakGroupCard(
    reports: List<LeakReport>,
    isExpanded: Boolean,
    palette: AppTracePalette,
    onToggleExpanded: () -> Unit,
    onCopy: (LeakReport) -> Unit,
) {
    val latest = reports.first()
    val simpleName = latest.className.substringAfterLast(delimiter = '.')
    CommonExpandableGroupCard(
        title = simpleName,
        badgeLabel = "LEAK",
        subtitle = "${latest.reason} • ${latest.heapUsedMb} MB",
        countLabel = "×${reports.size}",
        isExpanded = isExpanded,
        highlighted = true,
        accentColor = palette.error,
        palette = palette,
        onToggleExpanded = onToggleExpanded,
    ) {
        reports.forEachIndexed { index, report ->
            LeakReportRow(
                report = report,
                palette = palette,
                onCopy = { onCopy(report) },
            )
            if (index < reports.lastIndex) {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = palette.outlineVariant.copy(alpha = 0.5f),
                )
            }
        }
    }
}

@Preview(name = "LeakGroupCard — Collapsed Light", showBackground = true, widthDp = 390)
@Composable
private fun LeakGroupCardPreview() {
    val sample = listOf(
        LeakReport(1L, "com.example.app.CheckoutActivity", "Activity destroyed", 6_420L, 1_797_901_700_000L, 148L),
        LeakReport(2L, "com.example.app.CheckoutActivity", "Activity destroyed", 5_100L, 1_797_901_600_000L, 142L),
    )
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        LeakGroupCard(
            reports = sample,
            isExpanded = false,
            palette = LocalAppTracePalette.current,
            onToggleExpanded = {},
            onCopy = {},
        )
    }
}
