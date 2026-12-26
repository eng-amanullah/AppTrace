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
    fun toggleBubbleShowsBottomSheetFirstWhenPermissionsMissingThenEnables() {
        val vm = SettingsViewModel()
        var currentSettings = AppTraceSettings(floatingBubbleEnabled = false)

        val applyIntent: (InspectorIntent) -> Unit = { intent ->
            if (intent is InspectorIntent.UpdateSettings) {
                currentSettings = intent.transform(currentSettings)
            }
        }

        // 1. Missing both permissions opens the rationale bottom sheet first and marks pending.
        vm.onToggleBubble(
            enable = true,
            hasNotifPermission = false,
            hasOverlayPermission = false,
            onIntent = applyIntent,
        )
        assertTrue(vm.state.value.showOverlayPermissionSheet)
        assertTrue(vm.state.value.pendingEnableBubble)
        assertFalse(currentSettings.floatingBubbleEnabled)
        vm.onEvent(SettingsEvent.DismissOverlayPermissionSheet)
        assertFalse(vm.state.value.showOverlayPermissionSheet)

        // 2. Notification permission sheet open/dismiss works.
        vm.onEvent(SettingsEvent.OpenNotificationPermissionSheet)
        assertTrue(vm.state.value.showNotificationPermissionSheet)
        vm.onEvent(SettingsEvent.DismissNotificationPermissionSheet)
        assertFalse(vm.state.value.showNotificationPermissionSheet)

        // 3. Notification granted, overlay missing still opens bottom sheet.
        vm.onToggleBubble(
            enable = true,
            hasNotifPermission = true,
            hasOverlayPermission = false,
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
            onIntent = applyIntent,
        )
        assertFalse(currentSettings.floatingBubbleEnabled)
        assertFalse(vm.state.value.pendingEnableBubble)
    }
}
