package com.apptrace.feature.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.apptrace.core.language.AppTraceLanguage
import com.apptrace.core.ui.R
import com.apptrace.core.ui.permissions.AppTracePermissionUtils
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.BubbleSize
import com.apptrace.domain.model.FloatingMode
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.mvi.InspectorState
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTone
import com.apptrace.core.ui.components.AppTraceToneBadge
import com.apptrace.core.ui.components.FilterPill
import com.apptrace.core.ui.common.CommonButton
import com.apptrace.core.ui.common.CommonCard
import com.apptrace.core.ui.common.CommonOutlinedButton

/**
 * Standalone Settings tab module (`:feature:settings`).
 */
@Composable
fun SettingsTab(
    state: InspectorState,
    palette: AppTracePalette,
    onIntent: (InspectorIntent) -> Unit,
) {
    val s = state.settings
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var notifGranted by remember { mutableStateOf(AppTracePermissionUtils.hasNotificationPermission(context)) }
    var overlayGranted by remember { mutableStateOf(AppTracePermissionUtils.canDrawOverlays(context)) }
    var notifDeniedOnce by remember { mutableStateOf(false) }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        notifGranted = granted && AppTracePermissionUtils.hasNotificationPermission(context)
        if (!granted) {
            notifDeniedOnce = true
        }
    }

    // Re-check permissions every time user returns from Android system Settings
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notifGranted = AppTracePermissionUtils.hasNotificationPermission(context)
                overlayGranted = AppTracePermissionUtils.canDrawOverlays(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        item {
            SettingsCard(title = stringResource(R.string.apptrace_settings_language), palette = palette) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppTraceLanguage.entries.forEach { lang ->
                        FilterPill(
                            label = lang.displayName,
                            active = s.language == lang,
                            activeColor = palette.primary,
                            activeTextColor = palette.onPrimary,
                            palette = palette,
                            onClick = { onIntent(InspectorIntent.UpdateSettings { it.copy(language = lang) }) },
                        )
                    }
                }
            }
        }

        item {
            SettingsCard(title = stringResource(R.string.apptrace_settings_theme), palette = palette) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppTraceThemeMode.entries.forEach { mode ->
                        FilterPill(
                            label = mode.label,
                            active = s.themeMode == mode,
                            activeColor = palette.primary,
                            activeTextColor = palette.onPrimary,
                            palette = palette,
                            onClick = { onIntent(InspectorIntent.UpdateSettings { it.copy(themeMode = mode) }) },
                        )
                    }
                }
            }
        }

        item {
            SettingsCard(title = stringResource(R.string.apptrace_settings_preferences), palette = palette) {
                SettingToggleRow(
                    title = stringResource(R.string.apptrace_settings_compact),
                    checked = s.compactDensity,
                    palette = palette,
                    onCheckedChange = { onIntent(InspectorIntent.UpdateSettings { cur -> cur.copy(compactDensity = it) }) },
                )
                SettingToggleRow(
                    title = stringResource(R.string.apptrace_settings_bubble),
                    checked = s.floatingBubbleEnabled,
                    palette = palette,
                    onCheckedChange = { enable ->
                        if (!enable) {
                            onIntent(InspectorIntent.UpdateSettings { cur -> cur.copy(floatingBubbleEnabled = false) })
                        } else {
                            val hasNotif = AppTracePermissionUtils.hasNotificationPermission(context)
                            val hasOverlay = AppTracePermissionUtils.canDrawOverlays(context)
                            when {
                                !hasNotif -> {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notifDeniedOnce) {
                                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        AppTracePermissionUtils.openNotificationSettings(context)
                                    }
                                }
                                !hasOverlay -> {
                                    AppTracePermissionUtils.openOverlaySettings(context)
                                }
                                else -> {
                                    onIntent(
                                        InspectorIntent.UpdateSettings { cur ->
                                            cur.copy(
                                                floatingBubbleEnabled = true,
                                                floatingMode = FloatingMode.SYSTEM_BUBBLE,
                                            )
                                        },
                                    )
                                }
                            }
                        }
                    },
                )
                if (s.floatingBubbleEnabled) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Bubble Height",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BubbleSize.entries.forEach { size ->
                                FilterPill(
                                    label = size.label,
                                    active = s.bubbleSize == size,
                                    activeColor = palette.primary,
                                    activeTextColor = palette.onPrimary,
                                    palette = palette,
                                    onClick = { onIntent(InspectorIntent.UpdateSettings { cur -> cur.copy(bubbleSize = size) }) },
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.apptrace_settings_bubble_note),
                            fontSize = 11.sp,
                            color = palette.onSurfaceVariant,
                        )
                    }
                }
                SettingToggleRow(
                    title = stringResource(R.string.apptrace_settings_notification),
                    checked = s.persistentNotificationEnabled,
                    palette = palette,
                    onCheckedChange = { onIntent(InspectorIntent.UpdateSettings { cur -> cur.copy(persistentNotificationEnabled = it) }) },
                )
                SettingToggleRow(
                    title = stringResource(R.string.apptrace_settings_vibration),
                    checked = s.vibrateOnAlert,
                    palette = palette,
                    onCheckedChange = { onIntent(InspectorIntent.UpdateSettings { cur -> cur.copy(vibrateOnAlert = it) }) },
                )
                SettingToggleRow(
                    title = stringResource(R.string.apptrace_settings_confirm_clear),
                    checked = !s.confirmBeforeClear,
                    palette = palette,
                    onCheckedChange = { skip ->
                        onIntent(InspectorIntent.UpdateSettings { cur -> cur.copy(confirmBeforeClear = !skip) })
                    },
                )
            }
        }

        item {
            SettingsCard(title = stringResource(R.string.apptrace_settings_permissions), palette = palette) {
                PermissionRow(
                    title = stringResource(R.string.apptrace_perm_notifications),
                    subtitle = stringResource(R.string.apptrace_perm_notifications_subtitle),
                    granted = notifGranted,
                    actionLabel = when {
                        notifGranted -> stringResource(R.string.apptrace_action_manage)
                        notifDeniedOnce -> stringResource(R.string.apptrace_action_open_settings)
                        else -> stringResource(R.string.apptrace_action_allow)
                    },
                    palette = palette,
                    onActionClick = {
                        when {
                            notifGranted -> AppTracePermissionUtils.openNotificationSettings(context)
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notifDeniedOnce ->
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            else -> AppTracePermissionUtils.openNotificationSettings(context)
                        }
                    },
                )
                HorizontalDivider(color = palette.outlineVariant.copy(alpha = 0.5f))
                PermissionRow(
                    title = stringResource(R.string.apptrace_perm_overlay),
                    subtitle = stringResource(R.string.apptrace_perm_overlay_subtitle),
                    granted = overlayGranted,
                    actionLabel = if (overlayGranted) {
                        stringResource(R.string.apptrace_action_manage)
                    } else {
                        stringResource(R.string.apptrace_action_open_settings)
                    },
                    palette = palette,
                    onActionClick = { AppTracePermissionUtils.openOverlaySettings(context) },
                )
            }
        }
    }
}

