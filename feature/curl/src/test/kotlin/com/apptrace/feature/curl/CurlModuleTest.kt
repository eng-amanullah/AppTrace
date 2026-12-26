package com.apptrace.feature.curl

import org.junit.Assert.assertTrue
import org.junit.Test

class CurlModuleTest {
    @Test
    fun curlTabClassIsPresent() {
        val clazz = Class.forName("com.apptrace.feature.curl.CurlTabKt")
        assertTrue(clazz.declaredMethods.any { it.name == "CurlTab" })
    }
}
