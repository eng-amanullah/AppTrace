package com.apptrace.core.service.notification

import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationManagerCompat

/**
 * Lightweight, non-foreground helper service started only when the user enables
 * "Auto-close bubble when app is removed" in Settings (off by default).
 *
 * When the host app task is swiped away from Recents, [onTaskRemoved] cancels
 * the OS bubble notification if the preference is still enabled.
 */
class AppTraceTaskRemovedService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_NOT_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val prefs = applicationContext.getSharedPreferences(SETTINGS_PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_AUTO_CLOSE_BUBBLE_ON_TASK_REMOVED, false)) {
            runCatching {
                NotificationManagerCompat.from(applicationContext)
                    .cancel(AppTraceNotificationService.BUBBLE_NOTIFICATION_ID)
            }
        }
        stopSelf()
        super.onTaskRemoved(rootIntent)
    }

    companion object {
        internal const val SETTINGS_PREFS_NAME = "apptrace_settings"
        internal const val KEY_AUTO_CLOSE_BUBBLE_ON_TASK_REMOVED = "auto_close_bubble_on_task_removed"
    }
}
