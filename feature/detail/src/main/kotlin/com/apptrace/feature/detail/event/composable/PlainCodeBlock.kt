package com.apptrace.feature.detail.event.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

@Composable
fun PlainCodeBlock(
    text: String,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(size = 8.dp),
        color = palette.surfaceContainerLow,
        border = BorderStroke(width = 1.dp, color = palette.outlineVariant.copy(alpha = 0.6f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        SelectionContainer {
            Text(
                text = text,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                lineHeight = 16.sp,
                color = palette.onSurface,
                modifier = Modifier.padding(all = 12.dp),
            )
        }
    }
}

@Preview(name = "PlainCodeBlock — Light", showBackground = true, widthDp = 360)
@Composable
private fun PlainCodeBlockLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        PlainCodeBlock(
            text = "java.lang.IllegalStateException: State invalid\n\tat MainActivity.onCreate(MainActivity.kt:42)",
            palette = LocalAppTracePalette.current,
            modifier = Modifier.padding(all = 12.dp),
        )
    }
}

@Preview(name = "PlainCodeBlock — Dark", showBackground = true, widthDp = 360)
@Composable
private fun PlainCodeBlockDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        PlainCodeBlock(
            text = "curl -X GET 'https://api.example.com/v1/products/42'",
            palette = LocalAppTracePalette.current,
            modifier = Modifier.padding(all = 12.dp),
        )
    }
}