@Composable
private fun PermissionRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    actionLabel: String,
    palette: AppTracePalette,
    onActionClick: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = palette.onSurface)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, fontSize = 11.sp, color = palette.onSurfaceVariant)
            }
            Spacer(Modifier.width(8.dp))
            AppTraceToneBadge(
                label = if (granted) stringResource(R.string.apptrace_perm_allowed) else stringResource(R.string.apptrace_perm_off),
                tone = if (granted) AppTraceTone.SUCCESS else AppTraceTone.WARNING,
                palette = palette,
            )
        }
        if (granted) {
            CommonOutlinedButton(
                text = actionLabel,
                palette = palette,
                onClick = onActionClick,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            CommonButton(
                text = actionLabel,
                palette = palette,
                onClick = onActionClick,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    palette: AppTracePalette,
    content: @Composable () -> Unit,
) {
    CommonCard(title = title, palette = palette) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            content()
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    checked: Boolean,
    palette: AppTracePalette,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(title, fontSize = 13.sp, color = palette.onSurface, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Preview(name = "Settings Tab — Light", showBackground = true, widthDp = 412, heightDp = 760)
@Composable
private fun SettingsTabLightPreview() {
    val state = com.apptrace.feature.inspector.ui.PreviewSampleData.state(com.apptrace.domain.model.AppTraceThemeMode.LIGHT, activeHubTab = 3)
    com.apptrace.core.ui.theme.AppTraceTheme(themeMode = com.apptrace.domain.model.AppTraceThemeMode.LIGHT) {
        SettingsTab(state = state, palette = com.apptrace.core.ui.theme.LocalAppTracePalette.current, onIntent = {})
    }
}

@Preview(name = "Settings Tab — Dark", showBackground = true, widthDp = 412, heightDp = 760)
@Composable
private fun SettingsTabDarkPreview() {
    val state = com.apptrace.feature.inspector.ui.PreviewSampleData.state(com.apptrace.domain.model.AppTraceThemeMode.DARK, activeHubTab = 3)
    com.apptrace.core.ui.theme.AppTraceTheme(themeMode = com.apptrace.domain.model.AppTraceThemeMode.DARK) {
        SettingsTab(state = state, palette = com.apptrace.core.ui.theme.LocalAppTracePalette.current, onIntent = {})
    }
}
