package com.apptrace.core

import com.apptrace.core.common.extensions.isHtmlCandidate
import com.apptrace.core.common.extensions.isHttpUrl
import com.apptrace.core.common.extensions.startsWithIgnoreCase
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StringExtensionsHelpersTest {
    @Test
    fun startsWithIgnoreCaseHandlesNullAndMixedCase() {
        assertFalse((null as String?).startsWithIgnoreCase("http"))
        assertTrue("HTTPS://Example.com".startsWithIgnoreCase("https://"))
        assertFalse("ftp://example.com".startsWithIgnoreCase("http://"))
    }

    @Test
    fun isHttpUrlAcceptsOnlyHttpAndHttps() {
        assertTrue("https://api.example.com".isHttpUrl())
        assertTrue("  HTTP://localhost:8080/test  ".isHttpUrl())
        assertFalse("".isHttpUrl())
        assertFalse("ftp://example.com".isHttpUrl())
        assertFalse((null as String?).isHttpUrl())
    }

    @Test
    fun isHtmlCandidateDetectsDoctypeAndHtmlTag() {
        assertTrue("<!doctype html><html></html>".isHtmlCandidate())
        assertTrue("   <HTML><body>hi</body></html>".isHtmlCandidate())
        assertFalse("{\"ok\":true}".isHtmlCandidate())
        assertFalse((null as String?).isHtmlCandidate())
    }
}
