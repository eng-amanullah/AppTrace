package com.apptrace.core.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.common.CommonBadge
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.AppTraceTone
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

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

@Preview(name = "AppTraceToneBadge — Success Light", showBackground = true)
@Composable
private fun AppTraceToneBadgeLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        AppTraceToneBadge(
            label = "200 OK",
            tone = AppTraceTone.SUCCESS,
            palette = LocalAppTracePalette.current,
        )
    }
}

@Preview(name = "AppTraceToneBadge — Error Dark", showBackground = true)
@Composable
private fun AppTraceToneBadgeDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        AppTraceToneBadge(
            label = "500 ERR",
            tone = AppTraceTone.ERROR,
            palette = LocalAppTracePalette.current,
        )
    }
}
