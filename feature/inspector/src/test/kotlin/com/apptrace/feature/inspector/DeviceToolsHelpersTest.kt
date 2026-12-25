package com.apptrace.feature.inspector

import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.model.TraceEvent
import com.apptrace.domain.model.TraceEventType
import com.apptrace.feature.inspector.devtools.AppFileBrowser
import com.apptrace.feature.inspector.devtools.BackgroundJobRecord
import com.apptrace.feature.inspector.devtools.BackgroundJobStatus
import com.apptrace.feature.inspector.devtools.BackgroundJobsRegistry
import com.apptrace.feature.inspector.devtools.BugSnapshotBuilder
import com.apptrace.feature.inspector.devtools.DeviceEnvSnapshot
import com.apptrace.feature.inspector.devtools.FeatureFlagRegistry
import com.apptrace.feature.inspector.devtools.LayoutInspectorHelper
import com.apptrace.feature.inspector.devtools.LayoutNodeSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class DeviceToolsHelpersTest {

    @Test
    fun appFileBrowserListsSortsPreviewsAndDeletes() {
        val dir = Files.createTempDirectory("apptrace-browser-test").toFile()
        try {
            val subDir = File(dir, "sub").apply { mkdirs() }
            val textFile = File(dir, "alpha.txt").apply { writeText("0123456789") }
            File(subDir, "nested.txt").writeText("hi")

            val entries = AppFileBrowser.listEntries(dir)
            assertEquals(2, entries.size)
            assertTrue("directories sort first", entries[0].isDirectory)
            assertEquals("sub", entries[0].name)
            assertEquals("alpha.txt", entries[1].name)

            val preview = AppFileBrowser.readPreview(textFile, maxChars = 5)
            assertTrue(preview.startsWith("01234"))
            assertTrue(preview.contains("truncated"))

            assertEquals("512 B", AppFileBrowser.formatSize(512L))
            assertEquals("2.0 KB", AppFileBrowser.formatSize(2_048L))
            assertEquals("1.0 MB", AppFileBrowser.formatSize(1_048_576L))

            assertTrue(AppFileBrowser.deleteEntry(subDir))
            assertFalse(subDir.exists())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun featureFlagRegistryRegistersOverridesAndResets() {
        FeatureFlagRegistry.clearAll()
        FeatureFlagRegistry.registerBoolean("new_checkout", defaultValue = false)
        FeatureFlagRegistry.registerString("banner_text", defaultValue = "Welcome")

        assertFalse(FeatureFlagRegistry.getBoolean("new_checkout", true))
        assertEquals("Welcome", FeatureFlagRegistry.getString("banner_text", "fallback"))

        FeatureFlagRegistry.setOverride("new_checkout", "true")
        FeatureFlagRegistry.setOverride("banner_text", "Promo!")
        assertTrue(FeatureFlagRegistry.getBoolean("new_checkout", false))
        assertEquals("Promo!", FeatureFlagRegistry.getString("banner_text", "fallback"))

        FeatureFlagRegistry.clearOverride("new_checkout")
        assertFalse(FeatureFlagRegistry.getBoolean("new_checkout", true))
        assertEquals("Promo!", FeatureFlagRegistry.getString("banner_text", "fallback"))

        FeatureFlagRegistry.clearAll()
        assertTrue(FeatureFlagRegistry.flags.value.isEmpty())
    }

    @Test
    fun layoutInspectorHelperFormatsTreeAndHandlesNullRoot() {
        assertTrue(LayoutInspectorHelper.captureTree(null).isEmpty())

        val formatted = LayoutInspectorHelper.formatTree(
            listOf(
                LayoutNodeSnapshot(0, "FrameLayout", 1080, 2400, "0,0,0,0", visible = true),
                LayoutNodeSnapshot(1, "TextView", 200, 48, "8,4,8,4", visible = false),
            ),
        )
        assertTrue(formatted.contains("FrameLayout (1080x2400px"))
        assertTrue(formatted.contains("  TextView (200x48px, pad 8,4,8,4) [HIDDEN]"))
    }

    @Test
    fun backgroundJobsRegistryUpsertsAndClears() {
        BackgroundJobsRegistry.clear()
        val j1 = BackgroundJobRecord("j1", "SyncWorker", BackgroundJobStatus.RUNNING, retryCount = 1)
        val j2 = BackgroundJobRecord("j1", "SyncWorker", BackgroundJobStatus.FAILED, retryCount = 2, lastError = "timeout")

        BackgroundJobsRegistry.record(j1)
        assertEquals(BackgroundJobStatus.RUNNING, BackgroundJobsRegistry.jobs.value.single().status)

        BackgroundJobsRegistry.record(j2)
        assertEquals(1, BackgroundJobsRegistry.jobs.value.size)
        assertEquals(BackgroundJobStatus.FAILED, BackgroundJobsRegistry.jobs.value.single().status)

        BackgroundJobsRegistry.clear()
        assertTrue(BackgroundJobsRegistry.jobs.value.isEmpty())
    }

    @Test
    fun bugSnapshotBuilderBundlesAllSections() {
        val snap = DeviceEnvSnapshot(entries = listOf("Package" to "com.example.app"))
        val logs = listOf(
            NetworkLog(
                id = "l1",
                method = "GET",
                url = "https://api.example.com/v1/users",
                requestTimeMillis = 1_000L,
                statusCode = 500,
                durationMs = 420L,
            ),
        )
        val events = listOf(
            TraceEvent(
                id = "e1",
                type = TraceEventType.CRASH,
                title = "IllegalStateException",
                subtitle = "Checkout",
                timestampMillis = 2_000L,
            ),
        )
        val jobs = listOf(
            BackgroundJobRecord("j1", "UploadWorker", BackgroundJobStatus.FAILED, retryCount = 3, lastError = "500"),
        )

        val md = BugSnapshotBuilder.buildMarkdown(snap, logs, events, jobs)
        assertTrue(md.contains("## AppTrace Device Report"))
        assertTrue(md.contains("`GET` /v1/users → **500** (420ms)"))
        assertTrue(md.contains("[CRASH] **IllegalStateException** Checkout"))
        assertTrue(md.contains("[FAILED] UploadWorker (retries: 3) — 500"))
    }
}
