package com.apptrace.feature.detail.event.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EventPropertiesParserTest {

    @Test
    fun parsesAndroidBundleString() {
        val raw = "Bundle[{item_id=sku_42, currency=USD, value=19.99}]"
        val props = parseEventProperties(raw = raw)
        assertEquals(
            listOf(
                "item_id" to "sku_42",
                "currency" to "USD",
                "value" to "19.99",
            ),
            props,
        )
    }

    @Test
    fun parsesMultiLineKeyValueProperties() {
        val raw = "screen=Home\nuser_tier=pro\nretry_count=2"
        val props = parseEventProperties(raw = raw)
        assertEquals(
            listOf(
                "screen" to "Home",
                "user_tier" to "pro",
                "retry_count" to "2",
            ),
            props,
        )
    }

    @Test
    fun returnsEmptyForPlainTextOrStackTrace() {
        assertTrue(parseEventProperties(raw = "User tapped checkout button").isEmpty())
        assertTrue(parseEventProperties(raw = "at com.example.MainActivity.onCreate(MainActivity.kt:12)").isEmpty())
        assertTrue(parseEventProperties(raw = "Bundle[{}]").isEmpty())
        assertTrue(parseEventProperties(raw = null).isEmpty())
    }
}
