package com.apptrace.feature.inspector.composable

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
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
 * Flat bottom navigation bar for the Inspector Hub with a `2.dp` top active indicator bar.
 */
@Composable
internal fun MinimalBottomNavBar(
    selectedIndex: Int,
    showSettingsTab: Boolean,
    palette: AppTracePalette,
    onTabSelected: (Int) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(color = palette.surface)
            .navigationBarsPadding()
            .imePadding(),
    ) {
        HorizontalDivider(
            thickness = 1.dp,
            color = palette.outlineVariant,
        )
        Row(modifier = Modifier.fillMaxWidth()) {
            MinimalBottomNavItem(
                label = stringResource(id = R.string.apptrace_tab_feed),
                icon = Icons.Rounded.SwapVert,
                selected = selectedIndex == 0,
                palette = palette,
                onClick = { onTabSelected(0) },
                modifier = Modifier.weight(weight = 1f),
            )
            MinimalBottomNavItem(
                label = stringResource(id = R.string.apptrace_tab_mocks),
                icon = Icons.Rounded.Science,
                selected = selectedIndex == 1,
                palette = palette,
                onClick = { onTabSelected(1) },
                modifier = Modifier.weight(weight = 1f),
            )
            MinimalBottomNavItem(
                label = stringResource(id = R.string.apptrace_tab_db),
                icon = Icons.Rounded.Storage,
                selected = selectedIndex == 2,
                palette = palette,
                onClick = { onTabSelected(2) },
                modifier = Modifier.weight(weight = 1f),
            )
            MinimalBottomNavItem(
                label = "cURL",
                icon = Icons.AutoMirrored.Rounded.Send,
                selected = selectedIndex == 3,
                palette = palette,
                onClick = { onTabSelected(3) },
                modifier = Modifier.weight(weight = 1f),
            )
            if (showSettingsTab) {
                MinimalBottomNavItem(
                    label = stringResource(id = R.string.apptrace_tab_settings),
                    icon = Icons.Rounded.Tune,
                    selected = selectedIndex == 4,
                    palette = palette,
                    onClick = { onTabSelected(4) },
                    modifier = Modifier.weight(weight = 1f),
                )
            }
        }
    }
}

@Composable
internal fun MinimalBottomNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    palette: AppTracePalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val fg = if (selected) palette.primary else palette.onSurfaceVariant
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height = 2.dp)
                .background(color = if (selected) palette.primary else Color.Transparent),
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(space = 4.dp),
            modifier = Modifier.padding(vertical = 8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = fg,
                modifier = Modifier.size(size = 20.dp),
            )
            Text(
                text = label,
                color = fg,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Preview(name = "MinimalBottomNavBar — Light", showBackground = true)
@Composable
private fun MinimalBottomNavBarLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        MinimalBottomNavBar(
            selectedIndex = 0,
            showSettingsTab = true,
            palette = LocalAppTracePalette.current,
            onTabSelected = {},
        )
    }
}

@Preview(name = "MinimalBottomNavBar — Dark", showBackground = true)
@Composable
private fun MinimalBottomNavBarDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        MinimalBottomNavBar(
            selectedIndex = 3,
            showSettingsTab = true,
            palette = LocalAppTracePalette.current,
            onTabSelected = {},
        )
    }
}
