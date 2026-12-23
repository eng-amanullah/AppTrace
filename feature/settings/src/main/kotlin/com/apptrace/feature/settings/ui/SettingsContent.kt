package com.apptrace.feature.settings.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.language.AppTraceLanguage
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonBottomSheet
import com.apptrace.core.ui.common.CommonButton
import com.apptrace.core.ui.components.FilterPill
import com.apptrace.core.ui.extensions.labelResId
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceSettings
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.AppTraceInterfaceMode
import com.apptrace.domain.model.BubbleSize
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.settings.composable.PermissionRow
import com.apptrace.feature.settings.composable.SettingToggleRow
import com.apptrace.feature.settings.composable.SettingsCard
import com.apptrace.feature.settings.contract.SettingsEvent
import com.apptrace.feature.settings.contract.SettingsState

/**
 * Pure stateless UI for the Settings tab.
 * Receives [SettingsState] and emits [SettingsEvent].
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
    LazyColumn(
        contentPadding = PaddingValues(all = 16.dp),
        verticalArrangement = Arrangement.spacedBy(space = 12.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(color = palette.background),
    ) {
        item {
            SettingsCard(
                title = stringResource(id = R.string.apptrace_settings_language),
                palette = palette,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(space = 8.dp)) {
                    AppTraceLanguage.entries.forEach { lang ->
                        FilterPill(
                            label = stringResource(id = lang.labelResId()),
                            active = settings.language == lang,
                            activeColor = palette.primary,
                            activeTextColor = palette.onPrimary,
                            palette = palette,
                            onClick = {
                                onIntent(
                                    InspectorIntent.UpdateSettings(
                                        transform = { cur -> cur.copy(language = lang) },
                                    ),
                                )
                            },
                        )
                    }
                }
            }
        }

        item {
            SettingsCard(
                title = stringResource(id = R.string.apptrace_settings_theme),
                palette = palette,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(space = 8.dp)) {
                    AppTraceThemeMode.entries.forEach { mode ->
                        FilterPill(
                            label = stringResource(id = mode.labelResId()),
                            active = settings.themeMode == mode,
                            activeColor = palette.primary,
                            activeTextColor = palette.onPrimary,
                            palette = palette,
                            onClick = {
                                onIntent(
                                    InspectorIntent.UpdateSettings(
                                        transform = { cur -> cur.copy(themeMode = mode) },
                                    ),
                                )
                            },
                        )
                    }
                }
            }
        }

        item {
            SettingsCard(
                title = stringResource(id = R.string.apptrace_settings_interface),
                palette = palette,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(space = 8.dp)) {
                    AppTraceInterfaceMode.entries.forEach { mode ->
                        FilterPill(
                            label = stringResource(id = mode.labelResId()),
                            active = settings.interfaceMode == mode,
                            activeColor = palette.primary,
                            activeTextColor = palette.onPrimary,
                            palette = palette,
                            onClick = {
                                onIntent(
                                    InspectorIntent.UpdateSettings(
                                        transform = { cur -> cur.copy(interfaceMode = mode) },
                                    ),
                                )
                            },
                        )
                    }
                }
            }
        }

        item {
            SettingsCard(
                title = stringResource(id = R.string.apptrace_settings_preferences),
                palette = palette,
            ) {
                SettingToggleRow(
                    title = stringResource(id = R.string.apptrace_settings_bubble),
                    checked = settings.floatingBubbleEnabled,
                    palette = palette,
                    onCheckedChange = onToggleBubble,
                )
                if (settings.floatingBubbleEnabled) {
                    Column(verticalArrangement = Arrangement.spacedBy(space = 6.dp)) {
                        Text(
                            text = stringResource(id = R.string.apptrace_settings_bubble_height),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(space = 8.dp)) {
                            BubbleSize.entries.forEach { size ->
                                FilterPill(
                                    label = stringResource(id = size.labelResId()),
                                    active = settings.bubbleSize == size,
                                    activeColor = palette.primary,
                                    activeTextColor = palette.onPrimary,
                                    palette = palette,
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
                            fontSize = 11.sp,
                            color = palette.onSurfaceVariant,
                        )
                    }
                }
                SettingToggleRow(
                    title = stringResource(id = R.string.apptrace_settings_notification),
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
                SettingToggleRow(
                    title = stringResource(id = R.string.apptrace_settings_vibration),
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
                SettingToggleRow(
                    title = stringResource(id = R.string.apptrace_settings_confirm_clear),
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
                SettingToggleRow(
                    title = stringResource(id = R.string.apptrace_settings_biometric_lock),
                    checked = settings.biometricLockEnabled,
                    palette = palette,
                    onCheckedChange = onToggleBiometricLock,
                )
                if (settings.biometricLockEnabled) {
                    Column(verticalArrangement = Arrangement.spacedBy(space = 6.dp)) {
                        Text(
                            text = stringResource(id = R.string.apptrace_settings_lock_timeout),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(space = 8.dp)) {
                            val timeoutOptions = listOf(30, 120, 300)
                            timeoutOptions.forEach { timeout ->
                                val labelResId = when (timeout) {
                                    30 -> R.string.apptrace_lock_timeout_30s
                                    120 -> R.string.apptrace_lock_timeout_2m
                                    else -> R.string.apptrace_lock_timeout_5m
                                }
                                FilterPill(
                                    label = stringResource(id = labelResId),
                                    active = settings.biometricGracePeriodSeconds == timeout,
                                    activeColor = palette.primary,
                                    activeTextColor = palette.onPrimary,
                                    palette = palette,
                                    onClick = {
                                        onIntent(
                                            InspectorIntent.UpdateSettings(
                                                transform = { cur ->
                                                    cur.copy(
                                                        biometricGracePeriodSeconds = timeout,
                                                    )
                                                },
                                            ),
                                        )
                                    },
                                )
                            }
                        }
                        Text(
                            text = stringResource(id = R.string.apptrace_settings_biometric_lock_subtitle),
                            fontSize = 11.sp,
                            color = palette.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        item {
            SettingsCard(
                title = stringResource(id = R.string.apptrace_settings_permissions),
                palette = palette,
            ) {
                PermissionRow(
                    title = stringResource(id = R.string.apptrace_perm_notifications),
                    subtitle = stringResource(id = R.string.apptrace_perm_notifications_subtitle),
                    granted = uiState.notifGranted,
                    actionLabel = when {
                        uiState.notifGranted -> stringResource(id = R.string.apptrace_action_manage)
                        uiState.notifDeniedOnce -> stringResource(id = R.string.apptrace_action_open_settings)
                        else -> stringResource(id = R.string.apptrace_action_allow)
                    },
                    palette = palette,
                    onActionClick = onNotificationAction,
                )
                HorizontalDivider(color = palette.outlineVariant.copy(alpha = 0.5f))
                PermissionRow(
                    title = stringResource(id = R.string.apptrace_perm_overlay),
                    subtitle = stringResource(id = R.string.apptrace_perm_overlay_subtitle),
                    granted = uiState.overlayGranted,
                    actionLabel = if (uiState.overlayGranted) {
                        stringResource(id = R.string.apptrace_action_manage)
                    } else {
                        stringResource(id = R.string.apptrace_action_open_settings)
                    },
                    palette = palette,
                    onActionClick = { onEvent(SettingsEvent.OpenOverlayPermissionSheet) },
                )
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
                    fontSize = 13.sp,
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
                    fontSize = 13.sp,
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

@Preview(name = "SettingsContent — AppTrace", showBackground = true, widthDp = 412, heightDp = 760)
@Composable
private fun SettingsContentAppTracePreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        SettingsContent(
            settings = AppTraceSettings(),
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

@Preview(name = "SettingsContent — Chucker Classic", showBackground = true, widthDp = 412, heightDp = 760)
@Composable
private fun SettingsContentChuckerClassicPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        SettingsContent(
            settings = AppTraceSettings(
                floatingBubbleEnabled = true,
                interfaceMode = AppTraceInterfaceMode.CHUCKER_CLASSIC,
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
