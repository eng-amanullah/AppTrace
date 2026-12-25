package com.apptrace.feature.detail.network.composable

import org.junit.Assert.assertEquals
import org.junit.Test

class ReplayHeaderParserTest {

    @Test
    fun parseHeaderLinesHandlesColonsWhitespaceAndInvalidLines() {
        val raw = """
            Accept: application/json
            X-Trace: abc:123:xyz
            invalid-line-without-colon
            
              Content-Type : text/plain  
        """.trimIndent()

        val parsed = parseHeaderLines(raw)
        assertEquals(3, parsed.size)
        assertEquals("application/json", parsed["Accept"])
        assertEquals("abc:123:xyz", parsed["X-Trace"])
        assertEquals("text/plain", parsed["Content-Type"])
    }

    @Test
    fun isLargeReplayBodyGuardsTextEditorThreshold() {
        assertEquals(false, isLargeReplayBody(null))
        assertEquals(false, isLargeReplayBody("a".repeat(MAX_INLINE_REPLAY_BODY_CHARS)))
        assertEquals(true, isLargeReplayBody("a".repeat(MAX_INLINE_REPLAY_BODY_CHARS + 1)))
    }
}
