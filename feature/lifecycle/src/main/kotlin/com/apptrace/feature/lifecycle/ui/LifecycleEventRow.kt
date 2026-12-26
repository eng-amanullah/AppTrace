package com.apptrace.feature.lifecycle.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.lifecycle.tracker.LifecycleEventEntry

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun LifecycleEventRow(
    entry: LifecycleEventEntry,
    formattedTime: String,
    palette: AppTracePalette,
    onClick: () -> Unit = {},
    onCopy: () -> Unit,
) {
    val badgeColor = when (entry.event) {
        "RESUMED" -> palette.success
        "DESTROYED" -> palette.error
        "PAUSED", "STOPPED" -> palette.warning
        else -> palette.primary
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(space = 10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onCopy,
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(
            text = entry.event,
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = badgeColor,
            maxLines = 1,
            modifier = Modifier
                .background(
                    color = badgeColor.copy(alpha = 0.12f),
                    shape = CircleShape,
                )
                .padding(horizontal = 8.dp, vertical = 3.dp),
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 2.dp),
            modifier = Modifier.weight(weight = 1f),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                val kindLabel = when (entry.kind) {
                    LifecycleEventEntry.KIND_FRAGMENT -> "FRG"
                    LifecycleEventEntry.KIND_SCREEN -> "SCR"
                    else -> "ACT"
                }
                Text(
                    text = kindLabel,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.onSurfaceVariant,
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .background(
                            color = palette.outlineVariant.copy(alpha = 0.35f),
                            shape = CircleShape,
                        )
                        .padding(horizontal = 6.dp, vertical = 1.dp),
                )
                Text(
                    text = entry.activityName,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(weight = 1f)
                        .padding(end = 8.dp),
                )
                Text(
                    text = formattedTime,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = palette.onSurfaceVariant,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = entry.fullName,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = palette.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(weight = 1f)
                        .padding(end = 8.dp),
                )
                if (entry.durationMs != null) {
                    Text(
                        text = "${entry.durationMs} ms",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Preview(name = "LifecycleEventRow — Light", showBackground = true, widthDp = 390)
@Composable
private fun LifecycleEventRowLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        LifecycleEventRow(
            entry = LifecycleEventEntry(2L, "CheckoutActivity", "com.apptrace.sample.CheckoutActivity", "PAUSED", 1_700_000_001_500L, durationMs = 4_230L),
            formattedTime = "10:15:01",
            palette = LocalAppTracePalette.current,
            onCopy = {},
        )
    }
}
