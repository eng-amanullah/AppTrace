package com.apptrace.core

import com.apptrace.core.common.extensions.containsAnyIgnoreCase
import com.apptrace.core.common.extensions.containsIgnoreCase
import com.apptrace.core.common.extensions.equalsIgnoreCase
import com.apptrace.core.common.extensions.escapeSingleQuotes
import com.apptrace.core.common.extensions.isJsonCandidate
import com.apptrace.core.common.extensions.safeFileSlug
import com.apptrace.core.common.utils.sanitizeExportFileName
import com.apptrace.core.common.utils.DomainUtils
import com.apptrace.core.common.utils.UrlUtils
import com.apptrace.core.config.AppTraceConfig
import com.apptrace.core.format.AppTraceFormat
import com.apptrace.core.format.CurlFormatter
import com.apptrace.core.language.AppTraceLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppTraceCoreTest {
    @Test
    fun sanitizeHeadersMasksSensitiveKeysCaseInsensitively() {
        val config = AppTraceConfig()
        val result = config.sanitizeHeaders(
            mapOf("Authorization" to "Bearer secret", "Accept" to "application/json"),
        )
        assertEquals("••••••", result["Authorization"])
        assertEquals("application/json", result["Accept"])
    }

    @Test
    fun sanitizeBodyTruncatesLongStrings() {
        val config = AppTraceConfig(maxBodyLength = 5)
        val out = config.sanitizeBody("123456789")
        assertTrue(out?.startsWith("12345") == true)
        assertTrue(out?.contains("truncated 4 chars") == true)
    }

    @Test
    fun curlFormatterBuildsExpectedCommand() {
        val curl = CurlFormatter.format(
            method = "post",
            url = "https://api.example.com/items",
            headers = mapOf("Content-Type" to "application/json"),
            body = """{"name":"Book"}""",
        )
        assertTrue(curl.contains("curl -X POST"))
        assertTrue(curl.contains("-H 'Content-Type: application/json'"))
        assertTrue(curl.contains("--data-raw '{\"name\":\"Book\"}'"))
        assertTrue(curl.contains("'https://api.example.com/items'"))
    }

    @Test
    fun formattersAndStringsWork() {
        assertEquals("450 ms", AppTraceFormat.duration(450))
        assertEquals("1.25 s", AppTraceFormat.duration(1250))
        assertEquals("512 B", AppTraceFormat.bytes(512))
        assertEquals("2.0 KB", AppTraceFormat.bytes(2048))
        assertTrue(AppTraceFormat.fullDateTime(1_700_000_000_000L).contains("2023"))
        assertTrue(AppTraceFormat.safeFilename("GET /v1/users!", "har").endsWith(".har"))
        assertEquals("en", AppTraceLanguage.ENGLISH.code)
        assertEquals("bn", AppTraceLanguage.BANGLA.code)
        assertTrue("{\"ok\":true}".isJsonCandidate())
        assertEquals("api.example.com", UrlUtils.extractHost("https://api.example.com/v1/items?a=1"))
        assertEquals("/v1/items?a=1", UrlUtils.extractPathWithQuery("https://api.example.com/v1/items?a=1"))
        assertEquals(
            UrlUtils.parseQueryParams("https://api.example.com/v1/items?a=1"),
            listOf("a" to "1")
        )
        assertTrue("Unable to resolve host".containsIgnoreCase("resolve"))
        assertTrue("ENETUNREACH".containsAnyIgnoreCase("timeout", "enetunreach"))
        assertTrue("GET".equalsIgnoreCase("get"))
        assertEquals("it'\\''s", "it's".escapeSingleQuotes())
        assertEquals("get_users", "GET /users!".safeFileSlug())
    }

    @Test
    fun sanitizeExportFileNamePreventsTraversalAndResolvesExtension() {
        val name = sanitizeExportFileName(
            fileName = "../secret/../../session.har",
            mimeType = "application/json",
        )
        assertTrue(!name.contains(other = ".."))
        assertTrue(!name.contains(other = "/"))
        assertTrue(name.endsWith(suffix = ".har"))

        val fallback = sanitizeExportFileName(
            fileName = "////",
            mimeType = "text/plain",
        )
        assertEquals("apptrace_export.txt", fallback)
    }

    @Test
    fun mergeEffectiveDomainsSupportsAutoAndMultipleDomains() {
        val merged = DomainUtils.mergeEffectiveDomains(
            configuredDomains = setOf("api.example.com", "cdn.example.com"),
            legacyDomain = "legacy.example.com",
            capturedHosts = setOf("m.example.com", ""),
            fallbackDomain = "pkg.name",
        )
        assertEquals(
            setOf("api.example.com", "cdn.example.com", "legacy.example.com", "m.example.com"),
            merged,
        )

        val fallbackOnly = DomainUtils.mergeEffectiveDomains(
            configuredDomains = emptySet(),
            legacyDomain = " ",
            capturedHosts = emptySet(),
            fallbackDomain = "pkg.name",
        )
        assertEquals(setOf("pkg.name"), fallbackOnly)
    }
}
