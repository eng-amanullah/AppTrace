package com.apptrace.feature.detail.network.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Error banner displayed at the top of a Request or Response payload tab
 * when the call failed with a network or transport error.
 */
@Composable
internal fun PayloadErrorBanner(
    error: String,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(size = 8.dp),
        color = palette.errorSoft,
        border = BorderStroke(
            width = 1.dp,
            color = palette.error.copy(alpha = 0.45f),
        ),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(all = 12.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = palette.error,
                modifier = Modifier.size(size = 18.dp),
            )
            Text(
                text = error,
                color = palette.error,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
            )
        }
    }
}

@Preview(name = "PayloadErrorBanner — Light", showBackground = true)
@Composable
private fun PayloadErrorBannerLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        PayloadErrorBanner(
            error = "java.net.SocketTimeoutException: timeout",
            palette = LocalAppTracePalette.current,
            modifier = Modifier.padding(all = 16.dp),
        )
    }
}

@Preview(name = "PayloadErrorBanner — Dark", showBackground = true)
@Composable
private fun PayloadErrorBannerDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        PayloadErrorBanner(
            error = "javax.net.ssl.SSLHandshakeException: Connection closed",
            palette = LocalAppTracePalette.current,
            modifier = Modifier.padding(all = 16.dp),
        )
    }
}
