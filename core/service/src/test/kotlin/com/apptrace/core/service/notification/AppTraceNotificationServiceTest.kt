package com.apptrace.core.service.notification

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class AppTraceNotificationServiceTest {

    @Test
    fun summaryNotification_remainsInTrayAfterTap() {
        assertFalse(AppTraceNotificationService.SUMMARY_NOTIFICATION_AUTO_CANCEL)
    }

    @Test
    fun bubblePeekSubtitle_alignsWithLine1BulletPrefix() {
        assertEquals(
            "● 142 ms • Tap to inspect",
            AppTraceNotificationService.formatBubblePeekSubtitle(durationMs = 142L),
        )
        assertEquals(
            "● Tap to inspect",
            AppTraceNotificationService.formatBubblePeekSubtitle(durationMs = null),
        )
    }

    @Test
    fun bubblePeekColors_usesHighContrastPaletteInDarkMode() {
        val light = AppTraceNotificationService.bubblePeekColors(isDarkMode = false)
        val dark = AppTraceNotificationService.bubblePeekColors(isDarkMode = true)
        assertEquals("#004CCD", light.primaryHex)
        assertEquals("#424656", light.subtitleHex)
        assertEquals("#93C5FD", dark.primaryHex)
        assertEquals("#FCA5A5", dark.issueHex)
        assertEquals("#7DD3FC", dark.infoHex)
        assertEquals("#CBD5E1", dark.subtitleHex)
    }
}
