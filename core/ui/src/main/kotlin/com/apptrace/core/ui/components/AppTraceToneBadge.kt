package com.apptrace.core.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.common.CommonBadge
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTone

/** Semantic status/type pill badge. */
@Composable
fun AppTraceToneBadge(
    label: String,
    tone: AppTraceTone,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
) {
    val fg = palette.toneFg(tone)
    CommonBadge(
        text = label,
        contentColor = fg,
        containerColor = palette.toneBg(tone),
        borderColor = fg.copy(alpha = 0.28f),
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        modifier = modifier,
    )
}
