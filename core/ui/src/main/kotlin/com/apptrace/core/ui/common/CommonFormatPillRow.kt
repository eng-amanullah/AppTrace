package com.apptrace.core.ui.common

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Shared horizontally scrollable pill selector row used for HTTP response format presets
 * (`JSON`, `Text`, `XML`, `HTML`, `Empty`) and similar compact choices.
 */
@Composable
fun <T> CommonFormatPillRow(
    items: List<T>,
    selected: T,
    labelOf: (T) -> String,
    palette: AppTracePalette,
    onSelect: (value: T) -> Unit,
    modifier: Modifier = Modifier,
) {
    DisableSelection {
        Row(
            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
            modifier = modifier
                .fillMaxWidth()
                .horizontalScroll(state = rememberScrollState()),
        ) {
            items.forEach { item ->
                val isSelected = item == selected
                Surface(
                    shape = CircleShape,
                    color = if (isSelected) palette.primary else palette.surfaceContainer,
                    modifier = Modifier
                        .clip(shape = CircleShape)
                        .clickable { onSelect(item) },
                ) {
                    Text(
                        text = labelOf(item),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isSelected) palette.onPrimary else palette.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@Preview(name = "CommonFormatPillRow — Light", showBackground = true, widthDp = 390)
@Composable
private fun CommonFormatPillRowLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        CommonFormatPillRow(
            items = listOf("JSON", "Text", "XML", "HTML", "Empty"),
            selected = "JSON",
            labelOf = { it },
            palette = LocalAppTracePalette.current,
            onSelect = {},
            modifier = Modifier.padding(all = 12.dp),
        )
    }
}

@Preview(name = "CommonFormatPillRow — Dark", showBackground = true, widthDp = 390)
@Composable
private fun CommonFormatPillRowDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        CommonFormatPillRow(
            items = listOf("JSON", "Text", "XML", "HTML", "Empty"),
            selected = "XML",
            labelOf = { it },
            palette = LocalAppTracePalette.current,
            onSelect = {},
            modifier = Modifier.padding(all = 12.dp),
        )
    }
}
