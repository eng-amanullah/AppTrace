package com.apptrace.feature.inspector.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PostmanHelpersTest {

    @Test
    fun isValidPostmanUrlAcceptsHttpAndHttpsOnly() {
        assertFalse(isValidPostmanUrl(""))
        assertFalse(isValidPostmanUrl("   "))
        assertFalse(isValidPostmanUrl("api.example.com/users"))
        assertFalse(isValidPostmanUrl("ftp://example.com"))
        assertTrue(isValidPostmanUrl("http://localhost:8080/health"))
        assertTrue(isValidPostmanUrl("https://api.example.com/v1/users"))
    }

    @Test
    fun parsePostmanHeadersTrimsAndPreservesColons() {
        val headers = parsePostmanHeaders(
            """
            Authorization: Bearer abc:def
            bad-line
              Accept : application/json
            """.trimIndent(),
        )
        assertEquals(2, headers.size)
        assertEquals("Bearer abc:def", headers["Authorization"])
        assertEquals("application/json", headers["Accept"])
    }
}
