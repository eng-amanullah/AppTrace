package com.apptrace.feature.detail.network.composable

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.extensions.containsIgnoreCase
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonScrollJumpControls
import com.apptrace.core.ui.common.verticalScrollScrollbar
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Collapsible, scrollable HTTP headers section used by Request and Response payload tabs.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MinimalHeadersSection(
    label: String,
    headers: Map<String, String>,
    searchQuery: String,
    collapsible: Boolean,
    defaultExpanded: Boolean,
    palette: AppTracePalette,
    onCopySingle: (String, String) -> Unit,
    maxExpandedHeight: Dp? = null,
) {
    var expanded by remember(key1 = label, key2 = defaultExpanded) {
        mutableStateOf(value = defaultExpanded)
    }
    val expandedKeys = remember(key1 = label) {
        mutableStateMapOf<String, Boolean>()
    }
    val filtered = remember(key1 = headers, key2 = searchQuery) {
        if (searchQuery.isBlank()) headers.entries.toList()
        else headers.entries.filter {
            it.key.containsIgnoreCase(other = searchQuery) ||
                it.value.containsIgnoreCase(other = searchQuery)
        }
    }

    val isEmptyHeaders = headers.isEmpty()

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    other = if (collapsible && !isEmptyHeaders) {
                        Modifier.clickable { expanded = !expanded }
                    } else {
                        Modifier
                    },
                )
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Text(
                text = if (collapsible) "$label Headers (${headers.size})" else "Headers (${headers.size})",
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

        HorizontalDivider(
            thickness = 1.dp,
            color = palette.outlineVariant.copy(alpha = 0.6f),
        )

        if (isEmptyHeaders) {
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
        } else {
            AnimatedVisibility(visible = expanded) {
                if (filtered.isEmpty()) {
                    Text(
                        text = stringResource(id = R.string.apptrace_payload_no_matching_headers),
                        fontSize = 12.sp,
                        color = palette.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    )
                } else {
                    val headerScrollState = rememberScrollState()
                    val listModifier = if (maxExpandedHeight != null) {
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = maxExpandedHeight)
                            .verticalScrollScrollbar(
                                state = headerScrollState,
                                color = palette.primary,
                            )
                            .verticalScroll(state = headerScrollState)
                    } else {
                        Modifier.fillMaxWidth()
                    }
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = listModifier) {
                            filtered.forEachIndexed { idx, (k, v) ->
                                if (idx > 0) {
                                    HorizontalDivider(
                                        thickness = 1.dp,
                                        color = palette.outlineVariant.copy(alpha = 0.4f),
                                    )
                                }
                                val isLong = v.length > 48
                                val isRowExpanded = expandedKeys[k] == true
                                if (isLong) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .combinedClickable(
                                                onClick = { expandedKeys[k] = !isRowExpanded },
                                                onLongClick = { onCopySingle(k, v) },
                                            )
                                            .padding(horizontal = 16.dp, vertical = 8.dp),
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text(
                                                text = k,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = palette.onSurface,
                                            )
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = "${v.length} chars",
                                                    fontSize = 12.sp,
                                                    fontFamily = FontFamily.Monospace,
                                                    color = palette.onSurfaceVariant,
                                                )
                                                Text(
                                                    text = if (isRowExpanded) "Collapse" else "Show full",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = palette.primary,
                                                )
                                            }
                                        }
                                        Text(
                                            text = v,
                                            fontSize = 12.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = palette.onSurfaceVariant,
                                            maxLines = if (isRowExpanded) Int.MAX_VALUE else 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                } else {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .combinedClickable(
                                                onClick = {},
                                                onLongClick = { onCopySingle(k, v) },
                                            )
                                            .padding(horizontal = 16.dp, vertical = 8.dp),
                                    ) {
                                        Text(
                                            text = k,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.onSurface,
                                            modifier = Modifier.padding(end = 12.dp),
                                        )
                                        Text(
                                            text = v,
                                            fontSize = 12.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = palette.onSurfaceVariant,
                                            textAlign = TextAlign.End,
                                            modifier = Modifier.weight(weight = 1f),
                                        )
                                    }
                                }
                            }
                        }
                        if (maxExpandedHeight != null) {
                            CommonScrollJumpControls(
                                scrollState = headerScrollState,
                                palette = palette,
                                modifier = Modifier
                                    .align(alignment = Alignment.CenterEnd)
                                    .padding(end = 10.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "MinimalHeadersSection — Expanded Light", showBackground = true)
@Composable
private fun MinimalHeadersSectionLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        MinimalHeadersSection(
            label = "Response",
            headers = mapOf(
                "Content-Type" to "application/json; charset=UTF-8",
                "Cache-Control" to "public, max-age=60",
            ),
            searchQuery = "",
            collapsible = true,
            defaultExpanded = true,
            palette = LocalAppTracePalette.current,
            onCopySingle = { _, _ -> },
        )
    }
}

@Preview(name = "MinimalHeadersSection — Collapsed Dark", showBackground = true)
@Composable
private fun MinimalHeadersSectionDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        MinimalHeadersSection(
            label = "Request",
            headers = mapOf("Accept" to "application/json"),
            searchQuery = "",
            collapsible = true,
            defaultExpanded = false,
            palette = LocalAppTracePalette.current,
            onCopySingle = { _, _ -> },
        )
    }
}
