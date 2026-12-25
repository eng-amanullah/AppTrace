package com.apptrace.core.ui

import com.apptrace.core.ui.components.collectCommonJsonContainerPaths
import com.apptrace.core.ui.components.parseCommonJsonIfValid
import com.apptrace.core.ui.components.tryFormatCommonPrettyJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CommonJsonHelpersTest {

    @Test
    fun parseCommonJsonIfValidHandlesObjectsArraysAndInvalidInput() {
        assertNull(parseCommonJsonIfValid(null))
        assertNull(parseCommonJsonIfValid("   "))
        assertNull(parseCommonJsonIfValid("plain text"))
        assertNull(parseCommonJsonIfValid("{broken"))

        assertNotNull(parseCommonJsonIfValid("""{"a":1}"""))
        assertNotNull(parseCommonJsonIfValid("""[1,2,3]"""))
    }

    @Test
    fun tryFormatCommonPrettyJsonFormatsValidJsonOnly() {
        assertNull(tryFormatCommonPrettyJson("not json"))

        val formatted = tryFormatCommonPrettyJson("""{"a":1,"b":[2,3]}""")
        assertNotNull(formatted)
        assertTrue(formatted!!.contains("\n"))
        assertTrue(formatted.contains("\"a\": 1"))
    }

    @Test
    fun collectCommonJsonContainerPathsCollectsNestedObjectsAndArrays() {
        val parsed = parseCommonJsonIfValid("""{"user":{"name":"Amina"},"items":[{"id":1},{}],"empty":[]}""")!!
        val paths = mutableListOf<String>()
        collectCommonJsonContainerPaths(element = parsed, path = "$", out = paths)

        assertEquals(listOf("$", "$.user", "$.items", "$.items[0]"), paths)
    }
}
