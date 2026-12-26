package com.apptrace.feature.detail.network.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Empty state row shown when a request or response has no HTTP headers,
 * followed by a symmetric bottom divider separating it from the body section.
 */
@Composable
internal fun MinimalHeadersEmptyState(
    collapsible: Boolean,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = palette.onSurfaceVariant,
                modifier = Modifier.size(size = 18.dp),
            )
            Text(
                text = stringResource(
                    id = if (collapsible) {
                        R.string.apptrace_payload_no_response_headers
                    } else {
                        R.string.apptrace_payload_no_request_headers
                    },
                ),
                fontSize = 12.sp,
                color = palette.onSurfaceVariant,
            )
        }
        HorizontalDivider(
            thickness = 1.dp,
            color = palette.outlineVariant.copy(alpha = 0.6f),
        )
    }
}

@Preview(name = "MinimalHeadersEmptyState — Response Light", showBackground = true)
@Composable
private fun MinimalHeadersEmptyStateLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        MinimalHeadersEmptyState(
            collapsible = true,
            palette = LocalAppTracePalette.current,
        )
    }
}

@Preview(name = "MinimalHeadersEmptyState — Request Dark", showBackground = true)
@Composable
private fun MinimalHeadersEmptyStateDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        MinimalHeadersEmptyState(
            collapsible = false,
            palette = LocalAppTracePalette.current,
        )
    }
}
