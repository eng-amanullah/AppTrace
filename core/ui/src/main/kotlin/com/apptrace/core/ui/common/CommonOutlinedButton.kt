package com.apptrace.core.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Reusable secondary outlined button with consistent styling.
 */
@Composable
fun CommonOutlinedButton(
    text: String,
    palette: AppTracePalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    tint: Color = palette.primary,
) {
    DisableSelection {
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            shape = RoundedCornerShape(size = 10.dp),
            border = BorderStroke(
                width = 1.dp,
                color = if (enabled) palette.outlineVariant else palette.outlineVariant.copy(alpha = 0.5f),
            ),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = tint,
                disabledContentColor = palette.disabledContentColor,
            ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            modifier = modifier,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .size(size = 16.dp),
                )
            }
            Text(
                text = text,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

@Preview(name = "CommonOutlinedButton — Light", showBackground = true)
@Composable
private fun CommonOutlinedButtonLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        CommonOutlinedButton(
            text = "Export JSON",
            palette = LocalAppTracePalette.current,
            onClick = {},
            modifier = Modifier.padding(all = 8.dp),
        )
    }
}

@Preview(name = "CommonOutlinedButton — Dark", showBackground = true)
@Composable
private fun CommonOutlinedButtonDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        CommonOutlinedButton(
            text = "Export JSON",
            palette = LocalAppTracePalette.current,
            onClick = {},
            modifier = Modifier.padding(all = 8.dp),
        )
    }
}
