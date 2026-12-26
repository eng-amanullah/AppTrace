package com.apptrace.core.ui.common

import android.annotation.SuppressLint
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

data class CommonTabItem(
    val label: String,
    val count: Int? = null,
    val enabled: Boolean = true,
)

/**
 * Shared tab bar used across AppTrace:
 * - **1–2 tabs:** divides the full width evenly (`maxWidth / tabs.size`).
 * - **3+ tabs:** each tab is `maxWidth / 2.5f` so 2 full tabs and half of the 3rd are visible.
 *   Selecting tab *i* scrolls it to the leading edge so tabs *i*, *i+1*, and half of *i+2* show.
 */
@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
fun CommonTabBar(
    tabs: List<CommonTabItem>,
    selectedIndex: Int,
    palette: AppTracePalette,
    onTabSelected: (index: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (tabs.isEmpty()) return
    val safeSelected = selectedIndex.coerceIn(0, tabs.lastIndex)

    DisableSelection {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .background(color = palette.surface),
    ) {
        val tabWidth: Dp = if (tabs.size <= 3) {
            maxWidth / tabs.size
        } else {
            maxWidth / 3.5f
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            if (tabs.size <= 2) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    tabs.forEachIndexed { index, item ->
                        CommonTabCell(
                            item = item,
                            selected = index == safeSelected,
                            palette = palette,
                            width = tabWidth,
                            onClick = { onTabSelected(index) },
                        )
                    }
                }
            } else {
                val listState = rememberLazyListState()
                var previousSelected by remember { mutableIntStateOf(value = safeSelected) }
                LaunchedEffect(key1 = safeSelected) {
                    val target = when {
                        safeSelected == 0 -> 0
                        safeSelected < previousSelected -> (safeSelected - 1).coerceAtLeast(0)
                        else -> safeSelected
                    }.coerceIn(0, tabs.lastIndex)
                    previousSelected = safeSelected
                    listState.animateScrollToItem(index = target)
                }

                LazyRow(
                    state = listState,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    itemsIndexed(items = tabs) { index, item ->
                        CommonTabCell(
                            item = item,
                            selected = index == safeSelected,
                            palette = palette,
                            width = tabWidth,
                            onClick = { onTabSelected(index) },
                        )
                    }
                }
            }
            HorizontalDivider(color = palette.outlineVariant.copy(alpha = 0.5f))
        }
    }
    }
}

@Composable
private fun CommonTabCell(
    item: CommonTabItem,
    selected: Boolean,
    palette: AppTracePalette,
    width: Dp,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .width(width = width)
            .clickable(enabled = item.enabled, onClick = onClick),
    ) {
        val textColor = when {
            !item.enabled -> palette.onSurfaceVariant.copy(alpha = 0.38f)
            selected -> palette.primary
            else -> palette.onSurfaceVariant
        }
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
        ) {
            Text(
                text = item.label,
                color = textColor,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.count != null) {
                Text(
                    text = " (${item.count})",
                    color = textColor,
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height = 2.dp)
                .background(
                    color = if (selected) palette.primary else palette.surface,
                ),
        )
    }
}

@Preview(name = "CommonTabBar — 2 Tabs", showBackground = true, widthDp = 390)
@Composable
private fun CommonTabBarTwoPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        CommonTabBar(
            tabs = listOf(
                CommonTabItem(label = "Local DB (4)"),
                CommonTabItem(label = "Preference (2)"),
            ),
            selectedIndex = 0,
            palette = LocalAppTracePalette.current,
            onTabSelected = {},
        )
    }
}

@Preview(name = "CommonTabBar — 5 Tabs Dark", showBackground = true, widthDp = 390)
@Composable
private fun CommonTabBarFiveDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        CommonTabBar(
            tabs = listOf(
                CommonTabItem(label = "All", count = 12),
                CommonTabItem(label = "HTTP", count = 9),
                CommonTabItem(label = "Crashes", count = 1),
                CommonTabItem(label = "ANR", count = 1),
                CommonTabItem(label = "Events", count = 1),
            ),
            selectedIndex = 1,
            palette = LocalAppTracePalette.current,
            onTabSelected = {},
        )
    }
}
