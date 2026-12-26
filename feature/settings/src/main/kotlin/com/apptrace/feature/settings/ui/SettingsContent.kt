package com.apptrace.feature.settings.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.language.AppTraceLanguage
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonBottomSheet
import com.apptrace.core.ui.common.CommonButton
import com.apptrace.core.ui.extensions.labelResId
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceSettings
import com.apptrace.feature.settings.composable.ChoiceChipButton
import com.apptrace.feature.settings.composable.SegmentedSelector
import com.apptrace.feature.settings.composable.PermissionRationaleItem
import com.apptrace.feature.settings.composable.PermissionRequestBottomSheet
import com.apptrace.feature.settings.composable.SettingsActionRow
import com.apptrace.feature.settings.composable.SettingsSection
import com.apptrace.feature.settings.composable.SettingsSwitchRow
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.BubbleSize
import com.apptrace.domain.model.NetworkSimulationMode
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.navigation.DeviceStudioRoute
import com.apptrace.feature.settings.contract.SettingsEvent
import com.apptrace.feature.settings.contract.SettingsState
import java.util.Locale

private val lockDelayOptions = listOf(
    0 to "0s",
    30 to "30s",
    60 to "1m",
    300 to "5m",
    900 to "15m",
)

private val anrThresholdOptions = listOf(1, 2, 3, 5, 10)

private val logRetentionOptions = listOf(
    5 to "5m",
    15 to "15m",
    30 to "30m",
    60 to "1h",
    1_440 to "24h",
)

private fun formatRetentionLabel(minutes: Int): String = when {
    minutes >= 1_440 && minutes % 1_440 == 0 -> "${minutes / 1_440}d"
    minutes >= 60 && minutes % 60 == 0 -> "${minutes / 60}h"
    else -> "${minutes}m"
}

private fun formatDelayLabel(seconds: Int): String = when {
    seconds <= 0 -> "0s"
    seconds < 60 -> "${seconds}s"
    seconds % 60 == 0 -> "${seconds / 60} min"
    else -> "${seconds}s"
}

private fun formatRedactedHeaders(): String = AppTraceConstants.DEFAULT_REDACTED_HEADERS
    .joinToString(separator = ", ") { header ->
        header.split("-").joinToString(separator = "-") { part ->
            part.replaceFirstChar { ch -> ch.titlecase(locale = Locale.US) }
        }
    }

/**
 * Pure stateless UI for the Settings tab matching `AppTrace - Settings (Minimal)`.
 * Flat Android preference list grouped into uppercase sections with hairline dividers.
 */
