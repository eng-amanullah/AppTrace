package com.apptrace.feature.lifecycle.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.common.CommonBottomSheet
import com.apptrace.core.ui.common.CommonButton
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.lifecycle.tracker.LifecycleEventEntry

/**
 * Detail bottom sheet for a captured [LifecycleEventEntry] with full class/screen metadata
 * and a copy action.
 */
@Composable
internal fun LifecycleEventDetailSheet(
    entry: LifecycleEventEntry,
    formattedTime: String,
    palette: AppTracePalette,
    onCopy: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    CommonBottomSheet(
        title = entry.activityName,
        subtitle = "${entry.kind} • ${entry.event}",
        palette = palette,
        onDismissRequest = onDismissRequest,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(space = 10.dp)) {
            SelectionContainer {
                Column(verticalArrangement = Arrangement.spacedBy(space = 8.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(space = 2.dp)) {
                        Text(
                            text = "Full Name",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.onSurfaceVariant,
                        )
                        Text(
                            text = entry.fullName,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = palette.onSurface,
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(space = 2.dp)) {
                        Text(
                            text = "Timestamp",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.onSurfaceVariant,
                        )
                        Text(
                            text = formattedTime,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = palette.onSurface,
                        )
                    }
                    if (entry.durationMs != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(space = 2.dp)) {
                            Text(
                                text = "Foreground Duration",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.onSurfaceVariant,
                            )
                            Text(
                                text = "${entry.durationMs} ms",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                color = palette.onSurface,
                            )
                        }
                    }
                }
            }
            CommonButton(
                text = "Copy Details",
                palette = palette,
                onClick = onCopy,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
            )
        }
    }
}

private val previewDetailEntry = LifecycleEventEntry(
    id = 1L,
    activityName = "MainActivity",
    fullName = "com.example.app.ui.main.MainActivity",
    event = "STOPPED",
    timestampMillis = 1_700_000_002_000L,
    durationMs = 4_250L,
    kind = LifecycleEventEntry.KIND_ACTIVITY,
)

@Preview(name = "LifecycleEventDetailSheet — Light", showBackground = true, widthDp = 390, heightDp = 380)
@Composable
private fun LifecycleEventDetailSheetLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        LifecycleEventDetailSheet(
            entry = previewDetailEntry,
            formattedTime = "14:22:18.412",
            palette = LocalAppTracePalette.current,
            onCopy = {},
            onDismissRequest = {},
        )
    }
}

@Preview(name = "LifecycleEventDetailSheet — Dark", showBackground = true, widthDp = 390, heightDp = 380)
@Composable
private fun LifecycleEventDetailSheetDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        LifecycleEventDetailSheet(
            entry = previewDetailEntry,
            formattedTime = "14:22:18.412",
            palette = LocalAppTracePalette.current,
            onCopy = {},
            onDismissRequest = {},
        )
    }
}
