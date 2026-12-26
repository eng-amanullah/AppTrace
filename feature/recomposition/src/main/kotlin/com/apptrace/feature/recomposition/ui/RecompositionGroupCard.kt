package com.apptrace.feature.recomposition.ui

import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.common.CommonExpandableGroupCard
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.recomposition.tracker.RecompositionEntry
import com.apptrace.feature.recomposition.tracker.RecompositionStability
import java.util.Locale

/**
 * Expandable card grouping Compose recomposition entries under the same screen/file `tag`
 * when Compose Recomposition grouping is enabled in Settings.
 */
@Composable
internal fun RecompositionGroupCard(
    groupTitle: String,
    entries: List<RecompositionEntry>,
    isExpanded: Boolean,
    palette: AppTracePalette,
    onToggleExpanded: () -> Unit,
    onCopy: (RecompositionEntry) -> Unit,
) {
    val totalRecomps = entries.sumOf { it.count }
    val hasUnstable = entries.any { it.stability == RecompositionStability.UNSTABLE }
    val accentColor = if (hasUnstable) palette.error else palette.primary
    CommonExpandableGroupCard(
        title = groupTitle,
        badgeLabel = "${entries.size}",
        subtitle = "Total recompositions: ${totalRecomps}x",
        countLabel = "${totalRecomps}x",
        isExpanded = isExpanded,
        highlighted = hasUnstable,
        accentColor = accentColor,
        palette = palette,
        onToggleExpanded = onToggleExpanded,
    ) {
        entries.forEachIndexed { index, entry ->
            RecompositionRow(
                entry = entry,
                palette = palette,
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

@Preview(name = "RecompositionGroupCard — Collapsed Light", showBackground = true, widthDp = 390)
@Composable
private fun RecompositionGroupCardPreview() {
    val sample = listOf(
        RecompositionEntry("ProductCard", "HomeScreen", 48, 1000L, 6000L, 106L, 9.4f, RecompositionStability.UNSTABLE),
        RecompositionEntry("CartBadge", "HomeScreen", 12, 1000L, 7000L, 545L, 1.8f, RecompositionStability.WARM),
    )
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        RecompositionGroupCard(
            groupTitle = "HomeScreen",
            entries = sample,
            isExpanded = false,
            palette = LocalAppTracePalette.current,
            onToggleExpanded = {},
            onCopy = {},
        )
    }
}
