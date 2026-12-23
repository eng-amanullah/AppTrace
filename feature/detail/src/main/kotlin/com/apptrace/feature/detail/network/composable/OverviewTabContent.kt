package com.apptrace.feature.detail.network.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.format.AppTraceFormat
import com.apptrace.core.ui.R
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
    classicMode: Boolean = false,
) {
    if (classicMode) {
        item {
            Surface(
                shape = RoundedCornerShape(size = 2.dp),
                color = palette.surface,
                border = BorderStroke(
                    width = 1.dp,
                    color = palette.outlineVariant.copy(alpha = 0.45f),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                SelectionContainer {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(all = 12.dp),
                    ) {
                        ClassicOverviewRow(
                            label = "URL",
                            value = log.url,
                            palette = palette,
                        )
                        ClassicOverviewRow(
                            label = stringResource(id = R.string.apptrace_detail_method),
                            value = log.method,
                            palette = palette,
                        )
                        ClassicOverviewRow(
                            label = stringResource(id = R.string.apptrace_detail_protocol),
                            value = log.protocol ?: "http/1.1",
                            palette = palette,
                        )
                        ClassicOverviewRow(
                            label = stringResource(id = R.string.apptrace_detail_status),
                            value = if (log.error != null) "Failed" else "Complete",
                            palette = palette,
                        )
                        ClassicOverviewRow(
                            label = stringResource(id = R.string.apptrace_detail_tab_response),
                            value = listOfNotNull(
                                log.statusCode?.toString(),
                                log.statusMessage,
                            ).joinToString(separator = " ").ifEmpty { "—" },
                            palette = palette,
                        )
                        ClassicOverviewRow(
                            label = "SSL",
                            value = if (log.isHttps) "Yes" else "No",
                            palette = palette,
                        )
                        ClassicOverviewRow(
                            label = stringResource(id = R.string.apptrace_detail_tls_version),
                            value = log.tlsVersion ?: if (log.isHttps) "Unknown" else "—",
                            palette = palette,
                        )
                        ClassicOverviewRow(
                            label = stringResource(id = R.string.apptrace_detail_cipher_suite),
                            value = log.cipherSuite ?: if (log.isHttps) "Unknown" else "—",
                            palette = palette,
                        )
                        ClassicOverviewRow(
                            label = stringResource(id = R.string.apptrace_detail_request_time),
                            value = AppTraceFormat.fullDateTime(epochMillis = log.requestTimeMillis),
                            palette = palette,
                        )
                        ClassicOverviewRow(
                            label = stringResource(id = R.string.apptrace_detail_response_time),
                            value = log.responseTimeMillis?.let { AppTraceFormat.fullDateTime(epochMillis = it) } ?: "—",
                            palette = palette,
                        )
                        ClassicOverviewRow(
                            label = stringResource(id = R.string.apptrace_detail_duration),
                            value = AppTraceFormat.duration(durationMs = log.durationMs),
                            palette = palette,
                        )
                        ClassicOverviewRow(
                            label = stringResource(id = R.string.apptrace_detail_request_size),
                            value = AppTraceFormat.bytes(size = log.requestSizeBytes),
                            palette = palette,
                        )
                        ClassicOverviewRow(
                            label = stringResource(id = R.string.apptrace_detail_response_size),
                            value = AppTraceFormat.bytes(size = log.responseSizeBytes),
                            palette = palette,
                        )
                        ClassicOverviewRow(
                            label = stringResource(id = R.string.apptrace_detail_total_size),
                            value = AppTraceFormat.bytes(size = log.totalSizeBytes),
                            palette = palette,
                        )
                    }
                }
            }
        }
        return
    }

    item {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(space = 8.dp),
        ) {
            StitchOverviewRow(
                label = "URL",
                value = log.url,
                palette = palette,
                onLongClick = {
                    onIntent(
                        InspectorIntent.CopyText(
                            label = "URL",
                            text = log.url,
                        ),
                    )
                },
            )
            StitchOverviewRow("Method", log.method, palette)
            StitchOverviewRow("Protocol", log.protocol ?: "http/1.1", palette)
            StitchOverviewRow("Status", if (log.error != null) "Failed" else "Complete", palette)
            StitchOverviewRow("Response", listOfNotNull(log.statusCode?.toString(), log.statusMessage).joinToString(" ").ifEmpty { "—" }, palette)
            StitchOverviewRow("SSL", if (log.isHttps) "Yes" else "No", palette)
            StitchOverviewRow("TLS version", log.tlsVersion ?: if (log.isHttps) "Unknown" else "—", palette)
            StitchOverviewRow("Cipher Suite", log.cipherSuite ?: if (log.isHttps) "Unknown" else "—", palette)
            StitchOverviewRow("Request time", AppTraceFormat.fullDateTime(log.requestTimeMillis), palette)
            StitchOverviewRow("Response time", log.responseTimeMillis?.let { AppTraceFormat.fullDateTime(it) } ?: "—", palette)
            StitchOverviewRow("Duration", AppTraceFormat.duration(log.durationMs), palette)
            StitchOverviewRow("Request size", AppTraceFormat.bytes(log.requestSizeBytes), palette)
            StitchOverviewRow("Response size", AppTraceFormat.bytes(log.responseSizeBytes), palette)
            StitchOverviewRow("Total size", AppTraceFormat.bytes(log.totalSizeBytes), palette)
        }
    }
    return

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
                            label = stringResource(id = R.string.apptrace_badge_mocked),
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
                        Text(text = stringResource(id = R.string.apptrace_detail_latency), fontSize = 11.sp, color = palette.onSurfaceVariant)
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
                text = stringResource(id = R.string.apptrace_action_share),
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

        CommonCard(
            title = stringResource(id = R.string.apptrace_detail_connection_title),
            palette = palette,
        ) {
            InfoRow(
                label = "URL",
                value = log.url,
                palette = palette,
                onCopy = { onIntent(InspectorIntent.CopyText(label = "URL", text = log.url)) },
            )
            InfoRow(
                label = stringResource(id = R.string.apptrace_detail_method),
                value = log.method,
                palette = palette,
            )
            InfoRow(
                label = stringResource(id = R.string.apptrace_detail_protocol),
                value = log.protocol ?: "—",
                palette = palette,
            )
            InfoRow(
                label = stringResource(id = R.string.apptrace_detail_status),
                value = if (log.error != null) "Failed" else "Complete",
                palette = palette,
            )
            InfoRow(
                label = stringResource(id = R.string.apptrace_detail_tab_response),
                value = listOfNotNull(
                    log.statusCode?.toString(),
                    log.statusMessage,
                ).joinToString(separator = " ")
                    .ifEmpty { "—" },
                palette = palette,
            )
            log.contentType?.let {
                InfoRow(
                    label = stringResource(id = R.string.apptrace_detail_content_type),
                    value = it,
                    palette = palette,
                )
            }
            traceHeaders.forEach { (k, v) ->
                InfoRow(
                    label = k,
                    value = v,
                    palette = palette,
                    onCopy = { onIntent(InspectorIntent.CopyText(label = k, text = v)) },
                )
            }
        }
    }

    item {
        CommonCard(
            title = stringResource(id = R.string.apptrace_detail_security_title),
            palette = palette,
        ) {
            InfoRow(label = "SSL", value = if (log.isHttps) "Yes" else "No", palette = palette)
            InfoRow(
                label = stringResource(id = R.string.apptrace_detail_tls_version),
                value = log.tlsVersion ?: if (log.isHttps) "Unknown" else "—",
                palette = palette,
            )
            InfoRow(
                label = stringResource(id = R.string.apptrace_detail_cipher_suite),
                value = log.cipherSuite ?: if (log.isHttps) "Unknown" else "—",
                palette = palette,
            )
        }
    }

    item {
        CommonCard(
            title = stringResource(id = R.string.apptrace_detail_timing_title),
            palette = palette,
        ) {
            InfoRow(
                label = stringResource(id = R.string.apptrace_detail_request_time),
                value = AppTraceFormat.fullDateTime(epochMillis = log.requestTimeMillis),
                palette = palette,
            )
            InfoRow(
                label = stringResource(id = R.string.apptrace_detail_response_time),
                value = log.responseTimeMillis?.let { AppTraceFormat.fullDateTime(epochMillis = it) }
                    ?: "—",
                palette = palette,
            )
            InfoRow(
                label = stringResource(id = R.string.apptrace_detail_duration),
                value = AppTraceFormat.duration(durationMs = log.durationMs),
                palette = palette,
            )
            InfoRow(
                label = stringResource(id = R.string.apptrace_detail_request_size),
                value = AppTraceFormat.bytes(size = log.requestSizeBytes),
                palette = palette,
            )
            InfoRow(
                label = stringResource(id = R.string.apptrace_detail_response_size),
                value = AppTraceFormat.bytes(size = log.responseSizeBytes),
                palette = palette,
            )
            InfoRow(
                label = stringResource(id = R.string.apptrace_detail_total_size),
                value = AppTraceFormat.bytes(size = log.totalSizeBytes),
                palette = palette,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StitchOverviewRow(
    label: String,
    value: String,
    palette: AppTracePalette,
    onLongClick: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.Start,
    ) {
        Text(
            text = label,
            color = palette.onSurface,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.width(width = 116.dp),
        )
        Text(
            text = value,
            color = palette.onSurfaceVariant,
            fontSize = 14.sp,
            modifier = Modifier
                .weight(weight = 1f)
                .then(
                    if (onLongClick != null) {
                        Modifier.combinedClickable(
                            onClick = {},
                            onLongClick = onLongClick,
                        )
                    } else {
                        Modifier
                    },
                ),
        )
    }
}

@Composable
private fun ClassicOverviewRow(
    label: String,
    value: String,
    palette: AppTracePalette,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = label,
            color = palette.onSurfaceVariant,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(weight = 0.34f),
        )
        Text(
            text = value,
            color = palette.onSurface,
            fontSize = 14.sp,
            fontWeight = FontWeight.Normal,
            maxLines = 6,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(weight = 0.66f),
        )
    }
}

