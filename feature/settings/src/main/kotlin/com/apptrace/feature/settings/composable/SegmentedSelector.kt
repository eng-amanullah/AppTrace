package com.apptrace.feature.settings.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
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

@Composable
internal fun <T> SegmentedSelector(
    options: List<Pair<T, String>>,
    selected: T,
    palette: AppTracePalette,
    onSelect: (value: T) -> Unit,
) {
    val shape = RoundedCornerShape(size = 8.dp)
    DisableSelection {
        Surface(
            shape = shape,
            color = palette.surface,
            border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
        ) {
            Row(modifier = Modifier.clip(shape = shape)) {
                options.forEach { (value, label) ->
                    val active = value == selected
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .background(color = if (active) palette.primary else palette.surface)
                            .clickable { onSelect(value) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (active) palette.onPrimary else palette.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "SegmentedSelector — Light", showBackground = true)
@Composable
private fun SegmentedSelectorLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        SegmentedSelector(
            options = listOf("L" to "Light", "D" to "Dark"),
            selected = "L",
            palette = LocalAppTracePalette.current,
            onSelect = {},
        )
    }
}
