package com.apptrace.feature.inspector

import android.content.Intent

/**
 * Dedicated activity for Android OS Bubbles (`documentLaunchMode="always"`,
 * `allowEmbedded="true"`, `excludeFromRecents="true"`).
 *
 * Kept separate from [AppTraceInspectorActivity] (`launchMode="singleTask"`) so:
 * - Bubbles never render a blank window from trying to embed an existing `singleTask` activity.
 * - Opening from the notification, widget, or launcher shortcut always reuses a single instance.
 */
class AppTraceBubbleActivity : AppTraceInspectorActivity() {
    override fun onStart() {
        super.onStart()
        sendBroadcast(Intent(ACTION_BUBBLE_EXPANDED).setPackage(packageName))
    }

    override fun onStop() {
        sendBroadcast(Intent(ACTION_BUBBLE_COLLAPSED).setPackage(packageName))
        super.onStop()
    }

    private companion object {
        const val ACTION_BUBBLE_EXPANDED = "com.apptrace.ACTION_BUBBLE_EXPANDED"
        const val ACTION_BUBBLE_COLLAPSED = "com.apptrace.ACTION_BUBBLE_COLLAPSED"
    }
}
