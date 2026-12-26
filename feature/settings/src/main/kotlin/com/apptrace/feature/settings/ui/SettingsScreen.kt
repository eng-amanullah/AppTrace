package com.apptrace.feature.settings.ui

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.ContextWrapper
import android.os.Build
import com.apptrace.core.ui.common.AppTraceMessageBus
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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

private const val SETTINGS_NOTIFICATION_REQUEST_CODE = 7102

private fun findActivity(context: android.content.Context): Activity? =
    generateSequence(context) { (it as? ContextWrapper)?.baseContext }
        .filterIsInstance<Activity>()
        .firstOrNull()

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

    var lastNotifRequestAtMs by remember {
        mutableLongStateOf(value = 0L)
    }

    val requestNotifPermission: () -> Unit = {
        val activity = findActivity(context = context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && activity != null) {
            lastNotifRequestAtMs = System.currentTimeMillis()
            runCatching {
                activity.requestPermissions(
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    SETTINGS_NOTIFICATION_REQUEST_CODE,
                )
            }.onFailure {
                lastNotifRequestAtMs = 0L
                AppTracePermissionUtils.openNotificationSettings(context = context)
            }
        } else {
            AppTracePermissionUtils.openNotificationSettings(context = context)
        }
    }

    DisposableEffect(key1 = lifecycleOwner, key2 = context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val notifGranted = AppTracePermissionUtils.hasNotificationPermission(context = context)
                val overlayGranted = AppTracePermissionUtils.canDrawOverlays(context = context)
                if (lastNotifRequestAtMs > 0L) {
                    val elapsedMs = System.currentTimeMillis() - lastNotifRequestAtMs
                    lastNotifRequestAtMs = 0L
                    viewModel.onEvent(
                        event = SettingsEvent.NotificationPermissionResult(
                            granted = notifGranted,
                            systemEnabled = notifGranted,
                        ),
                    )
                    // If Android returned immediately without displaying a dialog, permission is
                    // permanently denied — take the user directly to system notification settings.
                    if (!notifGranted && elapsedMs < 500L) {
                        AppTracePermissionUtils.openNotificationSettings(context = context)
                    }
                }
                viewModel.onEvent(
                    event = SettingsEvent.SyncPermissions(
                        notifGranted = notifGranted,
                        overlayGranted = overlayGranted,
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
        initialScrollIndex = viewModel.scrollIndex,
        initialScrollOffset = viewModel.scrollOffset,
        onScrollChanged = { index, offset ->
            viewModel.scrollIndex = index
            viewModel.scrollOffset = offset
        },
        onEvent = viewModel::onEvent,
        onIntent = onIntent,
        onToggleBubble = { enable ->
            viewModel.onEvent(
                event = SettingsEvent.ToggleBubble(
                    enable = enable,
                    hasNotifPermission = AppTracePermissionUtils.hasNotificationPermission(context = context),
                    hasOverlayPermission = AppTracePermissionUtils.canDrawOverlays(context = context),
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
            viewModel.onEvent(event = SettingsEvent.DismissNotificationPermissionSheet)
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !uiState.notifDeniedOnce ->
                    requestNotifPermission()
                else -> AppTracePermissionUtils.openNotificationSettings(context = context)
            }
        },
        onOpenOverlaySettings = {
            viewModel.onEvent(event = SettingsEvent.MarkPendingEnableBubble)
            viewModel.onEvent(event = SettingsEvent.DismissOverlayPermissionSheet)
            val hasOverlay = AppTracePermissionUtils.canDrawOverlays(context = context)
            val hasNotif = AppTracePermissionUtils.hasNotificationPermission(context = context)
            when {
                !hasOverlay -> AppTracePermissionUtils.openOverlaySettings(context = context)
                !hasNotif -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !uiState.notifDeniedOnce) {
                        requestNotifPermission()
                    } else {
                        AppTracePermissionUtils.openNotificationSettings(context = context)
                    }
                }
            }
        },
    )
}
