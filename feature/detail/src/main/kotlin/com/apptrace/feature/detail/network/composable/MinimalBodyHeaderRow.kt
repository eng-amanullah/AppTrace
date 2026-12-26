package com.apptrace.feature.detail.network.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Summary row shown above a Request or Response payload body with byte size /
 * key count metadata, an optional selection hint, and a Copy All button.
 */
@Composable
internal fun MinimalBodyHeaderRow(
    summaryMeta: String,
    showSelectHint: Boolean,
    showCopyAction: Boolean,
    copyEnabled: Boolean,
    palette: AppTracePalette,
    onCopyAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        Column(modifier = Modifier.weight(weight = 1f)) {
            Text(
                text = summaryMeta,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.onSurface,
            )
            if (showSelectHint) {
                Text(
                    text = stringResource(id = R.string.apptrace_payload_select_hint),
                    fontSize = 12.sp,
                    color = palette.onSurfaceVariant,
                )
            }
        }

        if (showCopyAction) {
            TextButton(
                onClick = onCopyAll,
                enabled = copyEnabled,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(end = 4.dp)
                        .size(size = 16.dp),
                )
                Text(
                    text = stringResource(id = R.string.apptrace_payload_copy_all),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Preview(name = "MinimalBodyHeaderRow — Light", showBackground = true)
@Composable
private fun MinimalBodyHeaderRowLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        MinimalBodyHeaderRow(
            summaryMeta = "1.4 KB • 12 keys",
            showSelectHint = true,
            showCopyAction = true,
            copyEnabled = true,
            palette = LocalAppTracePalette.current,
            onCopyAll = {},
        )
    }
}

@Preview(name = "MinimalBodyHeaderRow — Parsing Dark", showBackground = true)
@Composable
private fun MinimalBodyHeaderRowDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        MinimalBodyHeaderRow(
            summaryMeta = "48.2 KB • Parsing…",
            showSelectHint = true,
            showCopyAction = true,
            copyEnabled = false,
            palette = LocalAppTracePalette.current,
            onCopyAll = {},
        )
    }
}
