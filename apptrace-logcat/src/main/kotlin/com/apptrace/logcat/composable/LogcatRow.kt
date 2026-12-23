package com.apptrace.logcat.composable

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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.logcat.utils.LogcatEntry

@Composable
fun LogcatRow(
    entry: LogcatEntry,
    expanded: Boolean,
    palette: AppTracePalette,
    onToggleExpand: () -> Unit,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val levelColor = when (entry.level) {
        "E", "A", "F" -> palette.error
        "W" -> palette.warning
        "I" -> palette.success
        else -> palette.onSurfaceVariant
    }
    val dividerColor = palette.outlineVariant.copy(alpha = 0.6f)

    Column(modifier = modifier.fillMaxWidth()) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    color = if (expanded) {
                        palette.surfaceContainerLow.copy(alpha = 0.6f)
                    } else {
                        palette.surface
                    },
                )
                .clickable(onClick = onToggleExpand)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = entry.level,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = levelColor,
                    modifier = Modifier.width(width = 16.dp),
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 2.dp),
                    modifier = Modifier.weight(weight = 1f),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = entry.tag,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = levelColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(weight = 1f)
                                .padding(end = 8.dp),
                        )
                        if (entry.timestamp.isNotEmpty()) {
                            Text(
                                text = entry.timestamp,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                color = palette.onSurfaceVariant,
                            )
                        }
                    }
                    if (!expanded) {
                        Text(
                            text = entry.message,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = palette.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (expanded) {
                Surface(
                    shape = RoundedCornerShape(size = 8.dp),
                    color = palette.surface,
                    border = BorderStroke(width = 1.dp, color = dividerColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(state = rememberScrollState())
                            .padding(all = 8.dp),
                    ) {
                        SelectionContainer {
                            Text(
                                text = entry.raw,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                color = palette.onSurface,
                            )
                        }
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    TextButton(
                        onClick = onCopy,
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
                            text = "Copy",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.primary,
                        )
                    }
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = dividerColor)
    }
}

private val previewEntry = LogcatEntry(
    id = 1L,
    timestamp = "19:14:22.104",
    level = "E",
    tag = "OkHttp",
    message = "HTTP 406 Not Acceptable /oauth2/token",
    raw = "12-23 19:14:22.104 E/OkHttp(1234): HTTP 406 Not Acceptable /oauth2/token",
)

@Preview(name = "LogcatRow — Collapsed Light", showBackground = true, widthDp = 390)
@Composable
private fun LogcatRowCollapsedPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        LogcatRow(
            entry = previewEntry,
            expanded = false,
            palette = LocalAppTracePalette.current,
            onToggleExpand = {},
            onCopy = {},
        )
    }
}

@Preview(name = "LogcatRow — Expanded Dark", showBackground = true, widthDp = 390)
@Composable
private fun LogcatRowExpandedPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        LogcatRow(
            entry = previewEntry,
            expanded = true,
            palette = LocalAppTracePalette.current,
            onToggleExpand = {},
            onCopy = {},
        )
    }
}
