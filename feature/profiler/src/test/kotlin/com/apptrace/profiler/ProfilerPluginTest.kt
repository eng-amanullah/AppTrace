package com.apptrace.profiler

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfilerPluginTest {

    @Test
    fun pluginExposesExpectedMetadata() {
        val plugin = ProfilerPlugin()
        assertEquals("profiler", plugin.key)
        assertEquals("Profiler", plugin.label)
        assertEquals("apptrace", plugin.artifactId)
        assertTrue(plugin.description.isNotBlank())
    }
}
