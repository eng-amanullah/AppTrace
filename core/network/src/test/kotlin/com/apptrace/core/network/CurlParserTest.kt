package com.apptrace.core.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class CurlParserTest {

    @Test
    fun parseReturnsNullForBlankOrInvalidInput() {
        assertNull(CurlParser.parse(""))
        assertNull(CurlParser.parse("   "))
        assertNull(CurlParser.parse("curl -H 'Accept: application/json'"))
    }

    @Test
    fun parseExtractsMethodUrlHeadersAndDefaultsPostWithBody() {
        val cmd = """
            curl 'https://api.example.com/v1/items' \
              -H 'Content-Type: application/json' \
              -H "Authorization: Bearer token-123" \
              --data-raw '{"name":"widget"}'
        """.trimIndent()

        val parsed = CurlParser.parse(cmd)
        assertNotNull(parsed)
        assertEquals("POST", parsed!!.method)
        assertEquals("https://api.example.com/v1/items", parsed.url)
        assertEquals("application/json", parsed.headers["Content-Type"])
        assertEquals("Bearer token-123", parsed.headers["Authorization"])
        assertEquals("""{"name":"widget"}""", parsed.body)
    }

    @Test
    fun parseRespectsExplicitMethodAndGetWithoutBody() {
        val parsed = CurlParser.parse("""curl -X DELETE https://api.example.com/v1/items/42 -H "X-Key: val:1"""")
        assertNotNull(parsed)
        assertEquals("DELETE", parsed!!.method)
        assertEquals("https://api.example.com/v1/items/42", parsed.url)
        assertEquals("val:1", parsed.headers["X-Key"])
        assertNull(parsed.body)
    }
}
