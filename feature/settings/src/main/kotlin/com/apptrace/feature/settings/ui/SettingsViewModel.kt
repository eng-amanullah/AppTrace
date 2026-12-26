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
    var scrollIndex: Int = 0
    var scrollOffset: Int = 0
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
            SettingsEvent.OpenNotificationPermissionSheet -> openNotificationPermissionSheet()
            SettingsEvent.DismissNotificationPermissionSheet -> dismissNotificationPermissionSheet()
            SettingsEvent.OpenOverlayPermissionSheet -> openOverlayPermissionSheet()
            SettingsEvent.DismissOverlayPermissionSheet -> dismissOverlayPermissionSheet()
            is SettingsEvent.ToggleBubble -> onToggleBubble(
                enable = event.enable,
                hasNotifPermission = event.hasNotifPermission,
                hasOverlayPermission = event.hasOverlayPermission,
                onIntent = event.onIntent,
            )
        }
    }

    fun syncPermissions(
        notifGranted: Boolean,
        overlayGranted: Boolean,
        onIntent: ((intent: InspectorIntent) -> Unit)? = null,
    ) {
        val shouldAutoEnableNotif = _state.value.pendingEnableNotification && notifGranted
        val shouldAutoEnableBubble = _state.value.pendingEnableBubble && notifGranted && overlayGranted
        _state.update {
            it.copy(
                notifGranted = notifGranted,
                overlayGranted = overlayGranted,
                notifDeniedOnce = if (notifGranted) false else it.notifDeniedOnce,
                pendingEnableNotification = !shouldAutoEnableNotif && it.pendingEnableNotification,
                pendingEnableBubble = !shouldAutoEnableBubble && it.pendingEnableBubble,
            )
        }
        if (onIntent != null && (shouldAutoEnableNotif || shouldAutoEnableBubble)) {
            onIntent(
                InspectorIntent.UpdateSettings { cur ->
                    cur.copy(
                        persistentNotificationEnabled = if (shouldAutoEnableNotif) true else cur.persistentNotificationEnabled,
                        floatingBubbleEnabled = if (shouldAutoEnableBubble) true else cur.floatingBubbleEnabled,
                        floatingMode = if (shouldAutoEnableBubble) FloatingMode.SYSTEM_BUBBLE else cur.floatingMode,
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

    fun openNotificationPermissionSheet() {
        _state.update {
            it.copy(
                showNotificationPermissionSheet = true,
                pendingEnableNotification = true,
            )
        }
    }

    fun dismissNotificationPermissionSheet() {
        _state.update { it.copy(showNotificationPermissionSheet = false) }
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
        onIntent: (intent: InspectorIntent) -> Unit,
    ) {
        if (!enable) {
            _state.update { it.copy(pendingEnableBubble = false) }
            onIntent(InspectorIntent.UpdateSettings { cur -> cur.copy(floatingBubbleEnabled = false) })
            return
        }
        if (!hasNotifPermission || !hasOverlayPermission) {
            _state.update {
                it.copy(
                    notifGranted = hasNotifPermission,
                    overlayGranted = hasOverlayPermission,
                    pendingEnableBubble = true,
                    showOverlayPermissionSheet = true,
                )
            }
        } else {
            _state.update {
                it.copy(
                    notifGranted = true,
                    overlayGranted = true,
                    pendingEnableBubble = false,
                )
            }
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
