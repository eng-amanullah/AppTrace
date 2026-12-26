package com.apptrace.feature.tools.ui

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Reusable bordered card wrapper for Device Tools sections.
 */
@Composable
internal fun ToolsSectionCard(
    title: String,
    palette: AppTracePalette,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(size = 12.dp),
        color = palette.surfaceContainerLow,
        border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 8.dp),
            modifier = Modifier.padding(all = 14.dp),
        ) {
            Text(
                text = title,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = palette.onSurfaceVariant,
                letterSpacing = 0.6.sp,
            )
            content()
        }
    }
}

@Preview(name = "ToolsSectionCard — Light", showBackground = true)
@Composable
private fun ToolsSectionCardLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        val palette = LocalAppTracePalette.current
        ToolsSectionCard(title = "SAMPLE SECTION", palette = palette) {
            Text(text = "Section content preview", fontSize = 12.sp, color = palette.onSurface)
        }
    }
}

@Preview(name = "ToolsSectionCard — Dark", showBackground = true)
@Composable
private fun ToolsSectionCardDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        val palette = LocalAppTracePalette.current
        ToolsSectionCard(title = "SAMPLE SECTION", palette = palette) {
            Text(text = "Section content preview", fontSize = 12.sp, color = palette.onSurface)
        }
    }
}
