package com.apptrace.feature.inspector

import com.apptrace.feature.inspector.devtools.DeviceEnvSnapshot
import com.apptrace.feature.inspector.devtools.DeviceInfoCollector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceInfoCollectorTest {

    @Test
    fun normalizeDeeplinkValidatesScheme() {
        assertNull(DeviceInfoCollector.normalizeDeeplink(""))
        assertNull(DeviceInfoCollector.normalizeDeeplink("   "))
        assertNull(DeviceInfoCollector.normalizeDeeplink("/product/42"))
        assertEquals(
            "myapp://product/42",
            DeviceInfoCollector.normalizeDeeplink("  myapp://product/42  "),
        )
        assertEquals(
            "https://example.com/open",
            DeviceInfoCollector.normalizeDeeplink("https://example.com/open"),
        )
    }

    @Test
    fun deviceEnvSnapshotFormatsMarkdownReport() {
        val snap = DeviceEnvSnapshot(
            entries = listOf(
                "Package" to "com.example.app",
                "Android" to "15 (API 35)",
            ),
        )
        val report = snap.toReportText()
        assertTrue(report.contains("## AppTrace Device Report"))
        assertTrue(report.contains("- **Package:** com.example.app"))
        assertTrue(report.contains("- **Android:** 15 (API 35)"))
    }
}
