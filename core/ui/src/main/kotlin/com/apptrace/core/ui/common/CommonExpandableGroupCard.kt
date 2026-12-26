package com.apptrace.core.ui.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Reusable expandable/collapsible group card matching the Mocks endpoint group style.
 * Used when grouping is enabled in Activity Feed, Lifecycle, and Compose Recompositions.
 */
@Composable
fun CommonExpandableGroupCard(
    title: String,
    countLabel: String,
    isExpanded: Boolean,
    onToggleExpanded: () -> Unit,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
    badgeLabel: String? = null,
    subtitle: String? = null,
    accentColor: Color = palette.primary,
    highlighted: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        color = palette.surface,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        color = if (highlighted) {
                            accentColor.copy(alpha = if (palette.isDark) 0.10f else 0.06f)
                        } else {
                            palette.surfaceContainerLow.copy(alpha = 0.55f)
                        },
                    )
                    .clickable(onClick = onToggleExpanded)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                if (!badgeLabel.isNullOrBlank()) {
                    Text(
                        text = badgeLabel,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier
                            .width(width = 52.dp)
                            .clip(shape = RoundedCornerShape(size = 6.dp))
                            .background(color = accentColor.copy(alpha = 0.14f))
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                    )
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                    modifier = Modifier.weight(weight = 1f),
                ) {
                    Text(
                        text = title,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            fontSize = 12.sp,
                            color = palette.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Text(
                    text = countLabel,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (highlighted) accentColor else palette.onSurfaceVariant,
                )
                Icon(
                    imageVector = if (isExpanded) {
                        Icons.Rounded.KeyboardArrowUp
                    } else {
                        Icons.Rounded.KeyboardArrowDown
                    },
                    contentDescription = if (isExpanded) "Collapse group" else "Expand group",
                    tint = palette.onSurfaceVariant,
                    modifier = Modifier.size(size = 18.dp),
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = palette.outlineVariant.copy(alpha = 0.6f),
                    )
                    content()
                }
            }

            HorizontalDivider(
                thickness = 1.dp,
                color = palette.outlineVariant.copy(alpha = 0.6f),
            )
        }
    }
}

@Preview(name = "CommonExpandableGroupCard — Collapsed Light", showBackground = true, widthDp = 380)
@Composable
private fun CommonExpandableGroupCardCollapsedPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        val palette = LocalAppTracePalette.current
        CommonExpandableGroupCard(
            title = "/v1/products/featured",
            badgeLabel = "GET",
            subtitle = "Latest: 200 OK • 142 ms",
            countLabel = "×4",
            isExpanded = false,
            onToggleExpanded = {},
            palette = palette,
        ) {}
    }
}

@Preview(name = "CommonExpandableGroupCard — Expanded Dark", showBackground = true, widthDp = 380)
@Composable
private fun CommonExpandableGroupCardExpandedPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        val palette = LocalAppTracePalette.current
        CommonExpandableGroupCard(
            title = "NullPointerException",
            badgeLabel = "CRASH",
            subtitle = "CheckoutActivity",
            countLabel = "×3",
            isExpanded = true,
            highlighted = true,
            accentColor = palette.error,
            onToggleExpanded = {},
            palette = palette,
        ) {
            Text(
                text = "Grouped item 1",
                fontSize = 12.sp,
                color = palette.onSurface,
                modifier = Modifier.padding(all = 12.dp),
            )
        }
    }
}
