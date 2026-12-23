package com.apptrace.core.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.common.CommonBadge
import com.apptrace.core.ui.theme.AppTracePalette

/** Color-coded HTTP method badge with opaque tinted background and border. */
@Composable
fun AppTraceMethodBadge(
    method: String,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
) {
    val upper = method.uppercase()
    val color = palette.methodColor(upper)
    val opaqueBg = color.copy(alpha = if (palette.isDark) 0.22F else 0.14F)
        .compositeOver(background = palette.surface)
    CommonBadge(
        text = upper,
        contentColor = color,
        containerColor = opaqueBg,
        borderColor = color.copy(alpha = 0.65F),
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        modifier = modifier,
    )
}
