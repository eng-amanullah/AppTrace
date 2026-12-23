package com.apptrace.core.ui.common

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTracePalette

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

@Composable
private fun ClearFeedConfirmBottomSheetContent(
    palette: AppTracePalette,
    onDismiss: () -> Unit,
    onConfirmClear: (dontAskAgain: Boolean) -> Unit,
) {
    var doNotAskAgain by remember { mutableStateOf(value = false) }

    Column(
        verticalArrangement = Arrangement.spacedBy(space = 12.dp)
    ) {
        Text(
            text = stringResource(id = R.string.apptrace_clear_feed_message),
            fontSize = 13.sp,
            color = palette.onSurfaceVariant,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { doNotAskAgain = !doNotAskAgain }
                .padding(vertical = 4.dp),
        ) {
            Checkbox(
                checked = doNotAskAgain,
                onCheckedChange = { doNotAskAgain = it },
            )

            Text(
                modifier = Modifier
                    .padding(start = 4.dp),
                text = stringResource(id = R.string.apptrace_dont_ask_again),
                fontSize = 12.sp,
                color = palette.onSurface,
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(space = 10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp),
        ) {
            CommonOutlinedButton(
                text = stringResource(id = R.string.apptrace_cancel),
                palette = palette,
                onClick = onDismiss,
                modifier = Modifier.weight(weight = 1f),
            )
            CommonButton(
                text = stringResource(id = R.string.apptrace_clear),
                palette = palette,
                containerColor = palette.error,
                contentColor = palette.onPrimary,
                onClick = { onConfirmClear(doNotAskAgain) },
                modifier = Modifier.weight(weight = 1f),
            )
        }
    }
}

/*
@Preview
@Composable
private fun Preview() {
    AppTraceTheme {
        ClearFeedConfirmBottomSheetContent(
            palette = AppTraceTheme.palette,
            onDismiss = {},
            onConfirmClear = {},
        )
    }
}*/
