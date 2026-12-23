package com.apptrace.data.platform

import java.util.concurrent.atomic.AtomicBoolean

/**
 * Installs an uncaught exception handler that records crashes via [onCrash]
 * before forwarding to the previous default handler.
 */
class AppTraceCrashHandler(
    private val onCrash: (Throwable) -> Unit,
) : Thread.UncaughtExceptionHandler {
    private var previousHandler: Thread.UncaughtExceptionHandler? = null
    private val installed = AtomicBoolean(false)

    fun install() {
        if (!installed.compareAndSet(false, true)) return
        previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler(this)
    }

    override fun uncaughtException(thread: Thread, throwable: Throwable) {
        runCatching { onCrash(throwable) }
        previousHandler?.uncaughtException(thread, throwable)
    }

    fun uninstall() {
        if (!installed.compareAndSet(true, false)) return
        val current = Thread.getDefaultUncaughtExceptionHandler()
        if (current === this) {
            Thread.setDefaultUncaughtExceptionHandler(previousHandler)
        }
        previousHandler = null
    }
}
