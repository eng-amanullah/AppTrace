package com.apptrace.feature.settings.ui

import androidx.lifecycle.ViewModel
import com.apptrace.domain.model.FloatingMode
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.settings.contract.SettingsEvent
import com.apptrace.feature.settings.contract.SettingsState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * ViewModel holding permission checks, bubble-toggle gating, and overlay sheet state
 * for [com.apptrace.feature.settings.Settings Tab].
 */
class SettingsViewModel : ViewModel() {
    private val _state = MutableStateFlow(value = SettingsState())
    val state: StateFlow<SettingsState> = _state.asStateFlow()

    fun onEvent(event: SettingsEvent) {
        when (event) {
            is SettingsEvent.SyncPermissions -> syncPermissions(
                notifGranted = event.notifGranted,
                overlayGranted = event.overlayGranted,
                onIntent = event.onIntent,
            )

            is SettingsEvent.NotificationPermissionResult -> onNotificationPermissionResult(
                granted = event.granted,
                systemEnabled = event.systemEnabled,
            )

            SettingsEvent.MarkPendingEnableBubble -> markPendingEnableBubble()
            SettingsEvent.OpenOverlayPermissionSheet -> openOverlayPermissionSheet()
            SettingsEvent.DismissOverlayPermissionSheet -> dismissOverlayPermissionSheet()
            is SettingsEvent.ToggleBubble -> onToggleBubble(
                enable = event.enable,
                hasNotifPermission = event.hasNotifPermission,
                hasOverlayPermission = event.hasOverlayPermission,
                canRequestNotifInApp = event.canRequestNotifInApp,
                onRequestNotifInApp = event.onRequestNotifInApp,
                onOpenNotifSettings = event.onOpenNotifSettings,
                onIntent = event.onIntent,
            )
        }
    }

    fun syncPermissions(
        notifGranted: Boolean,
        overlayGranted: Boolean,
        onIntent: ((intent: InspectorIntent) -> Unit)? = null,
    ) {
        val shouldAutoEnable = _state.value.pendingEnableBubble && notifGranted && overlayGranted
        _state.update {
            it.copy(
                notifGranted = notifGranted,
                overlayGranted = overlayGranted,
                pendingEnableBubble = !shouldAutoEnable && it.pendingEnableBubble,
            )
        }
        if (shouldAutoEnable && onIntent != null) {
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

    fun markPendingEnableBubble() {
        _state.update { it.copy(pendingEnableBubble = true) }
    }

    fun onNotificationPermissionResult(granted: Boolean, systemEnabled: Boolean) {
        _state.update {
            it.copy(
                notifGranted = granted && systemEnabled,
                notifDeniedOnce = !granted || it.notifDeniedOnce,
            )
        }
    }

    fun openOverlayPermissionSheet() {
        _state.update { it.copy(showOverlayPermissionSheet = true) }
    }

    fun dismissOverlayPermissionSheet() {
        _state.update { it.copy(showOverlayPermissionSheet = false) }
    }

    fun onToggleBubble(
        enable: Boolean,
        hasNotifPermission: Boolean,
        hasOverlayPermission: Boolean,
        canRequestNotifInApp: Boolean,
        onRequestNotifInApp: () -> Unit,
        onOpenNotifSettings: () -> Unit,
        onIntent: (intent: InspectorIntent) -> Unit,
    ) {
        if (!enable) {
            _state.update { it.copy(pendingEnableBubble = false) }
            onIntent(InspectorIntent.UpdateSettings { cur -> cur.copy(floatingBubbleEnabled = false) })
            return
        }
        when {
            !hasNotifPermission -> {
                _state.update { it.copy(pendingEnableBubble = true) }
                if (canRequestNotifInApp && !_state.value.notifDeniedOnce) {
                    onRequestNotifInApp()
                } else {
                    onOpenNotifSettings()
                }
            }

            !hasOverlayPermission -> {
                _state.update { it.copy(pendingEnableBubble = true) }
                openOverlayPermissionSheet()
            }

            else -> {
                _state.update { it.copy(pendingEnableBubble = false) }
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
}
