package com.apptrace.feature.settings.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonCard
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

@Composable
fun SettingsCard(
    title: String,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    CommonCard(
        title = title,
        palette = palette,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(all = 12.dp),
            verticalArrangement = Arrangement.spacedBy(space = 10.dp)
        ) {
            content()
        }
    }
}

@Preview(name = "SettingsCard — Light", showBackground = true, widthDp = 360)
@Composable
private fun SettingsCardLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        SettingsCard(
            title = stringResource(id = R.string.apptrace_settings_preferences),
            palette = LocalAppTracePalette.current,
            modifier = Modifier.padding(all = 12.dp),
        ) {
            Text(text = stringResource(id = R.string.apptrace_sample_preference_content))
        }
    }
}

@Preview(name = "SettingsCard — Dark", showBackground = true, widthDp = 360)
@Composable
private fun SettingsCardDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        SettingsCard(
            title = stringResource(id = R.string.apptrace_settings_preferences),
            palette = LocalAppTracePalette.current,
            modifier = Modifier.padding(all = 12.dp),
        ) {
            Text(text = stringResource(id = R.string.apptrace_sample_preference_content))
        }
    }
}
