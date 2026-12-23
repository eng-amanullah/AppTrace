package com.apptrace.feature.detail.network.composable

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

@Composable
fun InfoRow(
    label: String,
    value: String,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
    onCopy: (() -> Unit)? = null,
) {
    Row(
        verticalAlignment = Alignment.Top,
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = 12.dp,
                vertical = 8.dp,
            ),
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.onSurfaceVariant,
            modifier = Modifier.weight(weight = 0.36f),
        )

        Text(
            text = value,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            color = palette.onSurface,
            modifier = Modifier
                .padding(start = 8.dp)
                .weight(weight = 0.64f),
        )

        if (onCopy != null) {
            IconButton(
                onClick = onCopy,
                modifier = Modifier
                    .padding(start = 4.dp)
                    .size(size = 24.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = stringResource(id = R.string.apptrace_action_copy_label, label),
                    tint = palette.primary,
                    modifier = Modifier.size(size = 14.dp),
                )
            }
        }
    }
}

@Preview(name = "InfoRow — Light", showBackground = true, widthDp = 360)
@Composable
private fun InfoRowLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        InfoRow(
            label = "URL",
            value = "https://api.example.com/v1/products/42",
            palette = LocalAppTracePalette.current,
            onCopy = {},
        )
    }
}

@Preview(name = "InfoRow — Dark", showBackground = true, widthDp = 360)
@Composable
private fun InfoRowDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        InfoRow(
            label = "Status",
            value = "200 OK",
            palette = LocalAppTracePalette.current
        )
    }
}
