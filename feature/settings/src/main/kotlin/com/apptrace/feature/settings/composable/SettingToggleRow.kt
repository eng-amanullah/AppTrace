package com.apptrace.feature.settings.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

@Composable
fun SettingToggleRow(
    title: String,
    checked: Boolean,
    palette: AppTracePalette,
    onCheckedChange: (checked: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text = title,
            fontSize = 13.sp,
            color = palette.onSurface,
            modifier = Modifier.weight(weight = 1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

@Preview(name = "SettingToggleRow — Light", showBackground = true, widthDp = 360)
@Composable
private fun SettingToggleRowLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        SettingToggleRow(
            title = "Compact feed density",
            checked = true,
            palette = LocalAppTracePalette.current,
            onCheckedChange = {},
            modifier = Modifier.padding(all = 12.dp),
        )
    }
}

@Preview(name = "SettingToggleRow — Dark", showBackground = true, widthDp = 360)
@Composable
private fun SettingToggleRowDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        SettingToggleRow(
            title = "Persistent notification",
            checked = false,
            palette = LocalAppTracePalette.current,
            onCheckedChange = {},
            modifier = Modifier.padding(all = 12.dp),
        )
    }
}
