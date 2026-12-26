package com.apptrace.core.service.crash

import com.apptrace.domain.repository.CrashHandler
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Installs an uncaught exception handler that records crashes via [onCrash]
 * before forwarding to the previous default handler.
 */
class AppTraceCrashHandler(
    private val onCrash: (Throwable) -> Unit,
) : Thread.UncaughtExceptionHandler, CrashHandler {
    private var previousHandler: Thread.UncaughtExceptionHandler? = null
    private val installed = AtomicBoolean(false)

    override fun install() {
        if (!installed.compareAndSet(false, true)) return
        previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler(this)
    }

    override fun uncaughtException(thread: Thread, throwable: Throwable) {
        runCatching { onCrash(throwable) }
        previousHandler?.uncaughtException(thread, throwable)
    }

    override fun uninstall() {
        if (!installed.compareAndSet(true, false)) return
        val current = Thread.getDefaultUncaughtExceptionHandler()
        if (current === this) {
            Thread.setDefaultUncaughtExceptionHandler(previousHandler)
        }
        previousHandler = null
    }
}
