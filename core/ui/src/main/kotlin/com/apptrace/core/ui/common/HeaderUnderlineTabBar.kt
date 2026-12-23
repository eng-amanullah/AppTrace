package com.apptrace.core.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Equal-width uppercase underline tab bar embedded inside the AppTrace Minimal top bar.
 */
@Composable
fun HeaderUnderlineTabBar(
    tabs: List<String>,
    selectedIndex: Int,
    palette: AppTracePalette,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeFg = if (palette.isDark) palette.primary else palette.onPrimary
    val inactiveFg = if (palette.isDark) palette.onSurfaceVariant else palette.onPrimary.copy(alpha = 0.78f)
    val indicatorColor = if (palette.isDark) palette.primary else palette.onPrimary

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(color = if (palette.isDark) palette.surface else palette.primary),
    ) {
        tabs.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(weight = 1f)
                    .clickable { onTabSelected(index) },
            ) {
                Text(
                    text = label.uppercase(),
                    color = if (selected) activeFg else inactiveFg,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.4.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(height = 2.dp)
                        .background(color = if (selected) indicatorColor else Color.Transparent),
                )
            }
        }
    }
}

@Preview(name = "HeaderUnderlineTabBar — Light", showBackground = true, widthDp = 390)
@Composable
private fun HeaderUnderlineTabBarLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        HeaderUnderlineTabBar(
            tabs = listOf("Overview", "Request", "Response", "Mock"),
            selectedIndex = 0,
            palette = LocalAppTracePalette.current,
            onTabSelected = {},
        )
    }
}

@Preview(name = "HeaderUnderlineTabBar — Dark", showBackground = true, widthDp = 390)
@Composable
private fun HeaderUnderlineTabBarDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        HeaderUnderlineTabBar(
            tabs = listOf("Overview", "Request", "Response", "Mock"),
            selectedIndex = 2,
            palette = LocalAppTracePalette.current,
            onTabSelected = {},
        )
    }
}
