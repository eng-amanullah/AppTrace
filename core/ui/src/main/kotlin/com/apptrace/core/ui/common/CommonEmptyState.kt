package com.apptrace.core.ui.common

import android.annotation.SuppressLint
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Reusable centered empty-state card.
 */
@Composable
fun CommonEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    palette: AppTracePalette,
    @SuppressLint("ModifierParameter") modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.padding(all = 12.dp),
    ) {
        CommonCard(
            palette = palette
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(all = 16.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.onSurfaceVariant,
                    modifier = Modifier.size(size = 32.dp)
                )

                Text(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    text = title,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = palette.onSurface,
                    textAlign = TextAlign.Center
                )

                if (!subtitle.isNullOrBlank()) {
                    Text(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        text = subtitle,
                        fontSize = 12.sp,
                        color = palette.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Preview(name = "CommonEmptyState — Light", showBackground = true, widthDp = 390)
@Composable
private fun CommonEmptyStateLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        CommonEmptyState(
            icon = Icons.Rounded.Storage,
            title = "No database tables",
            subtitle = "No readable SQLite or Room tables found yet.",
            palette = LocalAppTracePalette.current,
        )
    }
}

@Preview(name = "CommonEmptyState — Dark", showBackground = true, widthDp = 390)
@Composable
private fun CommonEmptyStateDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        CommonEmptyState(
            icon = Icons.Rounded.Storage,
            title = "No mock rules yet",
            subtitle = "Create a mock rule to intercept matching requests.",
            palette = LocalAppTracePalette.current,
        )
    }
}
