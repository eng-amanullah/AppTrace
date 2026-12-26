package com.apptrace.feature.feed.composable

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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.format.AppTraceFormat
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.AppTraceTone
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.TraceEvent
import com.apptrace.domain.model.TraceEventType

/**
 * Flat Chucker-style event row matching the AppTrace Minimal design:
 * `[44.dp type] | [title / bug icon + subtitle / time | blockedMs | meta]`.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EventFeedCard(
    event: TraceEvent,
    palette: AppTracePalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSeen: Boolean = false,
    compact: Boolean = false,
    isSelected: Boolean = false,
    onLongClick: (() -> Unit)? = null,
) {
    val tone = when (event.type) {
        TraceEventType.CRASH -> AppTraceTone.ERROR
        TraceEventType.ANR -> AppTraceTone.WARNING
        TraceEventType.EVENT -> AppTraceTone.INFO
    }
    val toneColor = palette.toneFg(tone = tone)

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
            val metaLine = buildString {
                append(AppTraceFormat.time(epochMillis = event.timestampMillis))
                event.blockedMs?.let { append(" • $it ms") }
                if (event.meta.isNotEmpty()) append(" • ${event.meta}")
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
                        text = event.type.badgeLabel.take(n = 5),
                        color = toneColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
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
                        text = event.title,
                        color = if (event.type == TraceEventType.EVENT) palette.onSurface else toneColor,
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
                    text = event.type.badgeLabel.take(n = 5),
                    color = toneColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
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
                    text = event.title,
                    color = if (event.type == TraceEventType.EVENT) palette.onSurface else toneColor,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis,
                )

                if (event.subtitle.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(space = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (event.type == TraceEventType.EVENT) {
                                Icons.Rounded.Bolt
                            } else {
                                Icons.Rounded.BugReport
                            },
                            contentDescription = null,
                            tint = toneColor,
                            modifier = Modifier.size(size = 14.dp),
                        )
                        Text(
                            modifier = Modifier
                                .fillMaxWidth(),
                            text = event.subtitle,
                            color = palette.onSurfaceVariant,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                ) {
                    Text(
                        text = AppTraceFormat.time(epochMillis = event.timestampMillis),
                        color = palette.onSurfaceVariant,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .then(other = if (event.blockedMs?.let { true } == true) Modifier.weight(weight = 1f) else Modifier),
                    )

                    event.blockedMs?.let {
                        Text(
                            text = "$it ms",
                            color = palette.onSurfaceVariant,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .then(other = if (event.meta.isNotEmpty()) Modifier else Modifier.weight(weight = 1f)),
                        )
                    }
                    
                    Text(
                        text = event.meta,
                        color = palette.onSurfaceVariant,
                        fontSize = 12.sp,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(weight = 1f),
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

private val previewTraceEvent = TraceEvent(
    id = "ev-preview-1",
    type = TraceEventType.ANR,
    title = "Main Thread Blocked • Input dispatching timed out",
    subtitle = "com.apptrace.sample.HomeActivity",
    timestampMillis = 1_797_901_700_000L,
    blockedMs = 5140L,
)

@Preview(name = "EventFeedCard — Light", showBackground = true, widthDp = 390)
@Composable
private fun EventFeedCardLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        EventFeedCard(
            event = previewTraceEvent,
            palette = LocalAppTracePalette.current,
            isSeen = false,
            onClick = {},
        )
    }
}

@Preview(name = "EventFeedCard — Dark", showBackground = true, widthDp = 390)
@Composable
private fun EventFeedCardDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        EventFeedCard(
            event = previewTraceEvent.copy(type = TraceEventType.CRASH),
            palette = LocalAppTracePalette.current,
            isSeen = true,
            onClick = {},
        )
    }
}
