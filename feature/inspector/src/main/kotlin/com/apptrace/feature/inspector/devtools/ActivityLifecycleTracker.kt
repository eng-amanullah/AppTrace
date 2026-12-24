package com.apptrace.feature.inspector.devtools

import android.app.Activity
import android.app.Application
import android.os.Bundle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.WeakHashMap
import java.util.concurrent.atomic.AtomicLong

/**
 * Single captured host-app Activity lifecycle transition.
 */
data class LifecycleEventEntry(
    val id: Long,
    val activityName: String,
    val fullName: String,
    val event: String,
    val timestampMillis: Long,
    val durationMs: Long? = null,
)

/**
 * Automatically tracks host-app Activity lifecycle transitions (`CREATED`, `STARTED`,
 * `RESUMED`, `PAUSED`, `STOPPED`, `DESTROYED`) without requiring any host-app code.
 *
 * Ignores AppTrace's own inspector activity so browsing the inspector does not pollute
 * the host app's navigation trail.
 */
object ActivityLifecycleTracker {
    const val MAX_ENTRIES = 200
    val EVENTS = listOf("ALL", "CREATED", "RESUMED", "PAUSED", "STOPPED", "DESTROYED")

    private val nextId = AtomicLong(1L)
    private val _entries = MutableStateFlow<List<LifecycleEventEntry>>(value = emptyList())
    val entries: StateFlow<List<LifecycleEventEntry>> = _entries.asStateFlow()

    private val resumeTimes = WeakHashMap<Activity, Long>()
    private var application: Application? = null
    private var callbacks: Application.ActivityLifecycleCallbacks? = null

    fun install(app: Application) {
        if (callbacks != null && application === app) return
        uninstall()
        application = app
        val cb = object : Application.ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
                record(activity = activity, event = "CREATED")
            }

            override fun onActivityStarted(activity: Activity) {
                record(activity = activity, event = "STARTED")
            }

            override fun onActivityResumed(activity: Activity) {
                if (shouldIgnore(activity)) return
                synchronized(resumeTimes) {
                    resumeTimes[activity] = System.currentTimeMillis()
                }
                record(activity = activity, event = "RESUMED")
            }

            override fun onActivityPaused(activity: Activity) {
                if (shouldIgnore(activity)) return
                val resumedAt = synchronized(resumeTimes) { resumeTimes.remove(activity) }
                val duration = resumedAt?.let { (System.currentTimeMillis() - it).coerceAtLeast(0L) }
                record(activity = activity, event = "PAUSED", durationMs = duration)
            }

            override fun onActivityStopped(activity: Activity) {
                record(activity = activity, event = "STOPPED")
            }

            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

            override fun onActivityDestroyed(activity: Activity) {
                synchronized(resumeTimes) { resumeTimes.remove(activity) }
                record(activity = activity, event = "DESTROYED")
            }
        }
        callbacks = cb
        app.registerActivityLifecycleCallbacks(cb)
    }

    fun uninstall() {
        val cb = callbacks ?: return
        callbacks = null
        application?.unregisterActivityLifecycleCallbacks(cb)
        application = null
        synchronized(resumeTimes) { resumeTimes.clear() }
    }

    fun clear() {
        _entries.value = emptyList()
    }

    private fun shouldIgnore(activity: Activity): Boolean {
        return activity.javaClass.name.startsWith(prefix = "com.apptrace.feature.inspector.")
    }

    private fun record(
        activity: Activity,
        event: String,
        durationMs: Long? = null,
    ) {
        if (shouldIgnore(activity)) return
        val fullName = activity.javaClass.name
        val entry = LifecycleEventEntry(
            id = nextId.getAndIncrement(),
            activityName = activity.javaClass.simpleName.ifBlank { fullName },
            fullName = fullName,
            event = event,
            timestampMillis = System.currentTimeMillis(),
            durationMs = durationMs,
        )
        val current = _entries.value
        val updated = buildList(capacity = (current.size + 1).coerceAtMost(MAX_ENTRIES)) {
            add(entry)
            val takeCount = (MAX_ENTRIES - 1).coerceAtMost(current.size)
            for (i in 0 until takeCount) {
                add(current[i])
            }
        }
        _entries.value = updated
    }
}
