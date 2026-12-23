package com.apptrace.feature.feed.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material3.Icon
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
import com.apptrace.core.format.AppTraceFormat
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonBadge
import com.apptrace.core.ui.components.AppTraceToneBadge
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.AppTraceTone
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.TraceEvent
import com.apptrace.domain.model.TraceEventType

@Composable
fun EventFeedCard(
    event: TraceEvent,
    palette: AppTracePalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSeen: Boolean = false,
    classicMode: Boolean = false,
) {
    val tone = when (event.type) {
        TraceEventType.CRASH -> AppTraceTone.ERROR
        TraceEventType.ANR -> AppTraceTone.WARNING
        TraceEventType.EVENT -> AppTraceTone.INFO
    }
    val fg = palette.toneFg(tone = tone)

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
                    text = event.secondaryLabel,
                    color = fg,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(weight = 0.22f),
                )
                Column(modifier = Modifier.weight(weight = 0.78f)) {
                    Text(
                        text = event.title,
                        color = if (event.type == TraceEventType.CRASH || event.type == TraceEventType.ANR) {
                            palette.warning
                        } else {
                            palette.onSurface
                        },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = event.meta,
                        color = palette.onSurfaceVariant,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    Text(
                        text = AppTraceFormat.time(epochMillis = event.timestampMillis),
                        color = palette.onSurfaceVariant,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(top = 4.dp),
                    )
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
                            text = event.title,
                            color = palette.onSurface,
                            fontSize = 12.sp,
                            fontWeight = if (isSeen) FontWeight.Normal else FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (event.subtitle.isNotEmpty()) {
                            Text(
                                text = event.subtitle,
                                color = palette.onSurfaceVariant,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = event.meta,
                                color = palette.onSurfaceVariant,
                                fontSize = 11.sp,
                            )
                            Text(
                                text = AppTraceFormat.time(epochMillis = event.timestampMillis),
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

        // Top-right floating badges (half inside, half outside card border)
        Row(
            horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(alignment = Alignment.TopEnd)
                .offset(x = (-12).dp, y = (-12).dp),
        ) {
            CommonBadge(
                text = event.secondaryLabel,
                contentColor = palette.onSurfaceVariant,
                containerColor = palette.surface,
                borderColor = palette.outlineVariant,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                horizontalPadding = 6.dp,
            )
            AppTraceToneBadge(label = event.type.badgeLabel, tone = tone, palette = palette)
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

private val previewCrashEvent = TraceEvent(
    id = "preview-crash-1",
    type = TraceEventType.CRASH,
    title = "java.lang.IllegalStateException: State invalid",
    subtitle = "CheckoutActivity",
    meta = "Uncaught Exception",
    timestampMillis = 1_700_000_000_000L,
)

@Preview(name = "EventFeedCard — Light", showBackground = true, widthDp = 390)
@Composable
private fun EventFeedCardLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        EventFeedCard(
            event = previewCrashEvent,
            palette = LocalAppTracePalette.current,
            onClick = {},
            modifier = Modifier.padding(all = 12.dp),
        )
    }
}

@Preview(name = "EventFeedCard — Dark", showBackground = true, widthDp = 390)
@Composable
private fun EventFeedCardDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        EventFeedCard(
            event = previewCrashEvent.copy(
                type = TraceEventType.ANR,
                title = "Main Thread Blocked (5.2s)",
                blockedMs = 5_200L,
            ),
            palette = LocalAppTracePalette.current,
            onClick = {},
            modifier = Modifier.padding(all = 12.dp),
        )
    }
}
