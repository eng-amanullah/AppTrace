package com.apptrace.feature.tools.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.common.DeleteConfirmBottomSheet
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.tools.devtools.BackgroundJobsRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Device Tools section showing background jobs recorded via [BackgroundJobsRegistry].
 */
@Composable
internal fun BackgroundJobsSection(palette: AppTracePalette) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val jobs by BackgroundJobsRegistry.jobs.collectAsState()
    var showClearConfirm by remember { mutableStateOf(value = false) }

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
            jobs.forEach { job ->
                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                    Text(
                        text = "[${job.status}] ${job.name}",
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onSurface,
                    )
                    val detail = buildString {
                        append("retries: ${job.retryCount}")
                        job.lastError?.let { append(" • $it") }
                    }
                    Text(text = detail, fontSize = 11.sp, color = palette.onSurfaceVariant)
                }
            }
        }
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
