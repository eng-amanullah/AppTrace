package com.apptrace.feature.tools

import org.junit.Assert.assertEquals
import org.junit.Test

class ToolsPluginTest {
    @Test
    fun pluginMetadataMatchesExpectedSpec() {
        val plugin = ToolsPlugin()
        assertEquals("tools", plugin.key)
        assertEquals("Tools", plugin.label)
        assertEquals("apptrace", plugin.artifactId)
    }
}
