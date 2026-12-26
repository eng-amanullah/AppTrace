package com.apptrace.feature.detail.network.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Compact monospace text field used in the inline network Mock rule editor tab.
 */
@Composable
internal fun CompactMockInput(
    value: String,
    onValueChange: (value: String) -> Unit,
    placeholder: String,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
) {
    Surface(
        shape = RoundedCornerShape(size = 8.dp),
        color = palette.surface,
        border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
        modifier = if (singleLine) modifier.height(height = 36.dp) else modifier.heightIn(min = 36.dp),
    ) {
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = if (singleLine) 0.dp else 8.dp),
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    color = palette.onSurfaceVariant.copy(alpha = 0.6f),
                    maxLines = 1,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = singleLine,
                textStyle = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = palette.onSurface,
                ),
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                cursorBrush = SolidColor(value = palette.primary),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Preview(name = "CompactMockInput — Light", showBackground = true, widthDp = 320)
@Composable
private fun CompactMockInputLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        CompactMockInput(
            value = "200",
            onValueChange = {},
            placeholder = "Status code",
            palette = LocalAppTracePalette.current,
            modifier = Modifier
                .fillMaxWidth()
                .padding(all = 12.dp),
        )
    }
}

@Preview(name = "CompactMockInput — Placeholder Dark", showBackground = true, widthDp = 320)
@Composable
private fun CompactMockInputDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        CompactMockInput(
            value = "",
            onValueChange = {},
            placeholder = "Delay (ms)",
            palette = LocalAppTracePalette.current,
            modifier = Modifier
                .fillMaxWidth()
                .padding(all = 12.dp),
        )
    }
}
