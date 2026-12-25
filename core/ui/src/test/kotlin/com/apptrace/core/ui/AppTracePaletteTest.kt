package com.apptrace.core.ui

import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppTracePaletteTest {

    @Test
    fun lightAndDarkFlagsAreCorrect() {
        assertFalse(AppTracePalette.Light.isDark)
        assertTrue(AppTracePalette.Dark.isDark)
    }

    @Test
    fun toneColorsMapExpectedPaletteTokens() {
        val light = AppTracePalette.Light
        assertEquals(light.success, light.toneFg(AppTraceTone.SUCCESS))
        assertEquals(light.warning, light.toneFg(AppTraceTone.WARNING))
        assertEquals(light.info, light.toneFg(AppTraceTone.INFO))
        assertEquals(light.error, light.toneFg(AppTraceTone.ERROR))

        assertEquals(light.successSoft, light.toneBg(AppTraceTone.SUCCESS))
        assertEquals(light.warningSoft, light.toneBg(AppTraceTone.WARNING))
        assertEquals(light.infoSoft, light.toneBg(AppTraceTone.INFO))
        assertEquals(light.errorSoft, light.toneBg(AppTraceTone.ERROR))
    }

    @Test
    fun methodColorIsCaseInsensitiveAndHandlesFallback() {
        val p = AppTracePalette.Dark
        assertEquals(p.info, p.methodColor("get"))
        assertEquals(p.info, p.methodColor("GET"))
        assertEquals(p.success, p.methodColor("post"))
        assertEquals(p.warning, p.methodColor("PUT"))
        assertEquals(p.warning, p.methodColor("patch"))
        assertEquals(p.error, p.methodColor("DELETE"))
        assertEquals(p.primary, p.methodColor("HEAD"))
    }
}
