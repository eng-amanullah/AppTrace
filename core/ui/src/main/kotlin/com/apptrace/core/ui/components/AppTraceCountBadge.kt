package com.apptrace.core.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.common.CommonBadge
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTone

/** Highlighted rounded 1-based row counter badge placed on the left of items. */
@Composable
fun AppTraceCountBadge(
    number: Int,
    tone: AppTraceTone,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
) {
    val fg = palette.toneFg(tone)
    val bgAlpha = if (palette.isDark) 0.20f else 0.12f
    val borderAlpha = if (palette.isDark) 0.55f else 0.40f
    CommonBadge(
        text = number.toString(),
        contentColor = fg,
        containerColor = fg.copy(alpha = bgAlpha),
        borderColor = fg.copy(alpha = borderAlpha),
        shape = RoundedCornerShape(999.dp),
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        horizontalPadding = 6.dp,
        verticalPadding = 0.dp,
        minSize = 24.dp,
        modifier = modifier,
    )
}
