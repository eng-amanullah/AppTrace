package com.apptrace.core.ui.common

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    onConfirmClear: (dontAskAgain: Boolean) -> Unit,
) {
    var dontAskAgain by remember { mutableStateOf(false) }
    CommonBottomSheet(
        title = stringResource(R.string.apptrace_clear_feed_title),
        subtitle = "$apiCount API calls · $eventCount events",
        palette = palette,
        onDismissRequest = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = stringResource(R.string.apptrace_clear_feed_message),
                fontSize = 13.sp,
                color = palette.onSurfaceVariant,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { dontAskAgain = !dontAskAgain }
                    .padding(vertical = 4.dp),
            ) {
                Checkbox(
                    checked = dontAskAgain,
                    onCheckedChange = { dontAskAgain = it },
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.apptrace_dont_ask_again),
                    fontSize = 12.sp,
                    color = palette.onSurface,
                )
            }
            Spacer(Modifier.height(2.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                CommonOutlinedButton(
                    text = stringResource(R.string.apptrace_cancel),
                    palette = palette,
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                CommonButton(
                    text = stringResource(R.string.apptrace_clear),
                    palette = palette,
                    containerColor = palette.error,
                    contentColor = palette.onPrimary,
                    onClick = { onConfirmClear(dontAskAgain) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
