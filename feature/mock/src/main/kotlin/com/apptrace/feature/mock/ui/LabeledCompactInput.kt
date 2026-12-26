package com.apptrace.feature.mock.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

@Composable
internal fun LabeledCompactInput(
    label: String,
    value: String,
    onValueChange: (value: String) -> Unit,
    placeholder: String,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(space = 4.dp),
        modifier = modifier,
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.onSurfaceVariant,
        )
        CompactEditorInput(
            value = value,
            onValueChange = onValueChange,
            placeholder = placeholder,
            palette = palette,
            keyboardType = keyboardType,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Preview(name = "LabeledCompactInput — Light", showBackground = true, widthDp = 320)
@Composable
private fun LabeledCompactInputLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        LabeledCompactInput(
            label = "Status Code",
            value = "200",
            onValueChange = {},
            placeholder = "200",
            palette = LocalAppTracePalette.current,
            keyboardType = KeyboardType.Number,
            modifier = Modifier.padding(all = 12.dp),
        )
    }
}
