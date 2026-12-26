package com.apptrace.feature.lifecycle

import com.apptrace.feature.lifecycle.tracker.ActivityLifecycleTracker
import com.apptrace.feature.lifecycle.tracker.LifecycleEventEntry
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

    @Test
    fun recordScreenCapturesComposeScreenWithScreenKind() {
        ActivityLifecycleTracker.clear()
        ActivityLifecycleTracker.recordScreen(
            name = "com.example.ui.HomeScreen",
            event = "resumed",
            durationMs = 120L,
        )
        val entry = ActivityLifecycleTracker.entries.value.first()
        assertEquals("HomeScreen", entry.activityName)
        assertEquals("com.example.ui.HomeScreen", entry.fullName)
        assertEquals("RESUMED", entry.event)
        assertEquals(120L, entry.durationMs)
        assertEquals(LifecycleEventEntry.KIND_SCREEN, entry.kind)
        ActivityLifecycleTracker.clear()
    }
}
