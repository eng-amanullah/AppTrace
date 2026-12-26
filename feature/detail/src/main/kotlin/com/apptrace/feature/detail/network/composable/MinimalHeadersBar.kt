package com.apptrace.feature.detail.network.composable

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
 * Title row for the HTTP headers section showing the header count and either
 * an expand/collapse chevron or a contextual status hint.
 */
@Composable
internal fun MinimalHeadersBar(
    label: String,
    headerCount: Int,
    collapsible: Boolean,
    expanded: Boolean,
    palette: AppTracePalette,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isEmptyHeaders = headerCount == 0
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .then(
                other = if (collapsible && !isEmptyHeaders) {
                    Modifier.clickable(onClick = onToggle)
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(
            text = if (collapsible) "$label Headers ($headerCount)" else "Headers ($headerCount)",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (collapsible && !isEmptyHeaders) palette.onSurface else palette.onSurfaceVariant,
        )
        if (collapsible && !isEmptyHeaders) {
            Icon(
                imageVector = if (expanded) {
                    Icons.Rounded.KeyboardArrowUp
                } else {
                    Icons.Rounded.KeyboardArrowDown
                },
                contentDescription = stringResource(
                    id = if (expanded) {
                        R.string.apptrace_payload_headers_tap_collapse
                    } else {
                        R.string.apptrace_payload_headers_tap_expand
                    },
                ),
                tint = palette.primary,
                modifier = Modifier.size(size = 20.dp),
            )
        } else {
            Text(
                text = when {
                    isEmptyHeaders && collapsible -> stringResource(id = R.string.apptrace_payload_headers_none_returned)
                    isEmptyHeaders -> stringResource(id = R.string.apptrace_payload_headers_none_attached)
                    else -> stringResource(id = R.string.apptrace_payload_headers_long_press_copy)
                },
                fontSize = 12.sp,
                color = palette.onSurfaceVariant,
            )
        }
    }
}

@Preview(name = "MinimalHeadersBar — Expanded Light", showBackground = true)
@Composable
private fun MinimalHeadersBarExpandedLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        MinimalHeadersBar(
            label = "Response",
            headerCount = 8,
            collapsible = true,
            expanded = true,
            palette = LocalAppTracePalette.current,
            onToggle = {},
        )
    }
}

@Preview(name = "MinimalHeadersBar — Collapsed Dark", showBackground = true)
@Composable
private fun MinimalHeadersBarCollapsedDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        MinimalHeadersBar(
            label = "Request",
            headerCount = 4,
            collapsible = true,
            expanded = false,
            palette = LocalAppTracePalette.current,
            onToggle = {},
        )
    }
}

@Preview(name = "MinimalHeadersBar — Empty Light", showBackground = true)
@Composable
private fun MinimalHeadersBarEmptyLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        MinimalHeadersBar(
            label = "Response",
            headerCount = 0,
            collapsible = true,
            expanded = true,
            palette = LocalAppTracePalette.current,
            onToggle = {},
        )
    }
}
