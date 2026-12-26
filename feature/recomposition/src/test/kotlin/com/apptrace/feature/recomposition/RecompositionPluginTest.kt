package com.apptrace.feature.recomposition

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecompositionPluginTest {
    @Test
    fun pluginMetadataMatchesExpectedSpec() {
        val plugin = RecompositionPlugin()
        assertEquals("recomposition", plugin.key)
        assertEquals("Compose", plugin.label)
        assertTrue(plugin.supportsSearch)
        assertTrue(plugin.supportsClear)
    }
}
