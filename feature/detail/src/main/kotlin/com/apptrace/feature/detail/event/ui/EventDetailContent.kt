package com.apptrace.feature.detail.event.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonCard
import com.apptrace.core.ui.common.CommonScaffold
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.TraceEvent
import com.apptrace.feature.detail.event.composable.PlainCodeBlock
import com.apptrace.feature.detail.event.contract.EventDetailState
import com.apptrace.feature.detail.event.contract.EventDetailEvent
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.utils.PreviewSampleData

/**
 * Pure stateless UI for the Event Detail screen.
 * Receives [EventDetailState] and emits [EventDetailEvent].
 */
@Composable
fun EventDetailContent(
    event: TraceEvent,
    state: EventDetailState,
    palette: AppTracePalette,
    onEvent: (EventDetailEvent) -> Unit,
    onIntent: (InspectorIntent) -> Unit,
) {
    CommonScaffold(
        title = event.type.badgeLabel,
        subtitle = event.meta.takeIf { it.isNotBlank() },
        palette = palette,
        onBackClick = {
            onEvent(
                EventDetailEvent.Close(onIntent = onIntent),
            )
        },
        actions = {
            IconButton(
                onClick = {
                    onEvent(
                        EventDetailEvent.Share(
                            event = event,
                            onIntent = onIntent,
                        ),
                    )
                },
                enabled = state.canShare,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = stringResource(id = R.string.apptrace_action_share),
                    tint = palette.onSurface.copy(alpha = if (state.canShare) 1f else 0.35f),
                )
            }
        },
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(all = 16.dp),
            verticalArrangement = Arrangement.spacedBy(space = 10.dp),
            modifier = Modifier
                .fillMaxSize()
                .background(color = palette.background)
                .padding(paddingValues = innerPadding),
        ) {
            item {
                CommonCard(
                    title = stringResource(id = R.string.apptrace_detail_summary),
                    palette = palette,
                ) {
                    Text(
                        text = event.title,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = palette.onSurface,
                    )
                    if (event.subtitle.isNotEmpty()) {
                        Text(
                            text = event.subtitle,
                            fontSize = 12.sp,
                            color = palette.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    val blockedMs = event.blockedMs
                    if (blockedMs != null) {
                        Text(
                            text = stringResource(id = R.string.apptrace_detail_blocked_ms, blockedMs),
                            fontSize = 12.sp,
                            color = palette.warning,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }
            if (!event.details.isNullOrBlank()) {
                item {
                    CommonCard(
                        title = stringResource(id = R.string.apptrace_detail_details),
                        palette = palette,
                    ) {
                        PlainCodeBlock(
                            text = event.details.orEmpty(),
                            palette = palette,
                        )
                    }
                }
            }
            if (!event.stackTrace.isNullOrBlank()) {
                item {
                    CommonCard(
                        title = stringResource(id = R.string.apptrace_detail_stack_trace),
                        palette = palette,
                        trailing = {
                            IconButton(
                                onClick = {
                                    onEvent(
                                        EventDetailEvent.CopyStackTrace(
                                            stackTrace = event.stackTrace.orEmpty(),
                                            onIntent = onIntent,
                                        ),
                                    )
                                },
                                modifier = Modifier.size(size = 28.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = stringResource(id = R.string.apptrace_action_copy),
                                    tint = palette.primary,
                                    modifier = Modifier.size(size = 16.dp),
                                )
                            }
                        },
                    ) {
                        PlainCodeBlock(
                            text = event.stackTrace.orEmpty(),
                            palette = palette,
                        )
                    }
                }
            }
        }
    }
}

@Preview(
    name = "EventDetailContent — Crash Light",
    showBackground = true,
    widthDp = 412,
    heightDp = 760,
)
@Composable
private fun EventDetailContentLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        EventDetailContent(
            event = PreviewSampleData.crashEvent,
            state = EventDetailState(
                shareText = PreviewSampleData.crashEvent.toShareText(),
                canShare = true,
            ),
            palette = LocalAppTracePalette.current,
            onEvent = {},
            onIntent = {},
        )
    }
}

@Preview(
    name = "EventDetailContent — Crash Dark",
    showBackground = true,
    widthDp = 412,
    heightDp = 760,
)
@Composable
private fun EventDetailContentDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        EventDetailContent(
            event = PreviewSampleData.crashEvent,
            state = EventDetailState(
                shareText = PreviewSampleData.crashEvent.toShareText(),
                canShare = true,
            ),
            palette = LocalAppTracePalette.current,
            onEvent = {},
            onIntent = {},
        )
    }
}
