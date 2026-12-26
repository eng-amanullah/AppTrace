package com.apptrace.feature.recomposition.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.recomposition.tracker.RecompositionEntry
import com.apptrace.feature.recomposition.tracker.RecompositionStability
import java.util.Locale

@Composable
internal fun RecompositionRow(
    entry: RecompositionEntry,
    palette: AppTracePalette,
    onCopy: () -> Unit,
) {
    val badgeColor = when (entry.stability) {
        RecompositionStability.UNSTABLE -> palette.error
        RecompositionStability.WARM -> palette.warning
        RecompositionStability.STABLE -> palette.success
    }
    val rateStr = String.format(Locale.US, "%.1f/s", entry.ratePerSecond)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(space = 10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCopy)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 4.dp),
            modifier = Modifier.weight(weight = 1f),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
            ) {
                Text(
                    text = entry.name,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(weight = 1f, fill = false),
                )
                Text(
                    text = entry.stability.label,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = badgeColor,
                    modifier = Modifier
                        .background(
                            color = badgeColor.copy(alpha = 0.12f),
                            shape = CircleShape,
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
            val meta = buildString {
                if (entry.tag.isNotBlank()) {
                    append(entry.tag)
                    append(" • ")
                }
                append(rateStr)
                if (entry.avgIntervalMs > 0L) {
                    append(" • avg ")
                    append(entry.avgIntervalMs)
                    append(" ms")
                }
            }
            Text(
                text = meta,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = palette.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = "${entry.count}×",
            fontFamily = FontFamily.Monospace,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = badgeColor,
        )
    }
}

@Preview(name = "RecompositionRow — Light", showBackground = true, widthDp = 390)
@Composable
private fun RecompositionRowLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        RecompositionRow(
            entry = RecompositionEntry("ProductCard", "Home", 48, 1000L, 6000L, 106L, 9.4f, RecompositionStability.UNSTABLE),
            palette = LocalAppTracePalette.current,
            onCopy = {},
        )
    }
}