@Preview(name = "Overview — Success 200 (Light)", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun OverviewSuccessLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        val palette = LocalAppTracePalette.current
        LazyColumn(
            contentPadding = PaddingValues(all = 12.dp),
            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
        ) {
            overviewTabContent(
                log = PreviewSampleData.successLog,
                palette = palette,
                onIntent = {},
                canShare = true,
                onOpenShare = {},
            )
        }
    }
}

@Preview(name = "Overview — Error 406 (Dark)", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun OverviewErrorDarkPreview() {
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

@Preview(name = "Overview — Mocked Response (Light)", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun OverviewMockedLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        val palette = LocalAppTracePalette.current
        LazyColumn(
            contentPadding = PaddingValues(all = 12.dp),
            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
        ) {
            overviewTabContent(
                log = PreviewSampleData.successLog.copy(isMocked = true),
                palette = palette,
                onIntent = {},
                canShare = true,
                onOpenShare = {},
            )
        }
    }
}

@Preview(name = "Overview — Network Failure (Dark)", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun OverviewFailureDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        val palette = LocalAppTracePalette.current
        LazyColumn(
            contentPadding = PaddingValues(all = 12.dp),
            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
        ) {
            overviewTabContent(
                log = PreviewSampleData.errorLog.copy(
                    statusCode = null,
                    statusMessage = null,
                    responseTimeMillis = null,
                    error = "java.net.UnknownHostException: Unable to resolve host",
                ),
                palette = palette,
                onIntent = {},
                canShare = true,
                onOpenShare = {},
            )
        }
    }
}
