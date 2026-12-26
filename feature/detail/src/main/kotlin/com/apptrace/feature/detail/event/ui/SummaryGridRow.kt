package com.apptrace.feature.detail.event.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Two-column label/value grid row used in Event Detail summary cards.
 */
@Composable
internal fun SummaryGridRow(
    label: String,
    value: String,
    palette: AppTracePalette,
    valueColor: Color = palette.onSurfaceVariant,
    valueBold: Boolean = false,
    useMonospace: Boolean = false,
    topPadding: Dp = 0.dp,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = topPadding),
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.onSurface,
            modifier = Modifier
                .width(width = 116.dp)
                .padding(end = 12.dp),
        )
        Text(
            text = value,
            fontSize = if (useMonospace) 12.sp else 14.sp,
            fontFamily = if (useMonospace) FontFamily.Monospace else FontFamily.Default,
            fontWeight = if (valueBold) FontWeight.SemiBold else FontWeight.Normal,
            color = valueColor,
            modifier = Modifier.weight(weight = 1f),
        )
    }
}

@Preview(name = "SummaryGridRow — Light", showBackground = true, widthDp = 360)
@Composable
private fun SummaryGridRowLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        SummaryGridRow(
            label = "Thread",
            value = "main (id=2)",
            palette = LocalAppTracePalette.current,
            useMonospace = true,
            valueBold = true,
        )
    }
}
