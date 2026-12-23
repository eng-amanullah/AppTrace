package com.apptrace.feature.detail.network.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.format.AppTraceFormat
import com.apptrace.core.ui.common.CommonCard
import com.apptrace.core.ui.common.CommonOutlinedButton
import com.apptrace.core.ui.components.AppTraceMethodBadge
import com.apptrace.core.ui.components.AppTraceToneBadge
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.AppTraceTone
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.NetworkLog
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.utils.PreviewSampleData

fun LazyListScope.overviewTabContent(
    log: NetworkLog,
    palette: AppTracePalette,
    onIntent: (InspectorIntent) -> Unit,
    canShare: Boolean,
    onOpenShare: () -> Unit,
) {
    val tone = when {
        log.isServerOrNetworkError -> AppTraceTone.ERROR
        log.isClientError -> AppTraceTone.WARNING
        log.isSuccess -> AppTraceTone.SUCCESS
        else -> AppTraceTone.INFO
    }

    item {
        Surface(
            shape = RoundedCornerShape(size = 14.dp),
            color = palette.toneBg(tone = tone),
            border = BorderStroke(width = 1.dp, color = palette.toneFg(tone).copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(all = 14.dp),
                verticalArrangement = Arrangement.spacedBy(space = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                ) {
                    AppTraceToneBadge(
                        label = log.statusCode?.toString() ?: "ERR",
                        tone = tone,
                        palette = palette
                    )
                    AppTraceMethodBadge(method = log.method, palette = palette)
                    AppTraceToneBadge(
                        label = if (log.isHttps) "HTTPS" else "HTTP",
                        tone = if (log.isHttps) AppTraceTone.SUCCESS else AppTraceTone.WARNING,
                        palette = palette
                    )
                    if (log.isMocked) {
                        AppTraceToneBadge(
                            label = "MOCKED",
                            tone = AppTraceTone.INFO,
                            palette = palette
                        )
                    }
                }

                if (!log.statusMessage.isNullOrBlank() || !log.error.isNullOrBlank()) {
                    Text(
                        text = log.error ?: log.statusMessage.orEmpty(),
                        color = palette.toneFg(tone),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                    )
                }

                // Latency progress indicator (scaled up to 2000ms)
                val duration = log.durationMs ?: 0L
                val progress =
                    (duration.toFloat() / 2_000f).coerceIn(minimumValue = 0.03f, maximumValue = 1f)
                Column(verticalArrangement = Arrangement.spacedBy(space = 4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(text = "Latency", fontSize = 11.sp, color = palette.onSurfaceVariant)
                        Text(
                            text = AppTraceFormat.duration(durationMs = log.durationMs),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = if (duration >= AppTraceConstants.SLOW_REQUEST_THRESHOLD_MS) palette.warning else palette.toneFg(tone = tone),
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        color = if (duration >= AppTraceConstants.SLOW_REQUEST_THRESHOLD_MS) palette.warning else palette.toneFg(tone = tone),
                        trackColor = palette.outlineVariant.copy(alpha = 0.35f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(height = 6.dp)
                            .clip(shape = CircleShape),
                    )
                }
            }
        }
    }

    item {
        Row(
            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            CommonOutlinedButton(
                text = "URL",
                icon = Icons.Rounded.ContentCopy,
                palette = palette,
                onClick = { onIntent(InspectorIntent.CopyText(label = "URL", text = log.url)) },
                modifier = Modifier.weight(weight = 1f),
            )
            CommonOutlinedButton(
                text = "cURL",
                icon = Icons.Rounded.Terminal,
                palette = palette,
                onClick = {
                    onIntent(
                        InspectorIntent.CopyText(
                            label = "cURL",
                            text = log.toCurl()
                        )
                    )
                },
                modifier = Modifier.weight(weight = 1f),
            )
            CommonOutlinedButton(
                text = "Share",
                icon = Icons.Rounded.Share,
                palette = palette,
                enabled = canShare,
                onClick = onOpenShare,
                modifier = Modifier.weight(weight = 1f),
            )
        }
    }

    item {
        val traceHeaders = (log.requestHeaders.entries + log.responseHeaders.entries)
            .filter { it.key.lowercase() in AppTraceConstants.CORRELATION_HEADER_KEYS }
            .distinctBy { it.key.lowercase() to it.value }

        CommonCard(title = "Connection & Details", palette = palette) {
            InfoRow(
                label = "URL",
                value = log.url,
                palette = palette,
                onCopy = { onIntent(InspectorIntent.CopyText(label = "URL", text = log.url)) }
            )
            InfoRow(label = "Method", value = log.method, palette = palette)
            InfoRow(label = "Protocol", value = log.protocol ?: "—", palette = palette)
            InfoRow(
                label = "Status",
                value = if (log.error != null) "Failed" else "Complete",
                palette = palette
            )
            InfoRow(
                label = "Response",
                value = listOfNotNull(
                    log.statusCode?.toString(),
                    log.statusMessage
                ).joinToString(separator = " ")
                    .ifEmpty { "—" },
                palette = palette,
            )
            log.contentType?.let { InfoRow(label = "Content-Type", value = it, palette = palette) }
            traceHeaders.forEach { (k, v) ->
                InfoRow(
                    label = k,
                    value = v,
                    palette = palette,
                    onCopy = { onIntent(InspectorIntent.CopyText(label = k, text = v)) })
            }
        }
    }

    item {
        CommonCard(title = "Security (TLS / SSL)", palette = palette) {
            InfoRow(label = "SSL", value = if (log.isHttps) "Yes" else "No", palette = palette)
            InfoRow(
                label = "TLS Version",
                value = log.tlsVersion ?: if (log.isHttps) "Unknown" else "—",
                palette = palette
            )
            InfoRow(
                label = "Cipher Suite",
                value = log.cipherSuite ?: if (log.isHttps) "Unknown" else "—",
                palette = palette
            )
        }
    }

    item {
        CommonCard(title = "Timing & Size", palette = palette) {
            InfoRow(
                label = "Request time",
                value = AppTraceFormat.fullDateTime(epochMillis = log.requestTimeMillis),
                palette = palette
            )
            InfoRow(
                label = "Response time",
                value = log.responseTimeMillis?.let { AppTraceFormat.fullDateTime(epochMillis = it) }
                    ?: "—",
                palette = palette)
            InfoRow(
                label = "Duration",
                value = AppTraceFormat.duration(durationMs = log.durationMs),
                palette = palette
            )
            InfoRow(
                label = "Request size",
                value = AppTraceFormat.bytes(size = log.requestSizeBytes),
                palette = palette
            )
            InfoRow(
                label = "Response size",
                value = AppTraceFormat.bytes(size = log.responseSizeBytes),
                palette = palette
            )
            InfoRow(
                label = "Total size",
                value = AppTraceFormat.bytes(size = log.totalSizeBytes),
                palette = palette
            )
        }
    }
}

@Preview(name = "OverviewTabContent — Light", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun OverviewTabContentLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        val palette = LocalAppTracePalette.current
        LazyColumn(
            contentPadding = PaddingValues(all = 12.dp),
            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
        ) {
            overviewTabContent(
                log = PreviewSampleData.errorLog,
                palette = palette,
                onIntent = {},
                canShare = true,
                onOpenShare = {},
            )
        }
    }
}

@Preview(name = "OverviewTabContent — Dark", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun OverviewTabContentDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        val palette = LocalAppTracePalette.current
        LazyColumn(
            contentPadding = PaddingValues(all = 12.dp),
            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
        ) {
            overviewTabContent(
                log = PreviewSampleData.errorLog,
                palette = palette,
                onIntent = {},
                canShare = true,
                onOpenShare = {},
            )
        }
    }
}
