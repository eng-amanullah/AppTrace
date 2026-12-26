package com.apptrace.feature.curl

import androidx.compose.runtime.Composable
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.feature.curl.ui.PostmanScreen

/** Entry point for the dedicated cURL bottom tab module (`:feature:curl`). */
@Composable
fun CurlTab(palette: AppTracePalette) {
    PostmanScreen(palette = palette)
}
