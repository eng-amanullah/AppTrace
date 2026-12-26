package com.apptrace.feature.settings.composable

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

@Composable
internal fun ChoiceChipButton(
    label: String,
    active: Boolean,
    palette: AppTracePalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    useMonospace: Boolean = false,
) {
    val shape = RoundedCornerShape(size = 8.dp)
    DisableSelection {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .clip(shape = shape)
                .background(color = if (active) palette.primary else palette.surface)
                .border(
                    width = 1.dp,
                    color = if (active) palette.primary else palette.outlineVariant,
                    shape = shape,
                )
                .clickable { onClick() }
                .padding(vertical = 6.dp, horizontal = 4.dp),
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontFamily = if (useMonospace) FontFamily.Monospace else FontFamily.Default,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                color = if (active) palette.onPrimary else palette.onSurfaceVariant,
            )
        }
    }
}

@Preview(name = "ChoiceChipButton — Light", showBackground = true)
@Composable
private fun ChoiceChipButtonLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        val palette = LocalAppTracePalette.current
        Row(
            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
            modifier = Modifier.padding(all = 8.dp),
        ) {
            ChoiceChipButton(
                label = "30s",
                active = true,
                palette = palette,
                useMonospace = true,
                onClick = {},
            )
            ChoiceChipButton(
                label = "2m",
                active = false,
                palette = palette,
                useMonospace = true,
                onClick = {},
            )
        }
    }
}
