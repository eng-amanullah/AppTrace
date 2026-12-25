package com.apptrace.feature.detail.network.composable

import com.apptrace.core.ui.theme.AppTracePalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PayloadJsonHelpersTest {

    @Test
    fun parseJsonIfValidHandlesValidAndInvalidPayloads() {
        assertNull(parseJsonIfValid(null))
        assertNull(parseJsonIfValid("hello"))
        assertNull(parseJsonIfValid("[invalid"))
        assertNotNull(parseJsonIfValid("""{"key":"value"}"""))
    }

    @Test
    fun findAllMatchOffsetsIsCaseInsensitiveAndMatchesCompactColon() {
        val text = """{"name":"Alice","Name":"Bob"}"""
        val offsets = findAllMatchOffsets(text, "name")
        assertEquals(2, offsets.size)

        val compactOffsets = findAllMatchOffsets(text, "\"name\" : \"Alice\"")
        assertEquals(1, compactOffsets.size)
        assertEquals(1, compactOffsets[0])

        assertTrue(findAllMatchOffsets(text, "   ").isEmpty())
    }

    @Test
    fun collectContainerPathsRespectsMaxPaths() {
        val parsed = parseJsonIfValid("""{"a":{"b":{"c":{"d":1}}}}""")!!
        val limited = mutableListOf<String>()
        collectContainerPaths(parsed, "$", limited, maxPaths = 2)
        assertEquals(2, limited.size)
    }

    @Test
    fun highlightSearchReturnsSpansForMatches() {
        val result = highlightSearch(
            text = "alpha beta alpha",
            query = "alpha",
            palette = AppTracePalette.Light,
            activeMatchIndex = 0,
        )
        assertEquals("alpha beta alpha", result.text)
        assertEquals(2, result.spanStyles.size)
    }
}
