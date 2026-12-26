package com.apptrace.feature.lifecycle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LifecyclePluginTest {
    @Test
    fun pluginMetadataMatchesExpectedSpec() {
        val plugin = LifecyclePlugin()
        assertEquals("lifecycle", plugin.key)
        assertEquals("Lifecycle", plugin.label)
        assertTrue(plugin.supportsSearch)
        assertTrue(plugin.supportsClear)
    }
}
