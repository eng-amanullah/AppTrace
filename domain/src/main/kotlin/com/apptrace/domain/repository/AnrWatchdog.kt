package com.apptrace.domain.repository

/**
 * Abstraction for a background watchdog that detects main-thread ANR stalls.
 */
interface AnrWatchdog {
    fun start()
    fun stop()
}
