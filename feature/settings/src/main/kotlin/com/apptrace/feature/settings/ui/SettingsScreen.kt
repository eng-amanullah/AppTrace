package com.apptrace.feature.settings.ui

import android.Manifest
import android.annotation.SuppressLint
import android.os.Build
import com.apptrace.core.ui.common.AppTraceMessageBus
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.apptrace.core.ui.R
import com.apptrace.core.ui.permissions.AppTracePermissionUtils
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.mvi.InspectorState
import com.apptrace.feature.settings.contract.SettingsEvent

/**
 * Stateful Route for the Settings tab.
 * Owns [SettingsViewModel] and lifecycle/permission hooks; delegates pure UI to [SettingsContent].
 */
@SuppressLint("InlinedApi")
@Composable
fun SettingsTab(
    state: InspectorState,
    palette: AppTracePalette,
    onIntent: (intent: InspectorIntent) -> Unit,
    viewModel: SettingsViewModel = viewModel(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.state.collectAsState()

    LaunchedEffect(key1 = context) {
        viewModel.onEvent(
            event = SettingsEvent.SyncPermissions(
                notifGranted = AppTracePermissionUtils.hasNotificationPermission(context = context),
                overlayGranted = AppTracePermissionUtils.canDrawOverlays(context = context),
            ),
        )
    }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onEvent(
            event = SettingsEvent.NotificationPermissionResult(
                granted = granted,
                systemEnabled = AppTracePermissionUtils.hasNotificationPermission(context = context),
            ),
        )
    }

    DisposableEffect(key1 = lifecycleOwner, key2 = context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onEvent(
                    event = SettingsEvent.SyncPermissions(
                        notifGranted = AppTracePermissionUtils.hasNotificationPermission(context = context),
                        overlayGranted = AppTracePermissionUtils.canDrawOverlays(context = context),
                        onIntent = onIntent,
                    ),
                )
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer = observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer = observer) }
    }

    SettingsContent(
        settings = state.settings,
        uiState = uiState,
        palette = palette,
        onEvent = viewModel::onEvent,
        onIntent = onIntent,
        onToggleBubble = { enable ->
            viewModel.onEvent(
                event = SettingsEvent.ToggleBubble(
                    enable = enable,
                    hasNotifPermission = AppTracePermissionUtils.hasNotificationPermission(context = context),
                    hasOverlayPermission = AppTracePermissionUtils.canDrawOverlays(context = context),
                    canRequestNotifInApp = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
                    onRequestNotifInApp = { notifLauncher.launch(input = Manifest.permission.POST_NOTIFICATIONS) },
                    onOpenNotifSettings = { AppTracePermissionUtils.openNotificationSettings(context = context) },
                    onIntent = onIntent,
                ),
            )
        },
        onToggleBiometricLock = { enable ->
            if (enable) {
                if (!AppTracePermissionUtils.canAuthenticateBiometric(context = context)) {
                    AppTraceMessageBus.show(
                        text = context.getString(R.string.apptrace_lock_not_available),
                        isLong = false,
                    )
                } else {
                    AppTracePermissionUtils.authenticateBiometric(
                        context = context,
                        title = context.getString(R.string.apptrace_lock_title),
                        subtitle = "Verify identity to enable biometric lock",
                        fallbackError = context.getString(R.string.apptrace_lock_error),
                        onSuccess = {
                            onIntent(
                                InspectorIntent.UpdateSettings(
                                    transform = { cur -> cur.copy(biometricLockEnabled = true) },
                                ),
                            )
                        },
                        onError = { message ->
                            AppTraceMessageBus.show(text = message, isLong = false)
                        },
                    )
                }
            } else {
                AppTracePermissionUtils.authenticateBiometric(
                    context = context,
                    title = context.getString(R.string.apptrace_lock_title),
                    subtitle = "Verify identity to disable biometric lock",
                    fallbackError = context.getString(R.string.apptrace_lock_error),
                    onSuccess = {
                        onIntent(
                            InspectorIntent.UpdateSettings(
                                transform = { cur -> cur.copy(biometricLockEnabled = false) },
                            ),
                        )
                    },
                    onError = { message ->
                        AppTraceMessageBus.show(text = message, isLong = false)
                    },
                )
            }
        },
        onNotificationAction = {
            when {
                uiState.notifGranted -> AppTracePermissionUtils.openNotificationSettings(context = context)
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !uiState.notifDeniedOnce ->
                    notifLauncher.launch(input = Manifest.permission.POST_NOTIFICATIONS)
                else -> AppTracePermissionUtils.openNotificationSettings(context = context)
            }
        },
        onOpenOverlaySettings = {
            viewModel.onEvent(event = SettingsEvent.MarkPendingEnableBubble)
            viewModel.onEvent(event = SettingsEvent.DismissOverlayPermissionSheet)
            AppTracePermissionUtils.openOverlaySettings(context = context)
        },
    )
}
