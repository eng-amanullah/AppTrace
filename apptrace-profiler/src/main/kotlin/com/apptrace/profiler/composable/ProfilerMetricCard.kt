package com.apptrace.profiler.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

@Composable
fun ProfilerMetricCard(
    label: String,
    value: String,
    subtitle: String,
    valueColor: Color,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(size = 8.dp),
        color = palette.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = palette.outlineVariant.copy(alpha = 0.6f),
        ),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 4.dp),
            modifier = Modifier.padding(all = 12.dp),
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.onSurfaceVariant,
            )
            Text(
                text = value,
                fontFamily = FontFamily.Monospace,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = valueColor,
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = palette.onSurfaceVariant,
            )
        }
    }
}

@Preview(name = "ProfilerMetricCard — Light", showBackground = true, widthDp = 360)
@Composable
private fun ProfilerMetricCardLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        val palette = LocalAppTracePalette.current
        ProfilerMetricCard(
            label = "Frame Rate",
            value = "60 FPS",
            subtitle = "0 slow frames (>20 ms) this session",
            valueColor = palette.success,
            palette = palette,
            modifier = Modifier.padding(all = 12.dp),
        )
    }
}

@Preview(name = "ProfilerMetricCard — Dark", showBackground = true, widthDp = 360)
@Composable
private fun ProfilerMetricCardDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        val palette = LocalAppTracePalette.current
        ProfilerMetricCard(
            label = "JVM Heap Memory",
            value = "112 MB / 512 MB",
            subtitle = "Managed Kotlin/Java allocations",
            valueColor = palette.primary,
            palette = palette,
            modifier = Modifier.padding(all = 12.dp),
        )
    }
}
