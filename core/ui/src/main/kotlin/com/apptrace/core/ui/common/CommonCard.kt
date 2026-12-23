package com.apptrace.core.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Reusable bordered surface card with optional title and trailing action slot.
 */
@Composable
fun CommonCard(
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
    title: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(all = 0.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(size = 12.dp),
        color = palette.surface,
        border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(paddingValues = contentPadding)) {
            if (title != null || trailing != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 12.dp,
                            end = 12.dp,
                            top = 12.dp,
                        ),
                ) {
                    if (title != null) {
                        Text(
                            text = title,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = palette.primary,
                            modifier = Modifier
                                .weight(weight = 1f),
                        )
                    }
                    if (trailing != null) trailing()
                }
            }
            content()
        }
    }
}

@Preview(name = "CommonCard — Light", showBackground = true, widthDp = 360)
@Composable
private fun CommonCardLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        CommonCard(
            title = "Connection & Details",
            palette = LocalAppTracePalette.current,
            modifier = Modifier.padding(all = 12.dp),
        ) {
            Text(
                modifier = Modifier
                    .padding(all = 12.dp),
                text = "Sample card content inside CommonCard.",
                fontSize = 12.sp,
                color = LocalAppTracePalette.current.onSurfaceVariant,
            )
        }
    }
}

@Preview(name = "CommonCard — Dark", showBackground = true, widthDp = 360)
@Composable
private fun CommonCardDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        CommonCard(
            title = "Response Headers",
            palette = LocalAppTracePalette.current,
            modifier = Modifier.padding(all = 12.dp),
        ) {
            Text(
                modifier = Modifier
                    .padding(all = 12.dp),
                text = "Dark mode sample content inside CommonCard.",
                fontSize = 12.sp,
                color = LocalAppTracePalette.current.onSurfaceVariant,
            )
        }
    }
}