@Composable
fun SettingsContent(
    settings: AppTraceSettings,
    uiState: SettingsState,
    palette: AppTracePalette,
    initialScrollIndex: Int = 0,
    initialScrollOffset: Int = 0,
    onScrollChanged: (index: Int, offset: Int) -> Unit = { _, _ -> },
    onEvent: (event: SettingsEvent) -> Unit,
    onIntent: (intent: InspectorIntent) -> Unit,
    onToggleBubble: (enabled: Boolean) -> Unit,
    onToggleBiometricLock: (enabled: Boolean) -> Unit,
    onNotificationAction: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
) {
    val dividerColor = palette.outlineVariant.copy(alpha = 0.6f)
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = initialScrollIndex,
        initialFirstVisibleItemScrollOffset = initialScrollOffset,
    )
    DisposableEffect(key1 = listState) {
        onDispose {
            onScrollChanged(
                listState.firstVisibleItemIndex,
                listState.firstVisibleItemScrollOffset,
            )
        }
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(bottom = 24.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(color = palette.surface),
    ) {
        // Appearance Group
        item {
            SettingsSection(
                title = stringResource(id = R.string.apptrace_settings_theme),
                palette = palette,
            ) {
                SettingsActionRow(
                    title = stringResource(id = R.string.apptrace_settings_theme),
                    subtitle = "Switch light or dark inspector UI",
                    palette = palette,
                    trailing = {
                        SegmentedSelector(
                            options = listOf(
                                AppTraceThemeMode.LIGHT to stringResource(id = AppTraceThemeMode.LIGHT.labelResId()),
                                AppTraceThemeMode.DARK to stringResource(id = AppTraceThemeMode.DARK.labelResId()),
                                AppTraceThemeMode.SYSTEM to stringResource(id = AppTraceThemeMode.SYSTEM.labelResId()),
                            ),
                            selected = settings.themeMode,
                            palette = palette,
                            onSelect = { mode ->
                                onIntent(
                                    InspectorIntent.UpdateSettings(
                                        transform = { cur -> cur.copy(themeMode = mode) },
                                    ),
                                )
                            },
                        )
                    },
                )

                SettingsActionRow(
                    title = stringResource(id = R.string.apptrace_settings_language),
                    subtitle = "Display language for AppTrace UI",
                    palette = palette,
                    trailing = {
                        SegmentedSelector(
                            options = AppTraceLanguage.entries.map { lang ->
                                lang to stringResource(id = lang.labelResId())
                            },
                            selected = settings.language,
                            palette = palette,
                            onSelect = { lang ->
                                onIntent(
                                    InspectorIntent.UpdateSettings(
                                        transform = { cur -> cur.copy(language = lang) },
                                    ),
                                )
                            },
                        )
                    },
                )

                SettingsSwitchRow(
                    title = "Compact Feed Density",
                    subtitle = "Condense rows to 1-line path + metrics",
                    checked = settings.compactFeedEnabled,
                    palette = palette,
                    onCheckedChange = { enabled ->
                        onIntent(
                            InspectorIntent.UpdateSettings(
                                transform = { cur -> cur.copy(compactFeedEnabled = enabled) },
                            ),
                        )
                    },
                )
            }
            HorizontalDivider(thickness = 1.dp, color = dividerColor)
        }

        // Permissions & Overlay Group
        item {
            SettingsSection(
                title = stringResource(id = R.string.apptrace_settings_permissions),
                palette = palette,
            ) {
                SettingsSwitchRow(
                    title = stringResource(id = R.string.apptrace_perm_notifications),
                    subtitle = "POST_NOTIFICATIONS • Live shade summary",
                    statusLabel = if (uiState.notifGranted) {
                        stringResource(id = R.string.apptrace_perm_allowed).uppercase(locale = Locale.US)
                    } else {
                        stringResource(id = R.string.apptrace_perm_off).uppercase(locale = Locale.US)
                    },
                    statusIsPositive = uiState.notifGranted,
                    checked = settings.persistentNotificationEnabled && uiState.notifGranted,
                    palette = palette,
                    onCheckedChange = { enabled ->
                        if (enabled && !uiState.notifGranted) {
                            onEvent(SettingsEvent.OpenNotificationPermissionSheet)
                        } else {
                            onIntent(
                                InspectorIntent.UpdateSettings(
                                    transform = { cur -> cur.copy(persistentNotificationEnabled = enabled) },
                                ),
                            )
                        }
                    },
                )

                val context = LocalContext.current
                val isInBubble = remember(key1 = context) {
                    generateSequence(context) { (it as? ContextWrapper)?.baseContext }
                        .any { it.javaClass.simpleName == "AppTraceBubbleActivity" }
                }
                if (!isInBubble) {
                val bubbleReady = uiState.notifGranted && uiState.overlayGranted
                SettingsSwitchRow(
                    title = stringResource(id = R.string.apptrace_settings_bubble),
                    subtitle = "Display over other apps (SYSTEM_ALERT_WINDOW)",
                    statusLabel = when {
                        bubbleReady -> stringResource(id = R.string.apptrace_perm_allowed).uppercase(locale = Locale.US)
                        !uiState.notifGranted && !uiState.overlayGranted -> "NEEDS PERMISSIONS"
                        !uiState.notifGranted -> "NEEDS NOTIFICATION"
                        else -> "NEEDS OVERLAY"
                    },
                    statusIsPositive = bubbleReady,
                    checked = settings.floatingBubbleEnabled && bubbleReady,
                    palette = palette,
                    onCheckedChange = onToggleBubble,
                )

                if (settings.floatingBubbleEnabled) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = stringResource(id = R.string.apptrace_settings_bubble_height),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.onSurface,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            BubbleSize.entries.forEach { size ->
                                ChoiceChipButton(
                                    label = stringResource(id = size.labelResId()),
                                    active = settings.bubbleSize == size,
                                    palette = palette,
                                    modifier = Modifier.weight(weight = 1f),
                                    onClick = {
                                        onIntent(
                                            InspectorIntent.UpdateSettings(
                                                transform = { cur -> cur.copy(bubbleSize = size) },
                                            ),
                                        )
                                    },
                                )
                            }
                        }
                        Text(
                            text = stringResource(id = R.string.apptrace_settings_bubble_note),
                            fontSize = 12.sp,
                            color = palette.onSurfaceVariant,
                        )
                    }
                    SettingsSwitchRow(
                        title = stringResource(id = R.string.apptrace_settings_auto_close_bubble),
                        subtitle = stringResource(id = R.string.apptrace_settings_auto_close_bubble_subtitle),
                        checked = settings.autoCloseBubbleOnTaskRemoved,
                        palette = palette,
                        onCheckedChange = { enabled ->
                            onIntent(
                                InspectorIntent.UpdateSettings(
                                    transform = { cur -> cur.copy(autoCloseBubbleOnTaskRemoved = enabled) },
                                ),
                            )
                        },
                    )
                }
                }
            }
            HorizontalDivider(thickness = 1.dp, color = dividerColor)
        }

        // Security & Biometrics Group
        item {
            SettingsSection(
                title = "Security & Biometrics",
                palette = palette,
            ) {
                SettingsSwitchRow(
                    title = stringResource(id = R.string.apptrace_settings_biometric_lock),
                    subtitle = "Require BiometricPrompt to open AppTrace",
                    checked = settings.biometricLockEnabled,
                    palette = palette,
                    onCheckedChange = onToggleBiometricLock,
                )

                if (settings.biometricLockEnabled) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.weight(weight = 1f)) {
                                Text(
                                    text = stringResource(id = R.string.apptrace_settings_lock_timeout),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.onSurface,
                                )
                                Text(
                                    text = "Grace period after leaving AppTrace",
                                    fontSize = 12.sp,
                                    color = palette.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = formatDelayLabel(seconds = settings.biometricGracePeriodSeconds),
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.primary,
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            lockDelayOptions.forEach { (seconds, label) ->
                                ChoiceChipButton(
                                    label = label,
                                    active = settings.biometricGracePeriodSeconds == seconds,
                                    palette = palette,
                                    useMonospace = true,
                                    modifier = Modifier.weight(weight = 1f),
                                    onClick = {
                                        onIntent(
                                            InspectorIntent.UpdateSettings(
                                                transform = { cur ->
                                                    cur.copy(biometricGracePeriodSeconds = seconds)
                                                },
                                            ),
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(thickness = 1.dp, color = dividerColor)
        }

        // Capture & Privacy Group
        item {
            SettingsSection(
                title = "Capture & Privacy",
                palette = palette,
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.weight(weight = 1f)) {
                            Text(
                                text = "ANR Watchdog Threshold",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.onSurface,
                            )
                            Text(
                                text = "Capture main thread stalls longer than",
                                fontSize = 12.sp,
                                color = palette.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = "${settings.anrThresholdMinutes}m",
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.primary,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        anrThresholdOptions.forEach { minutes ->
                            ChoiceChipButton(
                                label = "${minutes}m",
                                active = settings.anrThresholdMinutes == minutes,
                                palette = palette,
                                useMonospace = true,
                                modifier = Modifier.weight(weight = 1f),
                                onClick = {
                                    onIntent(
                                        InspectorIntent.UpdateSettings(
                                            transform = { cur ->
                                                cur.copy(anrThresholdMinutes = minutes)
                                            },
                                        ),
                                    )
                                },
                            )
                        }
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.weight(weight = 1f)) {
                            Text(
                                text = "Log Retention",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.onSurface,
                            )
                            Text(
                                text = "Keep cached logs & crashes across restarts, auto-clear after",
                                fontSize = 12.sp,
                                color = palette.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = formatRetentionLabel(minutes = settings.logRetentionMinutes),
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.primary,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(space = 6.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        logRetentionOptions.forEach { (minutes, label) ->
                            ChoiceChipButton(
                                label = label,
                                active = settings.logRetentionMinutes == minutes,
                                palette = palette,
                                useMonospace = true,
                                modifier = Modifier.weight(weight = 1f),
                                onClick = {
                                    onIntent(
                                        InspectorIntent.UpdateSettings(
                                            transform = { cur ->
                                                cur.copy(logRetentionMinutes = minutes)
                                            },
                                        ),
                                    )
                                },
                            )
                        }
                    }
                }

                SettingsSwitchRow(
                    title = "Redact Sensitive Headers",
                    subtitle = if (settings.redactSensitiveHeaders) {
                        "Masking ${formatRedactedHeaders()} on new requests"
                    } else {
                        "Showing raw values on new requests (${formatRedactedHeaders()})"
                    },
                    checked = settings.redactSensitiveHeaders,
                    palette = palette,
                    onCheckedChange = { enabled ->
                        onIntent(
                            InspectorIntent.UpdateSettings(
                                transform = { cur -> cur.copy(redactSensitiveHeaders = enabled) },
                            ),
                        )
                    },
                )

                SettingsSwitchRow(
                    title = stringResource(id = R.string.apptrace_settings_vibration),
                    subtitle = "Haptic alert on crash or ANR capture",
                    checked = settings.vibrateOnAlert,
                    palette = palette,
                    onCheckedChange = { enabled ->
                        onIntent(
                            InspectorIntent.UpdateSettings(
                                transform = { cur -> cur.copy(vibrateOnAlert = enabled) },
                            ),
                        )
                    },
                )

                SettingsSwitchRow(
                    title = stringResource(id = R.string.apptrace_settings_confirm_clear),
                    subtitle = "Clear feed immediately without confirmation",
                    checked = !settings.confirmBeforeClear,
                    palette = palette,
                    onCheckedChange = { skip ->
                        onIntent(
                            InspectorIntent.UpdateSettings(
                                transform = { cur -> cur.copy(confirmBeforeClear = !skip) },
                            ),
                        )
                    },
                )
            }
        }

        // Grouping Controls (collapsible card, collapsed by default, all 6 toggles default OFF)
        item(key = "settings_grouping_card") {
            var groupingExpanded by remember { mutableStateOf(value = false) }
            SettingsGroupingCard(
                settings = settings,
                isExpanded = groupingExpanded,
                palette = palette,
                onToggleExpanded = { groupingExpanded = !groupingExpanded },
                onIntent = onIntent,
            )
        }

        // Network Simulation Group
        item {
            SettingsSection(
                title = "Network Simulation",
                palette = palette,
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = "Throttle latency or simulate offline / 500 errors on every OkHttp call",
                        fontSize = 12.sp,
                        color = palette.onSurfaceVariant,
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        NetworkSimulationMode.entries.chunked(size = 3).forEach { rowModes ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                rowModes.forEach { mode ->
                                    ChoiceChipButton(
                                        label = mode.label,
                                        active = settings.networkSimulationMode == mode,
                                        palette = palette,
                                        modifier = Modifier.weight(weight = 1f),
                                        onClick = {
                                            onIntent(
                                                InspectorIntent.UpdateSettings(
                                                    transform = { cur -> cur.copy(networkSimulationMode = mode) },
                                                ),
                                            )
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
            HorizontalDivider(thickness = 1.dp, color = dividerColor)
        }

        // Developer Tools Group (On-Device Studio)
        item {
            SettingsSection(
                title = "AppTrace Device Studio",
                palette = palette,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onIntent(InspectorIntent.PushRoute(route = DeviceStudioRoute))
                        }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 2.dp),
                        modifier = Modifier
                            .weight(weight = 1f)
                            .padding(end = 12.dp),
                    ) {
                        Text(
                            text = "Open Device Studio",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.onSurface,
                        )
                        Text(
                            text = "Logcat, Memory Leaks & Live Profiler",
                            fontSize = 12.sp,
                            color = palette.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = "Open",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primary,
                    )
                }
            }
        }
    }

    if (uiState.showNotificationPermissionSheet) {
        PermissionRequestBottomSheet(
            title = stringResource(id = R.string.apptrace_perm_notifications),
            subtitle = "Required to show live network, crash, and ANR summaries",
            permissions = listOf(
                PermissionRationaleItem(
                    title = "Notifications (POST_NOTIFICATIONS)",
                    description = "Keeps a silent summary notification in the system tray so you can open AppTrace anytime.",
                ),
            ),
            actionLabel = stringResource(id = R.string.apptrace_action_allow),
            palette = palette,
            onAllowClick = onNotificationAction,
            onDismissRequest = { onEvent(SettingsEvent.DismissNotificationPermissionSheet) },
        )
    }

    if (uiState.showOverlayPermissionSheet) {
        val neededPermissions = buildList {
            if (!uiState.notifGranted) {
                add(
                    PermissionRationaleItem(
                        title = "Notifications (POST_NOTIFICATIONS)",
                        description = "Required to post the persistent floating inspector bubble and live updates.",
                    ),
                )
            }
            if (!uiState.overlayGranted) {
                add(
                    PermissionRationaleItem(
                        title = stringResource(id = R.string.apptrace_perm_overlay_why_title),
                        description = stringResource(id = R.string.apptrace_perm_overlay_why_body),
                    ),
                )
            }
        }
        PermissionRequestBottomSheet(
            title = stringResource(id = R.string.apptrace_perm_overlay),
            subtitle = stringResource(id = R.string.apptrace_perm_overlay_sheet_subtitle),
            permissions = neededPermissions,
            actionLabel = stringResource(id = R.string.apptrace_action_allow),
            palette = palette,
            onAllowClick = onOpenOverlaySettings,
            onDismissRequest = { onEvent(SettingsEvent.DismissOverlayPermissionSheet) },
        )
    }
}

@Preview(name = "SettingsContent — Light", showBackground = true, widthDp = 412, heightDp = 880)
@Composable
private fun SettingsContentLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        SettingsContent(
            settings = AppTraceSettings(
                themeMode = AppTraceThemeMode.LIGHT,
                compactFeedEnabled = true,
                biometricLockEnabled = true,
                biometricGracePeriodSeconds = 60,
            ),
            uiState = SettingsState(notifGranted = true, overlayGranted = false),
            palette = LocalAppTracePalette.current,
            onEvent = {},
            onIntent = {},
            onToggleBubble = {},
            onToggleBiometricLock = {},
            onNotificationAction = {},
            onOpenOverlaySettings = {},
        )
    }
}

@Preview(name = "SettingsContent — Dark", showBackground = true, widthDp = 412, heightDp = 880)
@Composable
private fun SettingsContentDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        SettingsContent(
            settings = AppTraceSettings(
                themeMode = AppTraceThemeMode.DARK,
                floatingBubbleEnabled = true,
                biometricLockEnabled = true,
                biometricGracePeriodSeconds = 300,
            ),
            uiState = SettingsState(notifGranted = true, overlayGranted = true),
            palette = LocalAppTracePalette.current,
            onEvent = {},
            onIntent = {},
            onToggleBubble = {},
            onToggleBiometricLock = {},
            onNotificationAction = {},
            onOpenOverlaySettings = {},
        )
    }
}
