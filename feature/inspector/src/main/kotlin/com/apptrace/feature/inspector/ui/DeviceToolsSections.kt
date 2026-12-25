package com.apptrace.feature.inspector.ui

import android.app.Activity
import android.content.ContextWrapper
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.common.AppTraceMessageBus
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.feature.inspector.devtools.AppFileBrowser
import com.apptrace.feature.inspector.devtools.BackgroundJobsRegistry
import com.apptrace.feature.inspector.devtools.FeatureFlagRegistry
import com.apptrace.feature.inspector.devtools.LayoutInspectorHelper
import com.apptrace.feature.inspector.mvi.InspectorIntent
import java.io.File

@Composable
internal fun FileBrowserSection(palette: AppTracePalette) {
    val context = LocalContext.current
    var rootIsCache by remember { mutableStateOf(value = true) }
    var refreshTick by remember { mutableIntStateOf(value = 0) }
    val rootDir = remember(key1 = context, key2 = rootIsCache) {
        if (rootIsCache) context.cacheDir else context.filesDir
    }
    var currentDir by remember(key1 = rootDir) { mutableStateOf(value = rootDir) }
    var previewTitle by remember { mutableStateOf<String?>(value = null) }
    var previewBody by remember { mutableStateOf<String?>(value = null) }
    val entries = remember(key1 = currentDir, key2 = refreshTick) {
        AppFileBrowser.listEntries(currentDir)
    }

    ToolsSectionCard(title = "FILE & CACHE BROWSER", palette = palette) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = { rootIsCache = true; previewTitle = null }) {
                Text(
                    text = "cacheDir",
                    fontSize = 12.sp,
                    fontWeight = if (rootIsCache) FontWeight.Bold else FontWeight.Normal,
                    color = if (rootIsCache) palette.primary else palette.onSurfaceVariant,
                )
            }
            TextButton(onClick = { rootIsCache = false; previewTitle = null }) {
                Text(
                    text = "filesDir",
                    fontSize = 12.sp,
                    fontWeight = if (!rootIsCache) FontWeight.Bold else FontWeight.Normal,
                    color = if (!rootIsCache) palette.primary else palette.onSurfaceVariant,
                )
            }
            if (currentDir.absolutePath != rootDir.absolutePath) {
                TextButton(
                    onClick = {
                        currentDir.parentFile?.let { currentDir = it }
                        previewTitle = null
                    },
                ) {
                    Text(text = "↑ Up", fontSize = 12.sp, color = palette.primary)
                }
            }
        }
        if (entries.isEmpty()) {
            Text(text = "Empty directory", fontSize = 12.sp, color = palette.onSurfaceVariant)
        } else {
            entries.take(25).forEach { entry ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val target = File(entry.absolutePath)
                            if (entry.isDirectory) {
                                currentDir = target
                                previewTitle = null
                            } else {
                                previewTitle = entry.name
                                previewBody = AppFileBrowser.readPreview(target)
                            }
                        }
                        .padding(vertical = 4.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = (if (entry.isDirectory) "📁 " else "📄 ") + entry.name,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            color = palette.onSurface,
                        )
                        if (!entry.isDirectory) {
                            Text(
                                text = AppFileBrowser.formatSize(entry.sizeBytes),
                                fontSize = 11.sp,
                                color = palette.onSurfaceVariant,
                            )
                        }
                    }
                    TextButton(
                        onClick = {
                            if (AppFileBrowser.deleteEntry(File(entry.absolutePath))) {
                                AppTraceMessageBus.show(text = "Deleted ${entry.name}")
                                refreshTick++
                                if (previewTitle == entry.name) {
                                    previewTitle = null
                                    previewBody = null
                                }
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text(text = "Delete", fontSize = 11.sp, color = palette.error)
                    }
                }
            }
        }
        if (previewTitle != null && previewBody != null) {
            HorizontalDivider(thickness = 1.dp, color = palette.outlineVariant.copy(alpha = 0.6f))
            Text(
                text = "Preview: $previewTitle",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.primary,
            )
            SelectionContainer {
                Text(
                    text = previewBody.orEmpty(),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = palette.onSurface,
                )
            }
        }
    }
}

