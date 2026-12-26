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
}
