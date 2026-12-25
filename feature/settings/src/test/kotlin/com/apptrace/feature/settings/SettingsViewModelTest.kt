package com.apptrace.feature.settings

import com.apptrace.domain.model.AppTraceSettings
import com.apptrace.domain.model.FloatingMode
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.settings.contract.SettingsEvent
import com.apptrace.feature.settings.ui.SettingsViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsViewModelTest {

    @Test
    fun toggleBubbleGatesOnNotificationThenOverlayThenEnables() {
        val vm = SettingsViewModel()
        var requestedNotif = 0
        var openedNotifSettings = 0
        var currentSettings = AppTraceSettings(floatingBubbleEnabled = false)

        val applyIntent: (InspectorIntent) -> Unit = { intent ->
            if (intent is InspectorIntent.UpdateSettings) {
                currentSettings = intent.transform(currentSettings)
            }
        }

        // 1. Missing notification permission triggers in-app request first.
        vm.onToggleBubble(
            enable = true,
            hasNotifPermission = false,
            hasOverlayPermission = false,
            canRequestNotifInApp = true,
            onRequestNotifInApp = { requestedNotif++ },
            onOpenNotifSettings = { openedNotifSettings++ },
            onIntent = applyIntent,
        )
        assertEquals(1, requestedNotif)
        assertTrue(vm.state.value.pendingEnableBubble)

        // 2. Denied once sends subsequent attempt to system settings.
        vm.onNotificationPermissionResult(granted = false, systemEnabled = false)
        vm.onToggleBubble(
            enable = true,
            hasNotifPermission = false,
            hasOverlayPermission = false,
            canRequestNotifInApp = true,
            onRequestNotifInApp = { requestedNotif++ },
            onOpenNotifSettings = { openedNotifSettings++ },
            onIntent = applyIntent,
        )
        assertEquals(1, openedNotifSettings)

        // 3. Notification granted, overlay missing opens overlay permission sheet.
        vm.onToggleBubble(
            enable = true,
            hasNotifPermission = true,
            hasOverlayPermission = false,
            canRequestNotifInApp = true,
            onRequestNotifInApp = {},
            onOpenNotifSettings = {},
            onIntent = applyIntent,
        )
        assertTrue(vm.state.value.showOverlayPermissionSheet)
        vm.onEvent(SettingsEvent.DismissOverlayPermissionSheet)
        assertFalse(vm.state.value.showOverlayPermissionSheet)

        // 4. Both granted auto-enables bubble on syncPermissions.
        vm.onEvent(
            SettingsEvent.SyncPermissions(
                notifGranted = true,
                overlayGranted = true,
                onIntent = applyIntent,
            ),
        )
        assertTrue(currentSettings.floatingBubbleEnabled)
        assertEquals(FloatingMode.SYSTEM_BUBBLE, currentSettings.floatingMode)
        assertFalse(vm.state.value.pendingEnableBubble)

        // 5. Disabling clears pending flag and sets enabled = false.
        vm.onEvent(SettingsEvent.MarkPendingEnableBubble)
        vm.onToggleBubble(
            enable = false,
            hasNotifPermission = true,
            hasOverlayPermission = true,
            canRequestNotifInApp = true,
            onRequestNotifInApp = {},
            onOpenNotifSettings = {},
            onIntent = applyIntent,
        )
        assertFalse(currentSettings.floatingBubbleEnabled)
        assertFalse(vm.state.value.pendingEnableBubble)
    }
}
