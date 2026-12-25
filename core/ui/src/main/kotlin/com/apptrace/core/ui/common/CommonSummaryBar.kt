package com.apptrace.core.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Shared summary/status bar rendered at the top of list tabs (Mocks, Database, Leaks, etc.).
 * Keeps consistent spacing, background (`surfaceContainerLow`), and `DisableSelection` behavior.
 */
@Composable
fun CommonSummaryBar(
    title: String,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    titleColor: Color = palette.onSurfaceVariant,
    useMonospaceTitle: Boolean = false,
    verticalPadding: Dp = 8.dp,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    DisableSelection {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = modifier
                .fillMaxWidth()
                .background(color = palette.surfaceContainerLow)
                .padding(horizontal = 16.dp, vertical = verticalPadding),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(space = 2.dp),
                modifier = Modifier.weight(weight = 1f),
            ) {
                Text(
                    text = title,
                    fontFamily = if (useMonospaceTitle) FontFamily.Monospace else FontFamily.Default,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = titleColor,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        color = palette.onSurfaceVariant,
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                content = trailing,
            )
        }
    }
}

@Preview(name = "CommonSummaryBar — Light", showBackground = true, widthDp = 390)
@Composable
private fun CommonSummaryBarLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        val palette = LocalAppTracePalette.current
        CommonSummaryBar(
            title = "Local Database",
            subtitle = "4 tables · 128 rows",
            titleColor = palette.onSurface,
            useMonospaceTitle = true,
            palette = palette,
            trailing = {
                Text(
                    text = "SQLite",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.primary,
                )
            },
        )
    }
}

@Preview(name = "CommonSummaryBar — Dark (Actions)", showBackground = true, widthDp = 390)
@Composable
private fun CommonSummaryBarDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        val palette = LocalAppTracePalette.current
        CommonSummaryBar(
            title = "Watching 3 · 2 leaks",
            titleColor = palette.error,
            palette = palette,
            trailing = {
                TextButton(
                    onClick = {},
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "Check Now",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primary,
                    )
                }
            },
        )
    }
}
