package com.apptrace.logcat

import com.apptrace.logcat.utils.LogcatParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LogcatParserTest {

    @Test
    fun parseLine_standardLine_extractsFieldsAndPid() {
        val line = "12-24 14:29:38.227 I/OkHttp(25508): --> GET https://api.example.com/v1/profile"
        val entry = LogcatParser.parseLine(id = 1L, line = line, targetPid = 25508)
        assertNotNull(entry)
        assertEquals("14:29:38.227", entry?.timestamp)
        assertEquals("I", entry?.level)
        assertEquals("OkHttp", entry?.tag)
        assertEquals(25508, entry?.pid)
        assertEquals("--> GET https://api.example.com/v1/profile", entry?.message)
    }

    @Test
    fun parseLine_paddedTagAndSpacedPid_matchesCleanly() {
        val ashmem = "12-24 14:29:40.228 E/ashmem  ( 2959): Pinning is deprecated since Android Q."
        val hwui = "12-24 14:29:40.239 W/HWUI    ( 2959): Unknown dataspace 0"

        val e1 = LogcatParser.parseLine(id = 1L, line = ashmem, targetPid = 2959)
        val e2 = LogcatParser.parseLine(id = 2L, line = hwui, targetPid = 2959)

        assertNotNull(e1)
        assertEquals("ashmem", e1?.tag)
        assertEquals("E", e1?.level)
        assertEquals(2959, e1?.pid)

        assertNotNull(e2)
        assertEquals("HWUI", e2?.tag)
        assertEquals("W", e2?.level)
        assertEquals(2959, e2?.pid)
    }

    @Test
    fun parseLine_bracketedTag_matchesCleanly() {
        val line = "12-24 15:02:48.474 D/VRI[AppTraceInspectorActivity](24654): getMiuiFreeformStackInfo"
        val entry = LogcatParser.parseLine(id = 3L, line = line, targetPid = 24654)
        assertNotNull(entry)
        assertEquals("VRI[AppTraceInspectorActivity]", entry?.tag)
        assertEquals(24654, entry?.pid)
    }

    @Test
    fun parseLine_mismatchedPid_returnsNull() {
        val line = "12-24 14:29:38.227 D/OtherApp(9999): should be ignored"
        assertNull(LogcatParser.parseLine(id = 1L, line = line, targetPid = 25508))
    }

    @Test
    fun parseLine_unparsedLineWithTargetPid_returnsNull() {
        assertNull(LogcatParser.parseLine(id = 1L, line = "some random warning without pid", targetPid = 25508))
        assertNull(LogcatParser.parseLine(id = 2L, line = "--------- beginning of main", targetPid = 25508))
    }

    @Test
    fun parseLine_withoutTargetPid_allowsUnparsedFallback() {
        val entry = LogcatParser.parseLine(id = 7L, line = "plain message", targetPid = null)
        assertNotNull(entry)
        assertEquals("Logcat", entry?.tag)
        assertEquals("plain message", entry?.message)
    }

    @Test
    fun isSystemNoise_filtersFrameworkOemAndStudioTags() {
        val noisyLines = listOf(
            "12-24 15:02:48.368 D/ViewRootImplStubImpl(24654): onAnimationUpdate, value: 0.28",
            "12-24 15:02:48.474 I/MIUIInput(24654): [MotionEvent] ACTION_DOWN",
            "12-24 15:02:48.617 D/InsetsController(24654): show(ime(), fromIme=false)",
            "12-24 15:02:48.620 I/ImeTracker(24654): onRequestShow",
            "12-24 15:02:48.615 I/HandWritingStubImpl(24654): getCurrentKeyboardType: 1",
            "12-24 15:02:48.820 W/WindowOnBackDispatcher(24654): sendCancelIfRunning",
            "12-24 15:07:56.623 V/studio.deploy(25508): Applying transforms with cached classes",
            "12-24 15:07:56.000 D/AppScoutStateMachine(25508): state changed",
            "12-24 14:29:40.239 W/HWUI    (25508): Unknown dataspace 0",
        )
        noisyLines.forEachIndexed { idx, line ->
            val entry = LogcatParser.parseLine(id = idx.toLong(), line = line)
            assertNotNull("Expected parsed entry for: $line", entry)
            assertTrue("Expected noise=true for: ${entry?.tag}", LogcatParser.isSystemNoise(entry!!))
        }
    }

    @Test
    fun isSystemNoise_filtersArtRuntimeMessages() {
        val artLines = listOf(
            "12-24 15:07:56.620 W/apptrace.sample(25508): hiddenapi: DexFile /data/data/...",
            "12-24 15:07:56.100 W/apptrace.sample(25508): Redefining intrinsic method java.lang.Thread.currentThread()",
            "12-24 14:29:41.202 W/apptrace.sample(25508): Method boolean Foo.bar() failed lock verification and will run slower.",
            "12-24 14:29:54.507 I/apptrace.sample(25508): Background concurrent mark compact GC freed 3326KB",
            "12-24 14:29:38.227 I/apptrace.sample(25508): Late-enabling -Xcheck:jni",
        )
        artLines.forEachIndexed { idx, line ->
            val entry = LogcatParser.parseLine(id = idx.toLong(), line = line)
            assertNotNull(entry)
            assertTrue("Expected ART noise=true for: ${entry?.message}", LogcatParser.isSystemNoise(entry!!))
        }
    }

    @Test
    fun isSystemNoise_keepsRealAppLogs() {
        val appLines = listOf(
            "12-24 15:08:00.001 D/CheckoutVM(25508): Submitting order #1042",
            "12-24 15:08:00.123 E/OkHttp(25508): HTTP 500 Internal Server Error",
            "12-24 15:08:00.200 I/AuthRepo(25508): Token refreshed successfully",
            "12-24 15:08:00.300 W/MyCache(25508): Cache miss for user_profile",
        )
        appLines.forEachIndexed { idx, line ->
            val entry = LogcatParser.parseLine(id = idx.toLong(), line = line, targetPid = 25508)
            assertNotNull(entry)
            assertFalse("Expected app log kept: ${entry?.tag}", LogcatParser.isSystemNoise(entry!!))
        }
    }
}
