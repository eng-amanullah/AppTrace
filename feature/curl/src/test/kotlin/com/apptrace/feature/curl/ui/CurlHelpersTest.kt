package com.apptrace.feature.curl.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CurlHelpersTest {

    @Test
    fun isValidCurlUrlAcceptsHttpAndHttpsOnly() {
        assertFalse(isValidCurlUrl(""))
        assertFalse(isValidCurlUrl("   "))
        assertFalse(isValidCurlUrl("api.example.com/users"))
        assertFalse(isValidCurlUrl("ftp://example.com"))
        assertTrue(isValidCurlUrl("http://localhost:8080/health"))
        assertTrue(isValidCurlUrl("https://api.example.com/v1/users"))
    }

    @Test
    fun parseCurlHeadersTrimsAndPreservesColons() {
        val headers = parseCurlHeaders(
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
