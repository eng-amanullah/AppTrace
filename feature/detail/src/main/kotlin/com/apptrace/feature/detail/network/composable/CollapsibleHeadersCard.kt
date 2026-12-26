package com.apptrace.feature.detail.network.composable

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.extensions.containsIgnoreCase
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonCard
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CollapsibleHeadersCard(
    title: String,
    headers: Map<String, String>,
    searchQuery: String,
    palette: AppTracePalette,
    onCopyAll: () -> Unit,
    onCopySingle: (key: String, value: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(value = true) }
    val expandedKeys = remember { mutableStateMapOf<String, Boolean>() }
    val overflowingKeys = remember { mutableStateMapOf<String, Boolean>() }
    val overflowingValues = remember { mutableStateMapOf<String, Boolean>() }
    val filtered = remember(key1 = headers, key2 = searchQuery) {
        if (searchQuery.isBlank()) headers.entries.toList()
        else headers.entries.filter {
            it.key.containsIgnoreCase(other = searchQuery) || it.value.containsIgnoreCase(other = searchQuery)
        }
    }

    CommonCard(
        title = title,
        palette = palette,
        modifier = modifier,
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (headers.isNotEmpty()) {
                    IconButton(onClick = onCopyAll, modifier = Modifier.size(size = 28.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(id = R.string.apptrace_action_copy_headers),
                            tint = palette.primary,
                            modifier = Modifier.size(size = 16.dp),
                        )
                    }
                }
                IconButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.size(size = 28.dp)
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = stringResource(id = R.string.apptrace_action_toggle_headers),
                        tint = palette.onSurfaceVariant,
                        modifier = Modifier.size(size = 18.dp),
                    )
                }
            }
        },
    ) {
        AnimatedVisibility(visible = expanded) {
            if (filtered.isEmpty()) {
                Text(
                    text = if (headers.isEmpty()) "[No headers]" else "[No matching headers]",
                    fontSize = 12.sp,
                    color = palette.onSurfaceVariant,
                )
            } else {
                Column {
                    filtered.forEachIndexed { idx, (k, v) ->
                        if (idx > 0) {
                            HorizontalDivider(color = palette.outlineVariant.copy(alpha = 0.45f))
                        }
                        val isRowExpanded = expandedKeys[k] == true
                        val canExpand =
                            isRowExpanded || overflowingKeys[k] == true || overflowingValues[k] == true
                        Row(
                            verticalAlignment = if (isRowExpanded) Alignment.Top else Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = {
                                        if (canExpand) {
                                            expandedKeys[k] = !isRowExpanded
                                        }
                                    },
                                    onLongClick = { onCopySingle(k, v) },
                                )
                                .padding(
                                    horizontal = 16.dp,
                                    vertical = 6.dp,
                                ),
                        ) {
                            Text(
                                text = k,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp,
                                color = palette.primary,
                                maxLines = if (isRowExpanded) Int.MAX_VALUE else 1,
                                overflow = TextOverflow.Ellipsis,
                                onTextLayout = { result ->
                                    if (!isRowExpanded) {
                                        overflowingKeys[k] = result.hasVisualOverflow
                                    }
                                },
                                modifier = Modifier.weight(weight = 0.36f),
                            )
                            Text(
                                text = v,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = palette.onSurface,
                                maxLines = if (isRowExpanded) Int.MAX_VALUE else 1,
                                overflow = TextOverflow.Ellipsis,
                                onTextLayout = { result ->
                                    if (!isRowExpanded) {
                                        overflowingValues[k] = result.hasVisualOverflow
                                    }
                                },
                                modifier = Modifier
                                    .weight(weight = 0.64f)
                                    .padding(start = 8.dp),
                            )
                            if (canExpand) {
                                IconButton(
                                    onClick = { expandedKeys[k] = !isRowExpanded },
                                    modifier = Modifier.size(size = 24.dp),
                                ) {
                                    Icon(
                                        imageVector = if (isRowExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = if (isRowExpanded) "Collapse" else "Expand",
                                        tint = palette.onSurfaceVariant,
                                        modifier = Modifier.size(size = 16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private val previewHeaders = mapOf(
    "Content-Type" to "application/json; charset=UTF-8",
    "Authorization" to "Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.very-long-token-value",
)

@Preview(name = "CollapsibleHeadersCard — Light", showBackground = true, widthDp = 390)
@Composable
private fun CollapsibleHeadersCardLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        CollapsibleHeadersCard(
            title = "Request Headers (2)",
            headers = previewHeaders,
            searchQuery = "",
            palette = LocalAppTracePalette.current,
            onCopyAll = {},
            onCopySingle = { _, _ -> },
            modifier = Modifier.padding(all = 12.dp),
        )
    }
}

@Preview(name = "CollapsibleHeadersCard — Dark", showBackground = true, widthDp = 390)
@Composable
private fun CollapsibleHeadersCardDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        CollapsibleHeadersCard(
            title = "Response Headers (2)",
            headers = previewHeaders,
            searchQuery = "",
            palette = LocalAppTracePalette.current,
            onCopyAll = {},
            onCopySingle = { _, _ -> },
            modifier = Modifier.padding(all = 12.dp),
        )
    }
}
