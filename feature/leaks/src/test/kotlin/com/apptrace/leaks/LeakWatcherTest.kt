package com.apptrace.leaks

import com.apptrace.leaks.utils.LeakWatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LeakWatcherTest {

    @Test
    fun pluginExposesExpectedMetadataAndClearResetsLeaks() {
        val plugin = LeaksPlugin()
        assertEquals("leaks", plugin.key)
        assertEquals("Leaks", plugin.label)
        assertEquals("apptrace", plugin.artifactId)

        LeakWatcher.clear()
        assertTrue(LeakWatcher.leaks.value.isEmpty())

        plugin.onClose()
        assertTrue(LeakWatcher.leaks.value.isEmpty())
    }

    @Test
    fun watchIncrementsWatchingCount() {
        val before = LeakWatcher.watchingCount.value
        val retained = Any()
        LeakWatcher.watch(target = retained, reason = "unit-test")
        assertTrue(LeakWatcher.watchingCount.value >= before + 1)
    }
}
