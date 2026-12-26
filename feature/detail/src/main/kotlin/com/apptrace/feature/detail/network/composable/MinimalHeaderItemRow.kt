package com.apptrace.feature.detail.network.composable

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Single HTTP header row. Short values render inline; long values (> 48 chars)
 * show a 2-line preview with character count and an expand/collapse chevron only
 * when the text actually overflows or is already expanded.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MinimalHeaderItemRow(
    name: String,
    value: String,
    isExpanded: Boolean,
    palette: AppTracePalette,
    onToggleExpanded: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isLong = value.length > 48
    var isOverflowing by remember(key1 = name, key2 = value) {
        mutableStateOf(value = false)
    }
    val canToggle = isExpanded || isOverflowing

    if (isLong) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 4.dp),
            modifier = modifier
                .fillMaxWidth()
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = {
                            if (canToggle) {
                                onToggleExpanded()
                            }
                        },
                        onLongClick = onLongClick,
                    )
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(
                    text = name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.onSurface,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${value.length} chars",
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        color = palette.onSurfaceVariant,
                    )
                    if (canToggle) {
                        Icon(
                            imageVector = if (isExpanded) {
                                Icons.Rounded.KeyboardArrowUp
                            } else {
                                Icons.Rounded.KeyboardArrowDown
                            },
                            contentDescription = stringResource(
                                id = if (isExpanded) {
                                    R.string.apptrace_payload_headers_tap_collapse
                                } else {
                                    R.string.apptrace_payload_headers_tap_expand
                                },
                            ),
                            tint = palette.primary,
                            modifier = Modifier.size(size = 20.dp),
                        )
                    }
                }
            }
            Text(
                modifier = Modifier
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        bottom = 8.dp
                    ),
                text = value,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                color = palette.onSurfaceVariant,
                maxLines = if (isExpanded) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { result ->
                    if (!isExpanded) {
                        isOverflowing = result.hasVisualOverflow
                    }
                },
            )
        }
    } else {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
            modifier = modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = {},
                    onLongClick = onLongClick,
                )
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Text(
                text = name,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.onSurface,
                modifier = Modifier.padding(end = 12.dp),
            )
            Text(
                text = value,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                color = palette.onSurfaceVariant,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(weight = 1f),
            )
        }
    }
}

@Preview(name = "MinimalHeaderItemRow — Compact Light", showBackground = true)
@Composable
private fun MinimalHeaderItemRowCompactLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        MinimalHeaderItemRow(
            name = "Content-Type",
            value = "application/json; charset=UTF-8",
            isExpanded = false,
            palette = LocalAppTracePalette.current,
            onToggleExpanded = {},
            onLongClick = {},
        )
    }
}

@Preview(name = "MinimalHeaderItemRow — Long Collapsed Light", showBackground = true, widthDp = 360)
@Composable
private fun MinimalHeaderItemRowLongCollapsedLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        MinimalHeaderItemRow(
            name = "Authorization",
            value = "Bearer eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9.very-long-sample-token-value-1234567890-abcdefghijklmnopqrstuvwxyz-9876543210",
            isExpanded = false,
            palette = LocalAppTracePalette.current,
            onToggleExpanded = {},
            onLongClick = {},
        )
    }
}

@Preview(name = "MinimalHeaderItemRow — Long Expanded Dark", showBackground = true, widthDp = 360)
@Composable
private fun MinimalHeaderItemRowLongExpandedDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        MinimalHeaderItemRow(
            name = "Authorization",
            value = "Bearer eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9.very-long-sample-token-value-1234567890-abcdefghijklmnopqrstuvwxyz-9876543210",
            isExpanded = true,
            palette = LocalAppTracePalette.current,
            onToggleExpanded = {},
            onLongClick = {},
        )
    }
}
