package com.apptrace.feature.curl

import androidx.compose.runtime.Composable
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.feature.curl.ui.CurlScreen

/** Entry point for the dedicated cURL bottom tab module (`:feature:curl`). */
@Composable
fun CurlTab(palette: AppTracePalette) {
    CurlScreen(palette = palette)
}
