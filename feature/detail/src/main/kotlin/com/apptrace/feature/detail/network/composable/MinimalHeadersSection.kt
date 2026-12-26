package com.apptrace.feature.detail.network.composable

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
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
@Composable
internal fun MinimalHeadersSection(
    label: String,
    headers: Map<String, String>,
    searchQuery: String,
    collapsible: Boolean,
    defaultExpanded: Boolean,
    palette: AppTracePalette,
    onCopySingle: (key: String, value: String) -> Unit,
    maxExpandedHeight: Dp? = null,
    expandedOverride: Boolean? = null,
    onToggleExpanded: (() -> Unit)? = null,
) {
    var localExpanded by remember(key1 = label, key2 = defaultExpanded) {
        mutableStateOf(value = defaultExpanded)
    }
    val expanded = expandedOverride ?: localExpanded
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

    Column(modifier = Modifier.fillMaxWidth()) {
        MinimalHeadersBar(
            label = label,
            headerCount = headers.size,
            collapsible = collapsible,
            expanded = expanded,
            palette = palette,
            onToggle = {
                if (onToggleExpanded != null) {
                    onToggleExpanded()
                } else {
                    localExpanded = !localExpanded
                }
            },
        )

        HorizontalDivider(
            thickness = 1.dp,
            color = palette.outlineVariant.copy(alpha = 0.6f),
        )

        if (headers.isEmpty()) {
            MinimalHeadersEmptyState(
                collapsible = collapsible,
                palette = palette,
            )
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
                                val isRowExpanded = expandedKeys[k] == true
                                MinimalHeaderItemRow(
                                    name = k,
                                    value = v,
                                    isExpanded = isRowExpanded,
                                    palette = palette,
                                    onToggleExpanded = { expandedKeys[k] = !isRowExpanded },
                                    onLongClick = { onCopySingle(k, v) },
                                )
                            }
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = palette.outlineVariant.copy(alpha = 0.6f),
                            )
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
