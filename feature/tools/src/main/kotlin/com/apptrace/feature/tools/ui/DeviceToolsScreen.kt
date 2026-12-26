package com.apptrace.feature.tools.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.ui.common.AppTraceMessageBus
import com.apptrace.core.ui.common.CommonWarningBottomSheet
import com.apptrace.core.ui.common.DeleteConfirmBottomSheet
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.feature.tools.devtools.BackgroundJobsRegistry
import com.apptrace.feature.tools.devtools.BugSnapshotBuilder
import com.apptrace.feature.tools.devtools.DeviceInfoCollector
import com.apptrace.feature.inspector.mvi.InspectorIntent

/**
 * On-device developer toolkit tab inside Device Studio:
 * - Device & Build Environment snapshot with one-tap report copy
 * - Deeplink / URI launcher with recent history
 * - Quick App Info & Clear Cache actions
 */
@Composable
fun DeviceToolsScreen(
    palette: AppTracePalette,
    onIntent: (intent: InspectorIntent) -> Unit,
) {
    val context = LocalContext.current
    val snapshot = remember(key1 = context) { DeviceInfoCollector.collect(context) }
    var deeplinkInput by remember { mutableStateOf(value = "") }
    var showClearCacheConfirm by remember { mutableStateOf(value = false) }
    var showRestartConfirm by remember { mutableStateOf(value = false) }
    val recentLinks = remember { mutableStateListOf<String>() }

    LazyColumn(
        contentPadding = PaddingValues(all = 16.dp),
        verticalArrangement = Arrangement.spacedBy(space = 16.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(color = palette.surface),
    ) {
        // 1. Device & Build Info
        item(key = "device_info_card") {
            Surface(
                shape = RoundedCornerShape(size = 12.dp),
                color = palette.surfaceContainerLow,
                border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(all = 14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "DEVICE & BUILD INFO",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.onSurfaceVariant,
                            letterSpacing = 0.6.sp,
                        )
                        TextButton(
                            onClick = {
                                onIntent(
                                    InspectorIntent.CopyText(
                                        label = "Device Report",
                                        text = snapshot.toReportText(),
                                    ),
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "Copy Report",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.primary,
                            )
                        }
                    }
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = palette.outlineVariant.copy(alpha = 0.6f),
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    SelectionContainer {
                        Column(verticalArrangement = Arrangement.spacedBy(space = 6.dp)) {
                            snapshot.entries.forEach { (label, value) ->
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 12.sp,
                                        color = palette.onSurfaceVariant,
                                        modifier = Modifier.padding(end = 12.dp),
                                    )
                                    Text(
                                        text = value,
                                        fontSize = 12.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Medium,
                                        color = palette.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Deeplink Launcher
        item(key = "deeplink_card") {
            Surface(
                shape = RoundedCornerShape(size = 12.dp),
                color = palette.surfaceContainerLow,
                border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 10.dp),
                    modifier = Modifier.padding(all = 14.dp),
                ) {
                    Text(
                        text = "DEEPLINK LAUNCHER",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.onSurfaceVariant,
                        letterSpacing = 0.6.sp,
                    )
                    OutlinedTextField(
                        value = deeplinkInput,
                        onValueChange = { deeplinkInput = it },
                        singleLine = true,
                        placeholder = {
                            Text(text = "myapp://product/42 or https://...", fontSize = 13.sp)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    val normalizedDeeplink = remember(key1 = deeplinkInput) {
                        DeviceInfoCollector.normalizeDeeplink(deeplinkInput)
                    }
                    Button(
                        onClick = {
                            val normalized = normalizedDeeplink ?: return@Button
                            runCatching {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(intent)
                                if (normalized !in recentLinks) {
                                    recentLinks.add(0, normalized)
                                    if (recentLinks.size > 5) recentLinks.removeAt(recentLinks.lastIndex)
                                }
                            }.onFailure { err ->
                                AppTraceMessageBus.show(
                                    text = "No activity found for URI: ${err.message}",
                                    isLong = true,
                                )
                            }
                        },
                        enabled = normalizedDeeplink != null,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primary,
                            contentColor = palette.onPrimary,
                            disabledContainerColor = palette.disabledContainerColor,
                            disabledContentColor = palette.disabledContentColor,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Launch Deeplink",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    if (recentLinks.isNotEmpty()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(state = rememberScrollState()),
                        ) {
                            recentLinks.forEach { link ->
                                Surface(
                                    shape = RoundedCornerShape(size = 8.dp),
                                    color = palette.surface,
                                    border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
                                    modifier = Modifier.clickable { deeplinkInput = link },
                                ) {
                                    Text(
                                        text = link,
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = palette.onSurface,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Quick App Actions
        item(key = "app_actions_card") {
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
                        text = "QUICK APP ACTIONS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.onSurfaceVariant,
                        letterSpacing = 0.6.sp,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Button(
                            onClick = {
                                runCatching {
                                    val intent = Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.fromParts("package", context.packageName, null),
                                    ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                                    context.startActivity(intent)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.surfaceContainer),
                            modifier = Modifier.weight(weight = 1f),
                        ) {
                            Text(
                                text = "App Info",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.onSurface,
                            )
                        }
                        Button(
                            onClick = { showClearCacheConfirm = true },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.errorSoft),
                            modifier = Modifier.weight(weight = 1f),
                        ) {
                            Text(
                                text = "Clear Cache",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.error,
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Button(
                            onClick = {
                                val md = BugSnapshotBuilder.buildMarkdown(
                                    deviceSnapshot = snapshot,
                                    logs = BugSnapshotBuilder.logsProvider(),
                                    events = BugSnapshotBuilder.eventsProvider(),
                                    jobs = BackgroundJobsRegistry.jobs.value,
                                )
                                onIntent(
                                    InspectorIntent.ShareFile(
                                        subject = "AppTrace Bug Snapshot",
                                        fileName = "apptrace-bug-snapshot.md",
                                        mimeType = AppTraceConstants.MIME_MARKDOWN,
                                        content = md,
                                    ),
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                            modifier = Modifier.weight(weight = 1f),
                        ) {
                            Text(
                                text = "Bug Snapshot",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.onPrimary,
                            )
                        }
                        Button(
                            onClick = { showRestartConfirm = true },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.warningSoft),
                            modifier = Modifier.weight(weight = 1f),
                        ) {
                            Text(
                                text = "Restart App",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.warning,
                            )
                        }
                    }
                }
            }
        }

        // 4. File & Cache Browser
        item(key = "file_browser_card") {
            FileBrowserSection(palette = palette)
        }

        // 5. Feature Flag / Config Overrides
        item(key = "feature_flags_card") {
            FeatureFlagsSection(palette = palette)
        }

        // 6. Layout Hierarchy Snapshot
        item(key = "layout_inspector_card") {
            LayoutInspectorSection(palette = palette, onIntent = onIntent)
        }

        // 7. Background Jobs
        item(key = "background_jobs_card") {
            BackgroundJobsSection(palette = palette)
        }
    }

    if (showClearCacheConfirm) {
        DeleteConfirmBottomSheet(
            title = "Clear app cache?",
            message = "This will delete all temporary files inside this app's internal cache directory.",
            confirmLabel = "Clear Cache",
            palette = palette,
            onConfirm = {
                showClearCacheConfirm = false
                val deleted = runCatching {
                    context.cacheDir?.listFiles()?.count { file ->
                        file.deleteRecursively()
                    } ?: 0
                }.getOrDefault(0)
                AppTraceMessageBus.show(text = "Cleared $deleted cache item(s)")
            },
            onDismissRequest = { showClearCacheConfirm = false },
        )
    }

    if (showRestartConfirm) {
        CommonWarningBottomSheet(
            title = "Restart app?",
            message = "The app process will close and relaunch from the start screen.",
            palette = palette,
            primaryLabel = "Restart",
            onPrimaryClick = {
                showRestartConfirm = false
                val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
                if (launch != null) {
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    context.startActivity(launch)
                    Runtime.getRuntime().exit(0)
                }
            },
            secondaryLabel = "Cancel",
            onDismissRequest = { showRestartConfirm = false },
        )
    }
}

@Preview(name = "DeviceToolsScreen — Light", showBackground = true, widthDp = 390, heightDp = 760)
@Composable
private fun DeviceToolsScreenLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        DeviceToolsScreen(palette = LocalAppTracePalette.current, onIntent = {})
    }
}

@Preview(name = "DeviceToolsScreen — Dark", showBackground = true, widthDp = 390, heightDp = 760)
@Composable
private fun DeviceToolsScreenDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        DeviceToolsScreen(palette = LocalAppTracePalette.current, onIntent = {})
    }
}
