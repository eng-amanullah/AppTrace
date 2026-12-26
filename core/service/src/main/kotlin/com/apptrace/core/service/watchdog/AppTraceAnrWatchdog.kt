package com.apptrace.core.service.watchdog

import android.os.Handler
import android.os.Looper
import com.apptrace.domain.repository.AnrWatchdog
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * Lightweight background watchdog thread that detects main-thread stalls
 * exceeding [thresholdMsProvider] and reports them via [onAnr].
 */
class AppTraceAnrWatchdog(
    private val thresholdMsProvider: () -> Long,
    private val onAnr: (blockedMs: Long, mainThreadStackTrace: String) -> Unit,
) : AnrWatchdog {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val running = AtomicBoolean(false)
    private val tick = AtomicLong(0L)
    private var worker: Thread? = null

    override fun start() {
        if (!running.compareAndSet(false, true)) return
        worker = Thread {
            var lastReportedTick = -1L
            while (running.get()) {
                val threshold = thresholdMsProvider().coerceAtLeast(minimumValue = 1_000L)
                val before = tick.get()
                mainHandler.post { tick.incrementAndGet() }
                try {
                    Thread.sleep(threshold)
                } catch (_: InterruptedException) {
                    return@Thread
                }
                if (running.get() && tick.get() == before && lastReportedTick != before) {
                    lastReportedTick = before
                    val stack = Looper.getMainLooper().thread.stackTrace
                        .joinToString(separator = "\n") { "at $it" }
                    runCatching { onAnr(threshold, stack) }
                }
            }
        }.apply {
            name = "AppTrace-ANR-Watchdog"
            isDaemon = true
            start()
        }
    }

    override fun stop() {
        running.set(false)
        worker?.interrupt()
        worker = null
    }
}
