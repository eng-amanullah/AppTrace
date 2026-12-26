package com.apptrace.feature.feed.composable

import com.apptrace.core.common.constants.AppTraceConstants

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import com.apptrace.core.format.AppTraceFormat
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.AppTraceTone
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.NetworkLog

/**
 * Flat Chucker-style feed row matching the AppTrace Minimal design:
 * `[44.dp status] | [method + path / lock + host + MOCKED / time | duration | size]`.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NetworkFeedCard(
    log: NetworkLog,
    palette: AppTracePalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSeen: Boolean = false,
    compact: Boolean = false,
    isSelected: Boolean = false,
    onLongClick: (() -> Unit)? = null,
) {
    val tone = when {
        log.isServerOrNetworkError -> AppTraceTone.ERROR
        log.isClientError -> AppTraceTone.WARNING
        log.isSuccess -> AppTraceTone.SUCCESS
        else -> AppTraceTone.INFO
    }
    val statusColor = palette.toneFg(tone = tone)
    val pathColor = if (log.isServerOrNetworkError || log.isClientError) statusColor else palette.onSurface
    val badge = log.statusCode?.toString()
        ?: if (log.error != null) stringResource(id = R.string.apptrace_status_err) else "..."

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                color = when {
                    isSelected -> palette.primary.copy(alpha = if (palette.isDark) 0.22f else 0.10f)
                    isSeen -> palette.surface
                    else -> palette.surfaceContainerLow.copy(alpha = 0.55f)
                },
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            ),
    ) {
        if (compact) {
            val hostOrMock = if (log.isMocked) {
                stringResource(id = R.string.apptrace_badge_mocked)
            } else {
                log.host.ifEmpty { log.url }
            }
            val metaLine = buildString {
                append(hostOrMock)
                append(" • ")
                append(AppTraceFormat.time(epochMillis = log.requestTimeMillis))
                append(" • ")
                append(AppTraceFormat.duration(durationMs = log.durationMs))
                append(" • ")
                append(AppTraceFormat.bytes(size = log.totalSizeBytes))
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Column(
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                    modifier = Modifier.width(width = 40.dp),
                ) {
                    Text(
                        text = badge,
                        color = statusColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                    if (!isSeen) {
                        Box(
                            modifier = Modifier
                                .size(size = 6.dp)
                                .clip(shape = CircleShape)
                                .background(color = palette.primary),
                        )
                    }
                }
                Column(modifier = Modifier.weight(weight = 1f)) {
                    Text(
                        text = "${log.method} ${log.path}",
                        color = pathColor,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = metaLine,
                        color = palette.onSurfaceVariant,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            HorizontalDivider(
                thickness = 1.dp,
                color = palette.outlineVariant.copy(alpha = 0.6f),
            )
            return@Column
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(space = 6.dp),
                modifier = Modifier
                    .width(width = 44.dp)
                    .padding(top = 2.dp),
            ) {
                Text(
                    text = badge,
                    color = statusColor,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
                if (!isSeen) {
                    Box(
                        modifier = Modifier
                            .size(size = 6.dp)
                            .clip(shape = CircleShape)
                            .background(color = palette.primary),
                    )
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                modifier = Modifier.weight(weight = 1f),
            ) {
                Text(
                    modifier = Modifier
                        .fillMaxWidth(),
                    text = "${log.method} ${log.path}",
                    color = pathColor,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis,
                )

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(weight = 1f),
                    ) {
                        Icon(
                            imageVector = if (log.isHttps) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                            contentDescription = if (log.isHttps) {
                                stringResource(id = R.string.apptrace_protocol_https)
                            } else {
                                stringResource(id = R.string.apptrace_protocol_http)
                            },
                            tint = if (log.isHttps) palette.info else palette.warning,
                            modifier = Modifier.size(size = 14.dp),
                        )
                        Text(
                            modifier = Modifier
                                .weight(weight = 1f),
                            text = log.host.ifEmpty { log.url },
                            color = palette.onSurfaceVariant,
                            fontSize = 12.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (log.isMocked) {
                        Text(
                            text = stringResource(id = R.string.apptrace_badge_mocked),
                            color = palette.primary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                ) {
                    val timeText = if (log.isCached && !log.isMocked) {
                        val displayTime = AppTraceFormat.time(epochMillis = log.cachedFromMillis ?: log.requestTimeMillis)
                        "${stringResource(id = R.string.apptrace_badge_cached)} · $displayTime"
                    } else {
                        AppTraceFormat.time(epochMillis = log.requestTimeMillis)
                    }
                    Text(
                        text = timeText,
                        color = if (log.isCached && !log.isMocked) palette.info else palette.onSurfaceVariant,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = if (log.isCached && !log.isMocked) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier
                            .then(
                                other = if (log.isCached && !log.isMocked) {
                                    Modifier
                                } else {
                                    Modifier.weight(weight = 1f)
                                }
                            ),
                    )
                    Text(
                        text = AppTraceFormat.duration(durationMs = log.durationMs),
                        color = palette.onSurfaceVariant,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(weight = 1f),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = AppTraceFormat.bytes(size = log.totalSizeBytes),
                        color = palette.onSurfaceVariant,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(weight = 1f)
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

private val previewNetworkLog = NetworkLog(
    id = "preview-1",
    method = "POST",
    url = "https://api-demo.apptrace.example.com/v2/auth/oauth2/token",
    requestTimeMillis = 1_797_901_700_000L,
    responseTimeMillis = 1_797_901_700_321L,
    durationMs = 321L,
    statusCode = 406,
    statusMessage = "Not Acceptable",
    contentType = AppTraceConstants.MIME_JSON,
    requestSizeBytes = 9400L,
    responseSizeBytes = 60L,
)

@Preview(name = "NetworkFeedCard — Light", showBackground = true, widthDp = 390)
@Composable
private fun NetworkFeedCardLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        NetworkFeedCard(
            log = previewNetworkLog,
            palette = LocalAppTracePalette.current,
            isSeen = false,
            onClick = {},
        )
    }
}

@Preview(name = "NetworkFeedCard — Dark", showBackground = true, widthDp = 390)
@Composable
private fun NetworkFeedCardDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        NetworkFeedCard(
            log = previewNetworkLog.copy(statusCode = 200, isMocked = true),
            palette = LocalAppTracePalette.current,
            isSeen = true,
            onClick = {},
        )
    }
}
