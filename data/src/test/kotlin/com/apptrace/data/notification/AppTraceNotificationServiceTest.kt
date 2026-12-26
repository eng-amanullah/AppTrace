package com.apptrace.data.notification

import org.junit.Assert.assertFalse
import org.junit.Test

class AppTraceNotificationServiceTest {

    @Test
    fun summaryNotification_remainsInTrayAfterTap() {
        assertFalse(AppTraceNotificationService.SUMMARY_NOTIFICATION_AUTO_CANCEL)
    }
}
