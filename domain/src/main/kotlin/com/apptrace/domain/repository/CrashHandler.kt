package com.apptrace.domain.repository

/**
 * Abstraction for installing and removing an uncaught-exception crash handler.
 */
interface CrashHandler {
    fun install()
    fun uninstall()
}
