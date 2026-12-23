package com.apptrace.feature.feed.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.extensions.equalsIgnoreCase
import com.apptrace.core.format.AppTraceFormat
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonBadge
import com.apptrace.core.ui.components.AppTraceMethodBadge
import com.apptrace.core.ui.components.AppTraceToneBadge
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.AppTraceTone
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.NetworkLog

@Composable
fun NetworkFeedCard(
    log: NetworkLog,
    palette: AppTracePalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSeen: Boolean = false,
    classicMode: Boolean = false,
) {
    val tone = when {
        log.isServerOrNetworkError -> AppTraceTone.ERROR
        log.isClientError -> AppTraceTone.WARNING
        log.isSuccess -> AppTraceTone.SUCCESS
        else -> AppTraceTone.INFO
    }
    val fg = palette.toneFg(tone = tone)
    val badge = log.statusCode?.toString()
        ?: if (log.error != null) stringResource(id = R.string.apptrace_status_err) else "..."
    val shortType =
        log.contentType?.substringBefore(delimiter = ";")?.substringAfterLast(delimiter = "/")
            ?.uppercase()?.take(n = 6)

    if (classicMode) {
        Surface(
            shape = RoundedCornerShape(size = 2.dp),
            color = palette.surface,
            border = BorderStroke(
                width = 1.dp,
                color = palette.outlineVariant.copy(alpha = 0.35f),
            ),
            modifier = modifier
                .fillMaxWidth()
                .clip(shape = RoundedCornerShape(size = 2.dp))
                .clickable(onClick = onClick),
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
            ) {
                Text(
                    text = badge,
                    color = fg,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.width(width = 56.dp),
                )
                Column(modifier = Modifier.weight(weight = 1f)) {
                    Text(
                        text = "${log.method} ${log.path}",
                        color = if (log.isClientError || log.isServerOrNetworkError) palette.warning else palette.onSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 4.dp),
                    ) {
                        Icon(
                            imageVector = if (log.isHttps) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                            contentDescription = null,
                            tint = if (log.isHttps) palette.primary else palette.warning,
                            modifier = Modifier
                                .size(size = 12.dp)
                                .padding(end = 4.dp),
                        )
                        Text(
                            text = log.host.ifEmpty { "—" },
                            color = palette.onSurfaceVariant,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                    ) {
                        Text(
                            text = AppTraceFormat.time(epochMillis = log.requestTimeMillis),
                            color = palette.onSurfaceVariant,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                        )
                        Text(
                            text = AppTraceFormat.duration(durationMs = log.durationMs),
                            color = palette.onSurfaceVariant,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                        )
                        Text(
                            text = AppTraceFormat.bytes(size = log.totalSizeBytes),
                            color = palette.onSurfaceVariant,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                }
            }
        }
        return
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(size = 12.dp),
            color = palette.toneBg(tone = tone),
            border = BorderStroke(
                width = 1.dp,
                color = fg.copy(alpha = if (palette.isDark) 0.35f else 0.25f),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape = RoundedCornerShape(size = 12.dp))
                .clickable(onClick = onClick),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(
                        start = 14.dp,
                        end = 10.dp,
                        top = 16.dp,
                        bottom = 14.dp,
                    ),
                ) {
                    Column(modifier = Modifier.weight(weight = 1f)) {
                        Text(
                            text = log.path,
                            color = palette.onSurface,
                            fontSize = 12.sp,
                            fontWeight = if (isSeen) FontWeight.Normal else FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        val sub = listOfNotNull(
                            log.host.takeIf { it.isNotEmpty() },
                            stringResource(id = R.string.apptrace_badge_mock).takeIf { log.isMocked },
                            shortType?.takeIf { it.isNotEmpty() },
                            log.error ?: log.statusMessage?.takeIf {
                                it.isNotEmpty() && !it.equalsIgnoreCase(other = "OK")
                            },
                        ).joinToString(separator = " · ")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (sub.isNotEmpty()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .weight(weight = 1f)
                                        .padding(end = 8.dp),
                                ) {
                                    Icon(
                                        imageVector = if (log.isHttps) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                        contentDescription = stringResource(
                                            id = if (log.isHttps) R.string.apptrace_protocol_https else R.string.apptrace_protocol_http,
                                        ),
                                        tint = if (log.isHttps) palette.success else palette.warning,
                                        modifier = Modifier
                                            .padding(end = 4.dp)
                                            .size(size = 12.dp),
                                    )
                                    Text(
                                        text = sub,
                                        color = palette.onSurfaceVariant,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Text(
                                text = AppTraceFormat.time(epochMillis = log.requestTimeMillis),
                                color = palette.onSurfaceVariant,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = palette.onSurfaceVariant,
                        modifier = Modifier.size(size = 18.dp),
                    )
                }
            }
        }

        // Top-left floating badges (duration & size, half inside, half outside card border)
        /*Row(
            horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(alignment = Alignment.TopStart)
                .offset(x = 12.dp, y = (-10).dp)
                .background(color = palette.background, shape = RoundedCornerShape(size = 8.dp))
                .padding(horizontal = 4.dp),
        ) {
            CommonBadge(
                text = AppTraceFormat.duration(durationMs = log.durationMs),
                contentColor = if (isSlow) palette.warning else palette.onSurfaceVariant,
                containerColor = if (isSlow) palette.warningSoft else palette.surface,
                borderColor = if (isSlow) palette.warning.copy(alpha = 0.45f) else palette.outlineVariant,
                fontSize = 10.sp,
            )
            CommonBadge(
                text = AppTraceFormat.bytes(size = log.totalSizeBytes),
                contentColor = palette.onSurfaceVariant,
                containerColor = palette.surface,
                borderColor = palette.outlineVariant,
                fontSize = 10.sp,
            )
        }*/

        // Top-right floating badges (half inside, half outside card border)
        Row(
            horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(alignment = Alignment.TopEnd)
                .offset(x = (-12).dp, y = (-12).dp),
        ) {
            AppTraceMethodBadge(method = log.method, palette = palette)
            AppTraceToneBadge(label = badge, tone = tone, palette = palette)
        }

        // Bottom-right seen / unseen badge icon
        CommonBadge(
            icon = Icons.Rounded.DoneAll,
            iconSize = 12.dp,
            contentDescription = if (isSeen) {
                stringResource(id = R.string.apptrace_seen)
            } else {
                stringResource(id = R.string.apptrace_unseen)
            },
            contentColor = if (isSeen) palette.success else palette.onSurfaceVariant,
            containerColor = if (isSeen) palette.successSoft else palette.surface,
            borderColor = if (isSeen) palette.success.copy(alpha = 0.45f) else palette.outlineVariant,
            shape = CircleShape,
            horizontalPadding = 0.dp,
            verticalPadding = 0.dp,
            minSize = 20.dp,
            modifier = Modifier
                .align(alignment = Alignment.BottomEnd)
                .offset(x = (-12).dp, y = 10.dp),
        )
    }
}

private val previewNetworkLog = NetworkLog(
    id = "preview-1",
    method = "GET",
    url = "https://api.example.com/v1/products/42",
    requestTimeMillis = 1_700_000_000_000L,
    durationMs = 142L,
    statusCode = 200,
    statusMessage = "OK",
    contentType = "application/json",
    responseSizeBytes = 1_120L,
)

@Preview(name = "NetworkFeedCard — Light", showBackground = true, widthDp = 390)
@Composable
private fun NetworkFeedCardLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        NetworkFeedCard(
            log = previewNetworkLog,
            palette = LocalAppTracePalette.current,
            onClick = {},
            modifier = Modifier.padding(all = 12.dp),
        )
    }
}

@Preview(name = "NetworkFeedCard — Dark", showBackground = true, widthDp = 390)
@Composable
private fun NetworkFeedCardDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        NetworkFeedCard(
            log = previewNetworkLog.copy(
                method = "POST",
                statusCode = 500,
                statusMessage = "Server Error"
            ),
            palette = LocalAppTracePalette.current,
            onClick = {},
            modifier = Modifier.padding(all = 12.dp),
        )
    }
}
