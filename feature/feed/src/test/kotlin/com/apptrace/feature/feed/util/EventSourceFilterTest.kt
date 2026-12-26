package com.apptrace.feature.feed.util

import com.apptrace.domain.model.TraceEvent
import com.apptrace.domain.model.TraceEventType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EventSourceFilterTest {

    @Test
    fun singleSourceDoesNotShowMultipleFilter() {
        val events = listOf(
            TraceEvent(id = "1", type = TraceEventType.EVENT, title = "a", meta = "Firebase Analytics", timestampMillis = 1L),
            TraceEvent(id = "2", type = TraceEventType.EVENT, title = "b", meta = "Firebase Analytics", timestampMillis = 2L),
            TraceEvent(id = "3", type = TraceEventType.CRASH, title = "c", meta = "Main", timestampMillis = 3L),
        )
        val counts = eventSourceCounts(events = events)
        assertEquals(mapOf("Firebase Analytics" to 2), counts)
        assertFalse(hasMultipleEventSources(counts = counts))
    }

    @Test
    fun multipleSourcesReturnCountsAndEnableFilter() {
        val events = listOf(
            TraceEvent(id = "1", type = TraceEventType.EVENT, title = "screen_view", meta = "Firebase Analytics", timestampMillis = 1L),
            TraceEvent(id = "2", type = TraceEventType.EVENT, title = "checkout_tap", meta = "Mixpanel", timestampMillis = 2L),
            TraceEvent(id = "3", type = TraceEventType.EVENT, title = "purchase", meta = "Mixpanel", timestampMillis = 3L),
            TraceEvent(id = "4", type = TraceEventType.EVENT, title = "custom", meta = "", timestampMillis = 4L),
        )
        val counts = eventSourceCounts(events = events)
        assertEquals(
            mapOf(
                "Firebase Analytics" to 1,
                "Mixpanel" to 2,
                "Other" to 1,
            ),
            counts,
        )
        assertTrue(hasMultipleEventSources(counts = counts))
    }
}
