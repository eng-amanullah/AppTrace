package com.apptrace.core.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.common.CommonBadge
import com.apptrace.core.ui.theme.AppTracePalette

/** Color-coded HTTP method badge with border. */
@Composable
fun AppTraceMethodBadge(
    method: String,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
) {
    val upper = method.uppercase()
    val color = palette.methodColor(upper)
    CommonBadge(
        text = upper,
        contentColor = color,
        containerColor = color.copy(alpha = if (palette.isDark) 0.20f else 0.12f),
        borderColor = color.copy(alpha = 0.65f),
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        modifier = modifier,
    )
}
