package com.apptrace.feature.settings.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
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
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.BubbleSize
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.navigation.DeviceStudioRoute
import com.apptrace.feature.inspector.navigation.SecurityPermissionsRoute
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
    onEvent: (SettingsEvent) -> Unit,
    onIntent: (InspectorIntent) -> Unit,
    onToggleBubble: (Boolean) -> Unit,
    onToggleBiometricLock: (Boolean) -> Unit,
    onNotificationAction: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
) {
    val dividerColor = palette.outlineVariant.copy(alpha = 0.6f)

    LazyColumn(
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
                    actionLinkLabel = if (!uiState.notifGranted) {
                        if (uiState.notifDeniedOnce) {
                            stringResource(id = R.string.apptrace_action_open_settings)
                        } else {
                            stringResource(id = R.string.apptrace_action_allow)
                        }
                    } else {
                        null
                    },
                    onActionLinkClick = onNotificationAction,
                    checked = settings.persistentNotificationEnabled,
                    palette = palette,
                    onCheckedChange = { enabled ->
                        onIntent(
                            InspectorIntent.UpdateSettings(
                                transform = { cur -> cur.copy(persistentNotificationEnabled = enabled) },
                            ),
                        )
                    },
                )

                val context = LocalContext.current
                val isInBubble = remember(key1 = context) {
                    generateSequence(context) { (it as? ContextWrapper)?.baseContext }
                        .any { it.javaClass.simpleName == "AppTraceBubbleActivity" }
                }
                if (!isInBubble) {
                SettingsSwitchRow(
                    title = stringResource(id = R.string.apptrace_settings_bubble),
                    subtitle = "Display over other apps (SYSTEM_ALERT_WINDOW)",
                    statusLabel = if (uiState.overlayGranted) {
                        stringResource(id = R.string.apptrace_perm_allowed).uppercase(locale = Locale.US)
                    } else {
                        "NEEDS OVERLAY"
                    },
                    statusIsPositive = uiState.overlayGranted,
                    actionLinkLabel = if (!uiState.overlayGranted) {
                        "Grant overlay permission"
                    } else {
                        null
                    },
                    onActionLinkClick = {
                        onIntent(InspectorIntent.PushRoute(SecurityPermissionsRoute))
                    },
                    checked = settings.floatingBubbleEnabled,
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

                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = "Redacted Headers",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onSurface,
                    )
                    Text(
                        text = formatRedactedHeaders(),
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        color = palette.onSurfaceVariant,
                    )
                }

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

    if (uiState.showOverlayPermissionSheet) {
        CommonBottomSheet(
            title = stringResource(id = R.string.apptrace_perm_overlay),
            subtitle = stringResource(id = R.string.apptrace_perm_overlay_sheet_subtitle),
            palette = palette,
            onDismissRequest = { onEvent(SettingsEvent.DismissOverlayPermissionSheet) },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(space = 10.dp)) {
                Text(
                    text = stringResource(id = R.string.apptrace_perm_overlay_why_title),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = palette.onSurface,
                )
                Text(
                    text = stringResource(id = R.string.apptrace_perm_overlay_why_body),
                    fontSize = 12.sp,
                    color = palette.onSurfaceVariant,
                )
                Text(
                    text = stringResource(id = R.string.apptrace_perm_overlay_how_title),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = palette.onSurface,
                )
                Text(
                    text = stringResource(id = R.string.apptrace_perm_overlay_how_body),
                    fontSize = 12.sp,
                    color = palette.onSurfaceVariant,
                )
                CommonButton(
                    text = stringResource(id = R.string.apptrace_action_open_settings),
                    palette = palette,
                    onClick = onOpenOverlaySettings,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    palette: AppTracePalette,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
    ) {
        Text(
            text = title.uppercase(locale = Locale.US),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
            color = palette.primary,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 6.dp),
        )
        content()
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String,
    palette: AppTracePalette,
    trailing: @Composable () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Column(modifier = Modifier.weight(weight = 1f)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.onSurface,
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = palette.onSurfaceVariant,
            )
        }
        trailing()
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    palette: AppTracePalette,
    onCheckedChange: (Boolean) -> Unit,
    statusLabel: String? = null,
    statusIsPositive: Boolean = true,
    actionLinkLabel: String? = null,
    onActionLinkClick: (() -> Unit)? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 2.dp),
            modifier = Modifier.weight(weight = 1f),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
            ) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.onSurface,
                )
                if (statusLabel != null) {
                    Text(
                        text = statusLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (statusIsPositive) palette.success else palette.warning,
                    )
                }
            }
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = palette.onSurfaceVariant,
            )
            if (actionLinkLabel != null && onActionLinkClick != null) {
                TextButton(
                    onClick = onActionLinkClick,
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = actionLinkLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primary,
                    )
                }
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

@Composable
private fun <T> SegmentedSelector(
    options: List<Pair<T, String>>,
    selected: T,
    palette: AppTracePalette,
    onSelect: (T) -> Unit,
) {
    val shape = RoundedCornerShape(size = 8.dp)
    Surface(
        shape = shape,
        color = palette.surface,
        border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
    ) {
        Row(modifier = Modifier.clip(shape = shape)) {
            options.forEach { (value, label) ->
                val active = value == selected
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .background(color = if (active) palette.primary else palette.surface)
                        .clickable { onSelect(value) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (active) palette.onPrimary else palette.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun ChoiceChipButton(
    label: String,
    active: Boolean,
    palette: AppTracePalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    useMonospace: Boolean = false,
) {
    val shape = RoundedCornerShape(size = 8.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(shape = shape)
            .background(color = if (active) palette.primary else palette.surface)
            .border(
                width = 1.dp,
                color = if (active) palette.primary else palette.outlineVariant,
                shape = shape,
            )
            .clickable { onClick() }
            .padding(vertical = 6.dp, horizontal = 4.dp),
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontFamily = if (useMonospace) FontFamily.Monospace else FontFamily.Default,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            color = if (active) palette.onPrimary else palette.onSurfaceVariant,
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
