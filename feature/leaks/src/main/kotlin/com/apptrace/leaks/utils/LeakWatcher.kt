package com.apptrace.leaks.utils

import android.app.Activity
import android.app.Application
import android.os.Bundle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

data class LeakReport(
    val id: Long,
    val className: String,
    val reason: String,
    val retainedMillis: Long,
    val detectedAtMillis: Long,
    val heapUsedMb: Long,
)

private class WatchedObject(
    val ref: WeakReference<Any>,
    val className: String,
    val reason: String,
    val watchedAtMillis: Long,
)

/**
 * Lightweight, zero-freeze memory leak watcher (LeakCanary-lite).
 * Tracks destroyed Activities automatically and supports manual [watch] calls.
 */
object LeakWatcher {
    private const val CHECK_DELAY_MS = 6_000L
    private const val MAX_REPORTS = 100
    private val installed = AtomicBoolean(false)
    private val scope = CoroutineScope(context = SupervisorJob() + Dispatchers.Default)
    private val nextId = AtomicLong(1L)
    private val watched = mutableListOf<WatchedObject>()

    private val _leaks = MutableStateFlow<List<LeakReport>>(value = emptyList())
    val leaks: StateFlow<List<LeakReport>> = _leaks.asStateFlow()

    private val _watchingCount = MutableStateFlow(value = 0)
    val watchingCount: StateFlow<Int> = _watchingCount.asStateFlow()

    fun install(application: Application) {
        if (!installed.compareAndSet(false, true)) return
        application.registerActivityLifecycleCallbacks(
            object : Application.ActivityLifecycleCallbacks {
                override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
                override fun onActivityStarted(activity: Activity) = Unit
                override fun onActivityResumed(activity: Activity) = Unit
                override fun onActivityPaused(activity: Activity) = Unit
                override fun onActivityStopped(activity: Activity) = Unit
                override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

                override fun onActivityDestroyed(activity: Activity) {
                    watch(target = activity, reason = "Activity destroyed")
                }
            },
        )
    }

    /** Tracks any object expected to be garbage-collected shortly (e.g., Fragment, View). */
    fun watch(target: Any, reason: String = "Object destroyed") {
        val entry = WatchedObject(
            ref = WeakReference(target),
            className = target.javaClass.name,
            reason = reason,
            watchedAtMillis = System.currentTimeMillis(),
        )
        synchronized(lock = watched) {
            watched.add(element = entry)
            _watchingCount.value = watched.size
        }
        scope.launch {
            delay(timeMillis = CHECK_DELAY_MS)
            checkNow()
        }
    }

    /** Hints GC and checks all watched references for retained objects. */
    fun checkNow() {
        scope.launch {
            System.gc()
            delay(timeMillis = 250L)
            val now = System.currentTimeMillis()
            val rt = Runtime.getRuntime()
            val usedMb = (rt.totalMemory() - rt.freeMemory()) / (1024L * 1024L)
            val detected = mutableListOf<LeakReport>()

            synchronized(lock = watched) {
                val iterator = watched.iterator()
                while (iterator.hasNext()) {
                    val item = iterator.next()
                    if (item.ref.get() == null) {
                        iterator.remove()
                    } else if (now - item.watchedAtMillis >= CHECK_DELAY_MS) {
                        detected.add(
                            element = LeakReport(
                                id = nextId.getAndIncrement(),
                                className = item.className,
                                reason = item.reason,
                                retainedMillis = now - item.watchedAtMillis,
                                detectedAtMillis = now,
                                heapUsedMb = usedMb,
                            ),
                        )
                        iterator.remove()
                    }
                }
                _watchingCount.value = watched.size
            }

            if (detected.isNotEmpty()) {
                _leaks.update { current -> (detected + current).take(n = MAX_REPORTS) }
            }
        }
    }

    fun clear() {
        _leaks.value = emptyList()
    }
}
