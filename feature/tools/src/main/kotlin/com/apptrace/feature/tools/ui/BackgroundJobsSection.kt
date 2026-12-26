package com.apptrace.feature.tools.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.common.AppTraceMessageBus
import com.apptrace.core.ui.common.DeleteConfirmBottomSheet
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.tools.devtools.BackgroundJobRecord
import com.apptrace.feature.tools.devtools.BackgroundJobsRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Device Tools section showing background jobs recorded via [BackgroundJobsRegistry].
 * Tapping any job opens [BackgroundJobDetailSheet] with full worker info and logs.
 */
@Composable
internal fun BackgroundJobsSection(palette: AppTracePalette) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val jobs by BackgroundJobsRegistry.jobs.collectAsState()
    var showClearConfirm by remember { mutableStateOf(value = false) }
    var selectedJob by remember { mutableStateOf<BackgroundJobRecord?>(value = null) }

    LaunchedEffect(key1 = context) {
        withContext(context = Dispatchers.IO) {
            BackgroundJobsRegistry.refreshFromSystem(context = context)
        }
    }

    ToolsSectionCard(title = "BACKGROUND JOBS", palette = palette) {
        Row(
            horizontalArrangement = Arrangement.End,
            modifier = Modifier.fillMaxWidth(),
        ) {
            TextButton(
                onClick = {
                    scope.launch {
                        withContext(context = Dispatchers.IO) {
                            BackgroundJobsRegistry.refreshFromSystem(context = context)
                        }
                    }
                },
            ) {
                Text(text = "Refresh", fontSize = 11.sp, color = palette.primary)
            }
            if (jobs.isNotEmpty()) {
                TextButton(onClick = { showClearConfirm = true }) {
                    Text(text = "Clear", fontSize = 11.sp, color = palette.error)
                }
            }
        }
        if (jobs.isEmpty()) {
            Text(
                text = "No active WorkManager or JobScheduler jobs detected.",
                fontSize = 12.sp,
                color = palette.onSurfaceVariant,
            )
        } else {
            jobs.forEachIndexed { index, job ->
                val statusColor = jobStatusColor(status = job.status, palette = palette)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedJob = job }
                        .padding(vertical = 8.dp),
                ) {
                    Column(modifier = Modifier.weight(weight = 1f)) {
                        Text(
                            text = "[${job.status}] ${job.name}",
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            color = statusColor,
                        )
                        val detail = buildString {
                            append(job.source)
                            append(" • retries: ${job.retryCount}")
                            if (job.logs.isNotEmpty()) append(" • ${job.logs.size} logs")
                            job.lastError?.takeIf { it.isNotBlank() }?.let { append(" • $it") }
                        }
                        Text(text = detail, fontSize = 11.sp, color = palette.onSurfaceVariant)
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "Open worker details",
                        tint = palette.onSurfaceVariant,
                        modifier = Modifier.size(size = 18.dp),
                    )
                }
                if (index < jobs.lastIndex) {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = palette.outlineVariant.copy(alpha = 0.4f),
                    )
                }
            }
        }
    }

    selectedJob?.let { currentSelected ->
        val latest = jobs.firstOrNull { it.id == currentSelected.id } ?: currentSelected
        BackgroundJobDetailSheet(
            job = latest,
            palette = palette,
            onCopyReport = { report ->
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                clipboard?.setPrimaryClip(ClipData.newPlainText("Background Job", report))
                AppTraceMessageBus.show(text = "Copied worker report")
            },
            onDismissRequest = { selectedJob = null },
        )
    }

    if (showClearConfirm) {
        DeleteConfirmBottomSheet(
            title = "Clear background jobs?",
            message = "This will remove all recorded background job entries from this session.",
            confirmLabel = "Clear",
            palette = palette,
            onConfirm = {
                showClearConfirm = false
                BackgroundJobsRegistry.clear()
            },
            onDismissRequest = { showClearConfirm = false },
        )
    }
}

@Preview(name = "BackgroundJobsSection — Light", showBackground = true)
@Composable
private fun BackgroundJobsSectionLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        BackgroundJobsSection(palette = LocalAppTracePalette.current)
    }
}
