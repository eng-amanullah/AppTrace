package com.apptrace.feature.detail.network.composable

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
 * Single label/value metadata row for the Overview tab with optional long-press copy.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun StitchOverviewRow(
    label: String,
    value: String,
    palette: AppTracePalette,
    onLongClick: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.Start,
    ) {
        Text(
            text = label,
            color = palette.onSurface,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.width(width = 116.dp),
        )
        Text(
            text = value,
            color = palette.onSurfaceVariant,
            fontSize = 14.sp,
            modifier = Modifier
                .weight(weight = 1f)
                .then(
                    if (onLongClick != null) {
                        Modifier.combinedClickable(
                            onClick = {},
                            onLongClick = onLongClick,
                        )
                    } else {
                        Modifier
                    },
                ),
        )
    }
}

@Preview(name = "StitchOverviewRow — Light", showBackground = true)
@Composable
private fun StitchOverviewRowLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        StitchOverviewRow(
            label = "URL",
            value = "https://api.example.com/v1/catalog/items",
            palette = LocalAppTracePalette.current,
            onLongClick = {},
        )
    }
}

@Preview(name = "StitchOverviewRow — Dark", showBackground = true)
@Composable
private fun StitchOverviewRowDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        StitchOverviewRow(
            label = "Duration",
            value = "142 ms",
            palette = LocalAppTracePalette.current,
        )
    }
}
