package com.apptrace.feature.tools.devtools

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeatureFlagRegistryTest {

    @After
    fun tearDown() {
        FeatureFlagRegistry.clearAll()
    }

    @Test
    fun registerAllHandlesBooleansStringsAndOtherTypes() {
        FeatureFlagRegistry.registerAll(
            mapOf(
                "dark_checkout" to true,
                "beta_banner" to false,
                "api_env" to "staging",
                "max_retries" to 3,
            ),
        )

        val entriesByKey = FeatureFlagRegistry.flags.value.associateBy { it.key }
        assertEquals(4, entriesByKey.size)
        assertTrue(entriesByKey.getValue("dark_checkout").isBoolean)
        assertEquals(true, FeatureFlagRegistry.getBoolean("dark_checkout", false))
        assertTrue(entriesByKey.getValue("beta_banner").isBoolean)
        assertEquals(false, FeatureFlagRegistry.getBoolean("beta_banner", true))
        assertFalse(entriesByKey.getValue("api_env").isBoolean)
        assertEquals("staging", FeatureFlagRegistry.getString("api_env", "prod"))
        assertFalse(entriesByKey.getValue("max_retries").isBoolean)
        assertEquals("3", FeatureFlagRegistry.getString("max_retries", "1"))
    }

    @Test
    fun registerAllPreservesExistingOverrides() {
        FeatureFlagRegistry.registerBoolean("new_ui", false)
        FeatureFlagRegistry.setOverride("new_ui", "true")

        FeatureFlagRegistry.registerAll(mapOf("new_ui" to false))

        assertEquals(true, FeatureFlagRegistry.getBoolean("new_ui", false))
    }
}
