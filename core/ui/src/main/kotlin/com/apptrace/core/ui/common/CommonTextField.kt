package com.apptrace.core.ui.common

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Reusable form text field for bottom sheets and forms.
 */
@Composable
fun CommonTextField(
    value: String,
    onValueChange: (value: String) -> Unit,
    label: String,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 5,
    placeholder: String? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = {
            Text(
                text = label,
                fontSize = 12.sp
            )
        },
        placeholder = placeholder?.let {
            {
                Text(
                    text = it,
                    fontSize = 12.sp,
                    color = palette.onSurfaceVariant
                )
            }
        },
        singleLine = singleLine,
        maxLines = maxLines,
        shape = RoundedCornerShape(size = 12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = palette.surface,
            unfocusedContainerColor = palette.surface,
            focusedBorderColor = palette.primary,
            unfocusedBorderColor = palette.outlineVariant,
            focusedTextColor = palette.onSurface,
            unfocusedTextColor = palette.onSurface,
        ),
        modifier = modifier.fillMaxWidth(),
    )
}

@Preview(name = "CommonTextField — Light", showBackground = true, widthDp = 360)
@Composable
private fun CommonTextFieldLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        CommonTextField(
            value = "/api/v1/items",
            onValueChange = {},
            label = "Endpoint",
            placeholder = "/api/...",
            palette = LocalAppTracePalette.current,
        )
    }
}

@Preview(name = "CommonTextField — Dark", showBackground = true, widthDp = 360)
@Composable
private fun CommonTextFieldDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        CommonTextField(
            value = "",
            onValueChange = {},
            label = "Endpoint",
            placeholder = "/api/...",
            palette = LocalAppTracePalette.current,
        )
    }
}
