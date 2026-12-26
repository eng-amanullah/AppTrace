package com.apptrace.feature.detail.network.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Classic two-column label/value metadata row for the Overview tab.
 */
@Composable
internal fun ClassicOverviewRow(
    label: String,
    value: String,
    palette: AppTracePalette,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = label,
            color = palette.onSurfaceVariant,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(weight = 0.34f),
        )
        Text(
            text = value,
            color = palette.onSurface,
            fontSize = 14.sp,
            fontWeight = FontWeight.Normal,
            maxLines = 6,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(weight = 0.66f),
        )
    }
}

@Preview(name = "ClassicOverviewRow — Light", showBackground = true)
@Composable
private fun ClassicOverviewRowLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        ClassicOverviewRow(
            label = "Status",
            value = "200 OK",
            palette = LocalAppTracePalette.current,
        )
    }
}

@Preview(name = "ClassicOverviewRow — Dark", showBackground = true)
@Composable
private fun ClassicOverviewRowDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        ClassicOverviewRow(
            label = "Protocol",
            value = "HTTP/2",
            palette = LocalAppTracePalette.current,
        )
    }
}
