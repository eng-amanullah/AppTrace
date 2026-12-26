package com.apptrace.feature.lifecycle.tracker

import android.app.Activity
import android.app.Application
import android.os.Bundle
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.fragment.app.FragmentManager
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
    val kind: String = KIND_ACTIVITY,
) {
    companion object {
        const val KIND_ACTIVITY = "ACTIVITY"
        const val KIND_FRAGMENT = "FRAGMENT"
        const val KIND_SCREEN = "SCREEN"
    }
}

/**
 * Automatically tracks host-app **Activity** and **Fragment** lifecycle transitions
 * (`CREATED`, `STARTED`, `RESUMED`, `PAUSED`, `STOPPED`, `DESTROYED`) without requiring
 * any host-app code, and supports **Compose / custom screen** transitions via [recordScreen].
 *
 * Ignores AppTrace's own inspector components so browsing the inspector does not pollute
 * the host app's navigation trail.
 */
object ActivityLifecycleTracker {
    const val MAX_ENTRIES = 200
    val EVENTS = listOf("ALL", "CREATED", "RESUMED", "PAUSED", "STOPPED", "DESTROYED")

    private val nextId = AtomicLong(1L)
    private val _entries = MutableStateFlow<List<LifecycleEventEntry>>(value = emptyList())
    val entries: StateFlow<List<LifecycleEventEntry>> = _entries.asStateFlow()

    private val resumeTimes = WeakHashMap<Activity, Long>()
    private val fragmentResumeTimes = WeakHashMap<Fragment, Long>()
    private val fragmentCallbacksByActivity = WeakHashMap<FragmentActivity, FragmentManager.FragmentLifecycleCallbacks>()
    private var application: Application? = null
    private var callbacks: Application.ActivityLifecycleCallbacks? = null

    /** Optional hook notified when [clear] is invoked (used to reset screen deduplication state). */
    @Volatile
    var onCleared: (() -> Unit)? = null

    fun install(app: Application) {
        if (callbacks != null && application === app) return
        uninstall()
        application = app
        val cb = object : Application.ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
                if (shouldIgnore(activity)) return
                record(activity = activity, event = "CREATED")
                if (activity is FragmentActivity) {
                    registerFragmentCallbacks(activity = activity)
                }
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
                if (activity is FragmentActivity) {
                    unregisterFragmentCallbacks(activity = activity)
                }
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
        synchronized(fragmentCallbacksByActivity) {
            fragmentCallbacksByActivity.forEach { (activity, fcb) ->
                runCatching { activity.supportFragmentManager.unregisterFragmentLifecycleCallbacks(fcb) }
            }
            fragmentCallbacksByActivity.clear()
        }
        synchronized(resumeTimes) { resumeTimes.clear() }
        synchronized(fragmentResumeTimes) { fragmentResumeTimes.clear() }
    }

    fun clear() {
        _entries.value = emptyList()
        onCleared?.invoke()
    }

    /**
     * Records a Compose or custom screen lifecycle transition into the same timeline
     * as Activities and Fragments.
     */
    fun recordScreen(
        name: String,
        event: String = "RESUMED",
        durationMs: Long? = null,
    ) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        appendEntry(
            LifecycleEventEntry(
                id = nextId.getAndIncrement(),
                activityName = clean.substringAfterLast('.').ifBlank { clean },
                fullName = clean,
                event = event.uppercase(),
                timestampMillis = System.currentTimeMillis(),
                durationMs = durationMs,
                kind = LifecycleEventEntry.KIND_SCREEN,
            ),
        )
    }

    private fun registerFragmentCallbacks(activity: FragmentActivity) {
        synchronized(fragmentCallbacksByActivity) {
            if (fragmentCallbacksByActivity.containsKey(activity)) return
            val fcb = object : FragmentManager.FragmentLifecycleCallbacks() {
                override fun onFragmentCreated(
                    fm: FragmentManager,
                    f: Fragment,
                    savedInstanceState: Bundle?,
                ) {
                    recordFragment(fragment = f, event = "CREATED")
                }

                override fun onFragmentStarted(fm: FragmentManager, f: Fragment) {
                    recordFragment(fragment = f, event = "STARTED")
                }

                override fun onFragmentResumed(fm: FragmentManager, f: Fragment) {
                    if (shouldIgnore(fragment = f)) return
                    synchronized(fragmentResumeTimes) {
                        fragmentResumeTimes[f] = System.currentTimeMillis()
                    }
                    recordFragment(fragment = f, event = "RESUMED")
                }

                override fun onFragmentPaused(fm: FragmentManager, f: Fragment) {
                    if (shouldIgnore(fragment = f)) return
                    val resumedAt = synchronized(fragmentResumeTimes) { fragmentResumeTimes.remove(f) }
                    val duration = resumedAt?.let { (System.currentTimeMillis() - it).coerceAtLeast(0L) }
                    recordFragment(fragment = f, event = "PAUSED", durationMs = duration)
                }

                override fun onFragmentStopped(fm: FragmentManager, f: Fragment) {
                    recordFragment(fragment = f, event = "STOPPED")
                }

                override fun onFragmentDestroyed(fm: FragmentManager, f: Fragment) {
                    synchronized(fragmentResumeTimes) { fragmentResumeTimes.remove(f) }
                    recordFragment(fragment = f, event = "DESTROYED")
                }
            }
            fragmentCallbacksByActivity[activity] = fcb
            activity.supportFragmentManager.registerFragmentLifecycleCallbacks(fcb, true)
        }
    }

    private fun unregisterFragmentCallbacks(activity: FragmentActivity) {
        val fcb = synchronized(fragmentCallbacksByActivity) {
            fragmentCallbacksByActivity.remove(activity)
        } ?: return
        runCatching { activity.supportFragmentManager.unregisterFragmentLifecycleCallbacks(fcb) }
    }

    private fun shouldIgnore(activity: Activity): Boolean {
        return activity.javaClass.name.startsWith(prefix = "com.apptrace.")
    }

    private fun shouldIgnore(fragment: Fragment): Boolean {
        val name = fragment.javaClass.name
        return name.startsWith(prefix = "com.apptrace.") ||
            name.startsWith(prefix = "androidx.fragment.app.")
    }

    private fun record(
        activity: Activity,
        event: String,
        durationMs: Long? = null,
    ) {
        if (shouldIgnore(activity)) return
        val fullName = activity.javaClass.name
        appendEntry(
            LifecycleEventEntry(
                id = nextId.getAndIncrement(),
                activityName = activity.javaClass.simpleName.ifBlank { fullName },
                fullName = fullName,
                event = event,
                timestampMillis = System.currentTimeMillis(),
                durationMs = durationMs,
                kind = LifecycleEventEntry.KIND_ACTIVITY,
            ),
        )
    }

    private fun recordFragment(
        fragment: Fragment,
        event: String,
        durationMs: Long? = null,
    ) {
        if (shouldIgnore(fragment = fragment)) return
        val fullName = fragment.javaClass.name
        appendEntry(
            LifecycleEventEntry(
                id = nextId.getAndIncrement(),
                activityName = fragment.javaClass.simpleName.ifBlank { fullName },
                fullName = fullName,
                event = event,
                timestampMillis = System.currentTimeMillis(),
                durationMs = durationMs,
                kind = LifecycleEventEntry.KIND_FRAGMENT,
            ),
        )
    }

    private fun appendEntry(entry: LifecycleEventEntry) {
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
