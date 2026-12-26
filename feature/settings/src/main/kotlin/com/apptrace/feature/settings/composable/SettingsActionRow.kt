package com.apptrace.feature.settings.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

@Composable
internal fun SettingsActionRow(
    title: String,
    subtitle: String,
    palette: AppTracePalette,
    trailing: @Composable () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Column(modifier = Modifier.weight(weight = 1f)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.onSurface,
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = palette.onSurfaceVariant,
            )
        }
        trailing()
    }
}

@Preview(name = "SettingsActionRow — Light", showBackground = true, widthDp = 390)
@Composable
private fun SettingsActionRowLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        val palette = LocalAppTracePalette.current
        SettingsActionRow(
            title = "Theme",
            subtitle = "Switch light or dark inspector UI",
            palette = palette,
            trailing = {
                SegmentedSelector(
                    options = listOf("L" to "Light", "D" to "Dark"),
                    selected = "L",
                    palette = palette,
                    onSelect = {},
                )
            },
        )
    }
}
