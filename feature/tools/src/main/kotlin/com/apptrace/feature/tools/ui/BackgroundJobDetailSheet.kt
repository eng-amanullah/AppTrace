package com.apptrace.feature.tools.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.common.CommonBottomSheet
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.tools.devtools.BackgroundJobRecord
import com.apptrace.feature.tools.devtools.BackgroundJobStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Bottom sheet showing full worker info, metadata properties, and timestamped execution logs
 * for a selected [BackgroundJobRecord].
 */
@Composable
internal fun BackgroundJobDetailSheet(
    job: BackgroundJobRecord,
    palette: AppTracePalette,
    onCopyReport: (String) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val statusColor = jobStatusColor(status = job.status, palette = palette)
    val formattedTime = remember(key1 = job.updatedAtMillis) {
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date(job.updatedAtMillis))
    }
    val reportText = remember(key1 = job, key2 = formattedTime) {
        buildString {
            appendLine("Background Job: ${job.name}")
            appendLine("Source: ${job.source}")
            appendLine("ID: ${job.id}")
            appendLine("Status: ${job.status}")
            appendLine("Retries: ${job.retryCount}")
            appendLine("Updated: $formattedTime")
            job.lastError?.takeIf { it.isNotBlank() }?.let { appendLine("Last Error: $it") }
            if (job.details.isNotEmpty()) {
                appendLine()
                appendLine("Properties:")
                job.details.forEach { (k, v) -> appendLine("- $k: $v") }
            }
            if (job.logs.isNotEmpty()) {
                appendLine()
                appendLine("Worker Logs:")
                job.logs.forEach { appendLine(it) }
            }
        }
    }

    CommonBottomSheet(
        title = job.name,
        palette = palette,
        onDismissRequest = onDismissRequest,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(state = rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = job.status.name,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = statusColor,
                    modifier = Modifier
                        .clip(shape = RoundedCornerShape(size = 6.dp))
                        .background(color = statusColor.copy(alpha = 0.14f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
                Text(
                    text = job.source,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.primary,
                    modifier = Modifier
                        .clip(shape = RoundedCornerShape(size = 6.dp))
                        .background(color = palette.primary.copy(alpha = 0.12f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }

            SelectionContainer {
                Column(verticalArrangement = Arrangement.spacedBy(space = 6.dp)) {
                    JobDetailRow(label = "ID", value = job.id, palette = palette)
                    JobDetailRow(label = "Retries", value = job.retryCount.toString(), palette = palette)
                    JobDetailRow(label = "Updated", value = formattedTime, palette = palette)
                    job.lastError?.takeIf { it.isNotBlank() }?.let { err ->
                        JobDetailRow(
                            label = "Last Error",
                            value = err,
                            palette = palette,
                            valueColor = palette.error,
                        )
                    }
                }
            }

            if (job.details.isNotEmpty()) {
                HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant.copy(alpha = 0.6f))
                Text(
                    text = "WORKER INFO",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.onSurfaceVariant,
                )
                Surface(
                    shape = RoundedCornerShape(size = 10.dp),
                    color = palette.surfaceContainerLow,
                    border = BorderStroke(width = 1.dp, color = palette.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    SelectionContainer {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(space = 6.dp),
                            modifier = Modifier.padding(all = 12.dp),
                        ) {
                            job.details.forEach { (key, value) ->
                                JobDetailRow(label = key, value = value, palette = palette)
                            }
                        }
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant.copy(alpha = 0.6f))
            Text(
                text = "WORKER LOGS (${job.logs.size})",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = palette.onSurfaceVariant,
            )
            Surface(
                shape = RoundedCornerShape(size = 10.dp),
                color = palette.surfaceContainerLow,
                border = BorderStroke(width = 1.dp, color = palette.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                SelectionContainer {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                        modifier = Modifier.padding(all = 12.dp),
                    ) {
                        if (job.logs.isEmpty()) {
                            Text(
                                text = "No execution log entries recorded yet.",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = palette.onSurfaceVariant,
                            )
                        } else {
                            job.logs.forEach { logLine ->
                                Text(
                                    text = logLine,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp,
                                    color = palette.onSurface,
                                )
                            }
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            ) {
                TextButton(onClick = { onCopyReport(reportText) }) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(size = 16.dp).padding(end = 4.dp),
                    )
                    Text(
                        text = "Copy Report",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun JobDetailRow(
    label: String,
    value: String,
    palette: AppTracePalette,
    valueColor: Color = palette.onSurface,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(fraction = 0.34f),
        )
        Text(
            text = value,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            color = valueColor,
            modifier = Modifier.weight(weight = 1f),
        )
    }
}

internal fun jobStatusColor(
    status: BackgroundJobStatus,
    palette: AppTracePalette,
): Color = when (status) {
    BackgroundJobStatus.RUNNING -> palette.info
    BackgroundJobStatus.SUCCEEDED -> palette.success
    BackgroundJobStatus.FAILED -> palette.error
    BackgroundJobStatus.CANCELLED -> palette.warning
    BackgroundJobStatus.ENQUEUED -> palette.onSurfaceVariant
}

private val previewJob = BackgroundJobRecord(
    id = "wm_4f8b92c1",
    name = "SyncOrdersWorker",
    status = BackgroundJobStatus.RUNNING,
    retryCount = 1,
    source = "WorkManager",
    details = mapOf(
        "Work ID" to "4f8b92c1-12ab-4cd0-8f91",
        "State" to "RUNNING",
        "Run Attempts" to "1",
        "Tags" to "com.example.sync.SyncOrdersWorker",
    ),
    logs = listOf(
        "18:10:01.120 [ENQUEUED] attempts=0",
        "18:10:04.415 [RUNNING] attempts=1",
    ),
)

@Preview(name = "BackgroundJobDetailSheet — Light", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun BackgroundJobDetailSheetLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        BackgroundJobDetailSheet(
            job = previewJob,
            palette = LocalAppTracePalette.current,
            onCopyReport = {},
            onDismissRequest = {},
        )
    }
}