@Composable
internal fun FeatureFlagsSection(palette: AppTracePalette) {
    val flags by FeatureFlagRegistry.flags.collectAsState()
    var newKey by remember { mutableStateOf(value = "") }
    var newVal by remember { mutableStateOf(value = "") }

    ToolsSectionCard(title = "FEATURE FLAGS / CONFIG OVERRIDES", palette = palette) {
        if (flags.isEmpty()) {
            Text(
                text = "Register flags via FeatureFlagRegistry or add an override below.",
                fontSize = 12.sp,
                color = palette.onSurfaceVariant,
            )
        } else {
            flags.forEach { flag ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = flag.key,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.onSurface,
                        )
                        Text(
                            text = if (flag.isOverridden) "Override: ${flag.effectiveValue}" else "Default: ${flag.defaultValue}",
                            fontSize = 11.sp,
                            color = if (flag.isOverridden) palette.primary else palette.onSurfaceVariant,
                        )
                    }
                    if (flag.isBoolean) {
                        val current = flag.effectiveValue.toBooleanStrictOrNull() ?: false
                        Switch(
                            checked = current,
                            onCheckedChange = { FeatureFlagRegistry.setOverride(flag.key, it.toString()) },
                        )
                    } else if (flag.isOverridden) {
                        TextButton(onClick = { FeatureFlagRegistry.clearOverride(flag.key) }) {
                            Text(text = "Reset", fontSize = 11.sp, color = palette.error)
                        }
                    }
                }
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            OutlinedTextField(
                value = newKey,
                onValueChange = { newKey = it },
                singleLine = true,
                placeholder = { Text(text = "flag_key", fontSize = 12.sp) },
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = newVal,
                onValueChange = { newVal = it },
                singleLine = true,
                placeholder = { Text(text = "true / value", fontSize = 12.sp) },
                modifier = Modifier.weight(1f),
            )
        }
        Button(
            onClick = {
                val key = newKey.trim()
                if (key.isNotEmpty()) {
                    FeatureFlagRegistry.setOverride(key, newVal.trim().ifEmpty { "true" })
                    newKey = ""
                    newVal = ""
                }
            },
            enabled = newKey.isNotBlank(),
            colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = "Apply Override", fontSize = 12.sp, color = palette.onPrimary)
        }
    }
}

@Composable
internal fun LayoutInspectorSection(
    palette: AppTracePalette,
    onIntent: (InspectorIntent) -> Unit,
) {
    val context = LocalContext.current
    var treeText by remember { mutableStateOf<String?>(value = null) }

    ToolsSectionCard(title = "LAYOUT HIERARCHY SNAPSHOT", palette = palette) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Button(
                onClick = {
                    val activity = generateSequence(context) { (it as? ContextWrapper)?.baseContext }
                        .filterIsInstance<Activity>()
                        .firstOrNull()
                    val root = activity?.window?.decorView
                    val nodes = LayoutInspectorHelper.captureTree(root)
                    treeText = if (nodes.isEmpty()) "No active window" else LayoutInspectorHelper.formatTree(nodes)
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.surfaceContainer),
                modifier = Modifier.weight(1f),
            ) {
                Text(text = "Capture Tree", fontSize = 12.sp, color = palette.onSurface)
            }
            if (treeText != null) {
                TextButton(
                    onClick = {
                        onIntent(InspectorIntent.CopyText(label = "Layout Tree", text = treeText.orEmpty()))
                    },
                ) {
                    Text(text = "Copy", fontSize = 12.sp, color = palette.primary)
                }
            }
        }
        if (treeText != null) {
            SelectionContainer {
                Text(
                    text = treeText.orEmpty(),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = palette.onSurface,
                )
            }
        }
    }
}

@Composable
internal fun BackgroundJobsSection(palette: AppTracePalette) {
    val jobs by BackgroundJobsRegistry.jobs.collectAsState()

    ToolsSectionCard(title = "BACKGROUND JOBS", palette = palette) {
        if (jobs.isEmpty()) {
            Text(
                text = "No jobs recorded. Forward WorkManager/job updates via BackgroundJobsRegistry.record().",
                fontSize = 12.sp,
                color = palette.onSurfaceVariant,
            )
        } else {
            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxWidth(),
            ) {
                TextButton(onClick = { BackgroundJobsRegistry.clear() }) {
                    Text(text = "Clear", fontSize = 11.sp, color = palette.error)
                }
            }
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
}

@Composable
internal fun ToolsSectionCard(
    title: String,
    palette: AppTracePalette,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(size = 12.dp),
        color = palette.surfaceContainerLow,
        border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 8.dp),
            modifier = Modifier.padding(all = 14.dp),
        ) {
            Text(
                text = title,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = palette.onSurfaceVariant,
                letterSpacing = 0.6.sp,
            )
            content()
        }
    }
}
