package com.apptrace.core.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Shared floating confirmation bottom sheet for clearing the AppTrace feed.
 * Checking "Don't ask again" only persists when the user actually presses Clear.
 */
@Composable
fun ClearFeedConfirmSheet(
    apiCount: Int,
    eventCount: Int,
    palette: AppTracePalette,
    onDismiss: () -> Unit,
    onConfirmClear: (doNotAskAgain: Boolean) -> Unit,
) {
    CommonBottomSheet(
        title = stringResource(id = R.string.apptrace_clear_feed_title),
        subtitle = stringResource(
            id = R.string.apptrace_counts_pair,
            pluralStringResource(
                id = R.plurals.apptrace_api_call_count,
                count = apiCount,
                apiCount,
            ),
            pluralStringResource(
                id = R.plurals.apptrace_event_count,
                count = eventCount,
                eventCount,
            ),
        ),
        palette = palette,
        onDismissRequest = onDismiss,
    ) {
        ClearFeedConfirmBottomSheetContent(
            palette = palette,
            onDismiss = onDismiss,
            onConfirmClear = onConfirmClear,
        )
    }
}

@Preview(name = "ClearFeedConfirmSheet — Light", showBackground = true, widthDp = 390, heightDp = 360)
@Composable
private fun ClearFeedConfirmSheetLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        ClearFeedConfirmSheet(
            apiCount = 12,
            eventCount = 4,
            palette = LocalAppTracePalette.current,
            onDismiss = {},
            onConfirmClear = {},
        )
    }
}
