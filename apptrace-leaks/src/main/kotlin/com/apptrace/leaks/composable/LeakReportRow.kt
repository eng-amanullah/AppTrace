package com.apptrace.leaks.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.format.AppTraceFormat
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.leaks.utils.LeakReport

@Composable
fun LeakReportRow(
    report: LeakReport,
    palette: AppTracePalette,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = report.className.substringAfterLast(delimiter = '.'),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.error,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(weight = 1f)
                        .padding(end = 8.dp),
                )
                Text(
                    text = "RETAINED",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.error,
                )
            }
            Text(
                text = report.className,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                color = palette.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "${report.reason} · ${AppTraceFormat.time(epochMillis = report.detectedAtMillis)} · ${report.heapUsedMb} MB heap",
                    fontSize = 12.sp,
                    color = palette.onSurfaceVariant,
                    modifier = Modifier
                        .weight(weight = 1f)
                        .padding(end = 8.dp),
                )
                TextButton(
                    onClick = onCopy,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .size(size = 14.dp),
                    )
                    Text(
                        text = "Copy",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primary,
                    )
                }
            }
        }
        HorizontalDivider(
            thickness = 1.dp,
            color = palette.outlineVariant.copy(alpha = 0.6f),
        )
    }
}

private val previewLeak = LeakReport(
    id = 1L,
    className = "com.example.app.ui.CheckoutActivity",
    reason = "Activity destroyed",
    retainedMillis = 6_420L,
    detectedAtMillis = 1_797_901_700_000L,
    heapUsedMb = 148L,
)

@Preview(name = "LeakReportRow — Light", showBackground = true, widthDp = 390)
@Composable
private fun LeakReportRowLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        LeakReportRow(
            report = previewLeak,
            palette = LocalAppTracePalette.current,
            onCopy = {},
        )
    }
}

@Preview(name = "LeakReportRow — Dark", showBackground = true, widthDp = 390)
@Composable
private fun LeakReportRowDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        LeakReportRow(
            report = previewLeak,
            palette = LocalAppTracePalette.current,
            onCopy = {},
        )
    }
}
