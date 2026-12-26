package com.apptrace.feature.recomposition.tracker

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class RecompositionTrackerTest {

    @Before
    fun setUp() {
        RecompositionTracker.clear()
    }

    @After
    fun tearDown() {
        RecompositionTracker.clear()
    }

    @Test
    fun record_ignoresBlankNamesAndTrimsWhitespace() {
        RecompositionTracker.record(name = "")
        RecompositionTracker.record(name = "   ")
        RecompositionTracker.record(name = "  ProductCard  ", tag = "  Home  ")

        val entries = RecompositionTracker.entries.value
        assertEquals(1, entries.size)
        assertEquals("ProductCard", entries.first().name)
        assertEquals("Home", entries.first().tag)
        assertEquals(1, entries.first().count)
        assertEquals(RecompositionStability.STABLE, entries.first().stability)
    }

    @Test
    fun record_rapidBurstMarksComposableUnstableAndSortsFirst() {
        RecompositionTracker.record(name = "StaticHeader", tag = "Top")
        repeat(times = 25) {
            RecompositionTracker.record(name = "HotList", tag = "Feed")
        }

        val entries = RecompositionTracker.entries.value
        assertEquals(2, entries.size)
        assertEquals("HotList", entries[0].name)
        assertEquals(25, entries[0].count)
        assertEquals(RecompositionStability.UNSTABLE, entries[0].stability)
        assertTrue(entries[0].ratePerSecond >= 5f)

        assertEquals("StaticHeader", entries[1].name)
        assertEquals(1, entries[1].count)
        assertEquals(RecompositionStability.STABLE, entries[1].stability)
    }

    @Test
    fun clear_removesAllEntries() {
        RecompositionTracker.record(name = "CardA")
        RecompositionTracker.record(name = "CardB")
        assertEquals(2, RecompositionTracker.entries.value.size)

        RecompositionTracker.clear()
        assertTrue(RecompositionTracker.entries.value.isEmpty())
    }
}
