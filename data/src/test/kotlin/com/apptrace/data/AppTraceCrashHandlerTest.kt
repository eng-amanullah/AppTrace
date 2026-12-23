package com.apptrace.data

import com.apptrace.data.platform.AppTraceCrashHandler
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicBoolean

class AppTraceCrashHandlerTest {
    @Test
    fun installAndUninstallRestorePreviousHandler() {
        val original = Thread.getDefaultUncaughtExceptionHandler()
        val previous = Thread.UncaughtExceptionHandler { _, _ -> Unit }
        val called = AtomicBoolean(false)
        val handler = AppTraceCrashHandler(
            onCrash = { called.set(true) },
        )

        try {
            Thread.setDefaultUncaughtExceptionHandler(previous)
            handler.install()
            assertSame(handler, Thread.getDefaultUncaughtExceptionHandler())

            handler.uncaughtException(Thread.currentThread(), RuntimeException("boom"))
            assertTrue(called.get())

            handler.uninstall()
            assertSame(previous, Thread.getDefaultUncaughtExceptionHandler())
        } finally {
            Thread.setDefaultUncaughtExceptionHandler(original)
        }
    }

    @Test
    fun installAndUninstallAreIdempotent() {
        val original = Thread.getDefaultUncaughtExceptionHandler()
        val previous = Thread.UncaughtExceptionHandler { _, _ -> Unit }
        val handler = AppTraceCrashHandler(
            onCrash = {},
        )

        try {
            Thread.setDefaultUncaughtExceptionHandler(previous)
            handler.install()
            handler.install()
            assertSame(handler, Thread.getDefaultUncaughtExceptionHandler())

            handler.uninstall()
            handler.uninstall()
            assertSame(previous, Thread.getDefaultUncaughtExceptionHandler())
        } finally {
            Thread.setDefaultUncaughtExceptionHandler(original)
        }
    }
}
