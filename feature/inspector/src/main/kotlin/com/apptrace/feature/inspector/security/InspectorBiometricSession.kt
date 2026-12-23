package com.apptrace.feature.inspector.security

import java.util.concurrent.atomic.AtomicLong

internal object InspectorBiometricSession {
    private val lastUnlockedAtMillis = AtomicLong(0L)

    fun markUnlocked(nowMillis: Long = System.currentTimeMillis()) {
        lastUnlockedAtMillis.set(nowMillis)
    }

    fun clear() {
        lastUnlockedAtMillis.set(0L)
    }

    fun isUnlocked(gracePeriodSeconds: Int, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val last = lastUnlockedAtMillis.get()
        if (last <= 0L) return false
        val graceMillis = gracePeriodSeconds.coerceAtLeast(0).toLong() * 1_000L
        return (nowMillis - last) in 0L..graceMillis
    }
}
