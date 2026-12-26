package com.apptrace.feature.detail.network.composable

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Sticky bottom progress bar displayed while large request/response payloads paginate into view.
 */
@Composable
internal fun DetailFetchProgressBar(
    progress: Float,
    shownLabel: String,
    totalLabel: String,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(color = palette.surface)
            .navigationBarsPadding(),
    ) {
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            color = palette.primary,
            trackColor = palette.outlineVariant.copy(alpha = 0.35f),
            modifier = Modifier
                .fillMaxWidth()
                .height(height = 2.dp),
        )
        Text(
            text = "Fetching… ($shownLabel / $totalLabel)",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = palette.onSurfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
        )
    }
}

@Preview(name = "DetailFetchProgressBar — Light", showBackground = true, widthDp = 390)
@Composable
private fun DetailFetchProgressBarLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        DetailFetchProgressBar(
            progress = 0.45f,
            shownLabel = "12 KB",
            totalLabel = "28 KB",
            palette = LocalAppTracePalette.current,
        )
    }
}

@Preview(name = "DetailFetchProgressBar — Dark", showBackground = true, widthDp = 390)
@Composable
private fun DetailFetchProgressBarDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        DetailFetchProgressBar(
            progress = 0.7f,
            shownLabel = "140",
            totalLabel = "200 items",
            palette = LocalAppTracePalette.current,
        )
    }
}
