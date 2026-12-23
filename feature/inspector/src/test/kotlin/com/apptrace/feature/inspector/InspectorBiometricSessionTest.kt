package com.apptrace.feature.inspector

import com.apptrace.feature.inspector.security.InspectorBiometricSession
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InspectorBiometricSessionTest {
    @Test
    fun unlockExpiresAfterGracePeriod() {
        InspectorBiometricSession.clear()
        InspectorBiometricSession.markUnlocked(nowMillis = 1_000L)

        assertTrue(
            InspectorBiometricSession.isUnlocked(
                gracePeriodSeconds = 120,
                nowMillis = 120_000L,
            ),
        )
        assertFalse(
            InspectorBiometricSession.isUnlocked(
                gracePeriodSeconds = 120,
                nowMillis = 122_001L,
            ),
        )
    }

    @Test
    fun clearAlwaysLocks() {
        InspectorBiometricSession.markUnlocked(nowMillis = 2_000L)
        InspectorBiometricSession.clear()
        assertFalse(
            InspectorBiometricSession.isUnlocked(
                gracePeriodSeconds = 300,
                nowMillis = 10_000L,
            ),
        )
    }
}
