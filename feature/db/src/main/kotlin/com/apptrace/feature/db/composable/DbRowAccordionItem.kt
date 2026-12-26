package com.apptrace.feature.db.composable

import com.apptrace.core.common.extensions.equalsIgnoreCase

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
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
 * Collapsible accordion row displaying a single Local DB record and its column values.
 */
@Composable
internal fun DbRowAccordionItem(
    rowIndex: Int,
    columns: List<String>,
    row: Map<String, String?>,
    expanded: Boolean,
    palette: AppTracePalette,
    onToggleExpand: () -> Unit,
    onCopyJson: () -> Unit,
) {
    val primaryCol = columns.firstOrNull()
    val primaryValue = primaryCol?.let { row[it] }.orEmpty().ifEmpty { "—" }

    if (expanded) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(color = palette.surfaceContainerLow.copy(alpha = 0.6f)),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpand() }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                    modifier = Modifier.weight(weight = 1f),
                ) {
                    Text(
                        text = "#${rowIndex + 1}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = palette.primary,
                    )
                    Text(
                        text = primaryValue,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = stringResource(id = R.string.apptrace_studio_collapse),
                    tint = palette.primary,
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .size(size = 20.dp),
                )
            }

            Surface(
                shape = RoundedCornerShape(size = 8.dp),
                color = palette.surface,
                border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Column(
                    modifier = Modifier.padding(all = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                ) {
                    columns.forEach { col ->
                        val rawVal = row[col]
                        val valueColor = when {
                            rawVal == null -> palette.onSurfaceVariant
                            rawVal.equalsIgnoreCase("true") || rawVal == "1" -> palette.success
                            rawVal.toLongOrNull() != null -> palette.warning
                            else -> palette.primary
                        }
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = col,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                color = palette.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .width(width = 112.dp)
                                    .padding(end = 12.dp),
                            )
                            Box(
                                modifier = Modifier
                                    .weight(weight = 1f)
                                    .heightIn(max = 180.dp)
                                    .verticalScroll(state = rememberScrollState()),
                            ) {
                                SelectionContainer {
                                    Text(
                                        text = rawVal ?: "null",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 12.sp,
                                        color = valueColor,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                TextButton(
                    modifier = Modifier.padding(start = 16.dp),
                    onClick = onCopyJson,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .size(size = 16.dp),
                    )
                    Text(
                        text = "Copy JSON",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primary,
                    )
                }
            }
        }
    } else {
        val summary = columns
            .drop(n = 1)
            .take(n = 3)
            .joinToString(separator = " • ") { col -> "$col ${row[col] ?: "null"}" }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggleExpand() }
                .padding(all = 16.dp),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(space = 2.dp),
                modifier = Modifier
                    .weight(weight = 1f)
                    .padding(end = 12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                ) {
                    Text(
                        text = "#${rowIndex + 1}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = palette.onSurfaceVariant,
                    )
                    Text(
                        text = primaryValue,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (summary.isNotEmpty()) {
                    Text(
                        text = summary,
                        fontSize = 12.sp,
                        color = palette.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = stringResource(id = R.string.apptrace_studio_expand),
                tint = palette.primary,
                modifier = Modifier
                    .padding(start = 8.dp)
                    .size(size = 20.dp),
            )
        }
    }
}

@Preview(name = "DbRowAccordionItem — Collapsed", showBackground = true)
@Composable
private fun DbRowAccordionItemCollapsedPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        DbRowAccordionItem(
            rowIndex = 0,
            columns = listOf("id", "userId", "role", "isVerified"),
            row = mapOf("id" to "1", "userId" to "user_1001", "role" to "ADMIN", "isVerified" to "1"),
            expanded = false,
            palette = LocalAppTracePalette.current,
            onToggleExpand = {},
            onCopyJson = {},
        )
    }
}

@Preview(name = "DbRowAccordionItem — Expanded Dark", showBackground = true)
@Composable
private fun DbRowAccordionItemExpandedDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        DbRowAccordionItem(
            rowIndex = 0,
            columns = listOf("id", "userId", "role", "isVerified"),
            row = mapOf("id" to "1", "userId" to "user_1001", "role" to "ADMIN", "isVerified" to "1"),
            expanded = true,
            palette = LocalAppTracePalette.current,
            onToggleExpand = {},
            onCopyJson = {},
        )
    }
}
