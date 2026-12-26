package com.apptrace.feature.lifecycle.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.extensions.animateScrollToCenter
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.lifecycle.tracker.ActivityLifecycleTracker
import kotlinx.coroutines.launch

/**
 * Horizontal pill filter row for Lifecycle events (`ALL`, `CREATED`, `RESUMED`, `PAUSED`,
 * `STOPPED`, `DESTROYED`), matching the HTTP method filter chip style (`GET`, `POST`, etc.).
 */
@Composable
internal fun LifecycleFilterRow(
    events: List<String>,
    activeEvent: String,
    listState: LazyListState,
    palette: AppTracePalette,
    eventCount: (String) -> Int,
    onSelectEvent: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()

    DisableSelection {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(color = palette.surface),
        ) {
            LazyRow(
                state = listState,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                modifier = modifier,
            ) {
                itemsIndexed(items = events) { idx, event ->
                    val count = eventCount(event)
                    val active = activeEvent == event
                    val color = eventAccentColor(event = event, palette = palette)
                    val label = if (event == "ALL") {
                        "${stringResource(id = R.string.apptrace_filter_all)} ($count)"
                    } else {
                        "$event ($count)"
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (active) {
                            color.copy(alpha = if (palette.isDark) 0.24f else 0.14f)
                        } else {
                            palette.surface
                        },
                        border = BorderStroke(
                            width = if (active) 1.3.dp else 1.dp,
                            color = if (active) color else palette.outlineVariant,
                        ),
                        modifier = Modifier
                            .clip(shape = CircleShape)
                            .clickable {
                                onSelectEvent(event)
                                scope.launch {
                                    listState.animateScrollToCenter(index = idx)
                                }
                            },
                    ) {
                        Text(
                            text = label,
                            color = if (active) color else palette.onSurfaceVariant,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            HorizontalDivider(
                thickness = 1.dp,
                color = palette.outlineVariant.copy(alpha = 0.5f),
            )
        }
    }
}

private fun eventAccentColor(
    event: String,
    palette: AppTracePalette,
): Color = when (event) {
    "CREATED", "RESUMED" -> palette.success
    "PAUSED", "STOPPED" -> palette.warning
    "DESTROYED" -> palette.error
    else -> palette.primary
}

@Preview(name = "LifecycleFilterRow — Light", showBackground = true, widthDp = 390)
@Composable
private fun LifecycleFilterRowLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        LifecycleFilterRow(
            events = ActivityLifecycleTracker.EVENTS,
            activeEvent = "RESUMED",
            listState = rememberLazyListState(),
            palette = LocalAppTracePalette.current,
            eventCount = { if (it == "ALL") 12 else 2 },
            onSelectEvent = {},
        )
    }
}

@Preview(name = "LifecycleFilterRow — Dark", showBackground = true, widthDp = 390)
@Composable
private fun LifecycleFilterRowDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        LifecycleFilterRow(
            events = ActivityLifecycleTracker.EVENTS,
            activeEvent = "DESTROYED",
            listState = rememberLazyListState(),
            palette = LocalAppTracePalette.current,
            eventCount = { if (it == "ALL") 12 else 2 },
            onSelectEvent = {},
        )
    }
}
