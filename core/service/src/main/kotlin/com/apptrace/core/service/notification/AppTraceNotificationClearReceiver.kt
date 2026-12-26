package com.apptrace.core.service.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat

/**
 * Manifest-declared receiver so the summary notification's Clear action still works
 * when the host process was killed and the runtime receiver is not registered.
 */
class AppTraceNotificationClearReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != AppTraceNotificationService.ACTION_CLEAR) return
        NotificationManagerCompat.from(context)
            .cancel(AppTraceNotificationService.NOTIFICATION_ID)
    }
}
