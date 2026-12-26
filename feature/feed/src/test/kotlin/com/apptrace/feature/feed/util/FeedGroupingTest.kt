package com.apptrace.feature.feed.util

import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.model.TraceEvent
import com.apptrace.domain.model.TraceEventType
import com.apptrace.feature.inspector.mvi.UnifiedFeedItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedGroupingTest {

    @Test
    fun groupsNetworkLogsByMethodAndNormalizedPath() {
        val items = listOf(
            UnifiedFeedItem.Network(
                log = NetworkLog(
                    id = "1",
                    method = "GET",
                    url = "https://api.example.com/v1/users?page=2",
                    requestTimeMillis = 3000L,
                    statusCode = 200,
                    durationMs = 120L,
                ),
            ),
            UnifiedFeedItem.Network(
                log = NetworkLog(
                    id = "2",
                    method = "POST",
                    url = "https://api.example.com/v1/users",
                    requestTimeMillis = 2000L,
                    statusCode = 500,
                    durationMs = 300L,
                ),
            ),
            UnifiedFeedItem.Network(
                log = NetworkLog(
                    id = "3",
                    method = "GET",
                    url = "https://api.example.com/v1/users?page=1#top",
                    requestTimeMillis = 1000L,
                    statusCode = 200,
                    durationMs = 95L,
                ),
            ),
        )

        val groups = groupFeedItems(items = items)
        assertEquals(2, groups.size)

        val getGroup = groups[0]
        assertEquals("GET", getGroup.badge)
        assertEquals("/v1/users", getGroup.title)
        assertEquals(2, getGroup.items.size)
        assertTrue(getGroup.isGrouped)
        assertFalse(getGroup.isError)

        val postGroup = groups[1]
        assertEquals("POST", postGroup.badge)
        assertEquals("/v1/users", postGroup.title)
        assertEquals(1, postGroup.items.size)
        assertFalse(postGroup.isGrouped)
        assertTrue(postGroup.isError)
    }

    @Test
    fun groupsEventsCrashesAndAnrsSeparately() {
        val items = listOf(
            UnifiedFeedItem.Event(
                TraceEvent(id = "e1", type = TraceEventType.EVENT, title = "screen_view", meta = "Firebase", timestampMillis = 5000L),
            ),
            UnifiedFeedItem.Event(
                TraceEvent(id = "c1", type = TraceEventType.CRASH, title = "NullPointerException", timestampMillis = 4000L),
            ),
            UnifiedFeedItem.Event(
                TraceEvent(id = "a1", type = TraceEventType.ANR, title = "Main Thread Blocked", timestampMillis = 3000L),
            ),
            UnifiedFeedItem.Event(
                TraceEvent(id = "e2", type = TraceEventType.EVENT, title = "screen_view", meta = "Firebase", timestampMillis = 2000L),
            ),
            UnifiedFeedItem.Event(
                TraceEvent(id = "c2", type = TraceEventType.CRASH, title = "NullPointerException", timestampMillis = 1000L),
            ),
        )

        val groups = groupFeedItems(items = items)
        assertEquals(3, groups.size)

        assertEquals("EVENT", groups[0].badge)
        assertEquals(2, groups[0].items.size)
        assertFalse(groups[0].isError)

        assertEquals("CRASH", groups[1].badge)
        assertEquals(2, groups[1].items.size)
        assertTrue(groups[1].isError)

        assertEquals("ANR", groups[2].badge)
        assertEquals(1, groups[2].items.size)
        assertTrue(groups[2].isError)
    }

    @Test
    fun respectsPerCategoryGroupingFlags() {
        val items = listOf(
            UnifiedFeedItem.Network(
                log = NetworkLog(
                    id = "1",
                    method = "GET",
                    url = "https://api.example.com/v1/users?page=1",
                    requestTimeMillis = 3000L,
                    statusCode = 200,
                ),
            ),
            UnifiedFeedItem.Network(
                log = NetworkLog(
                    id = "2",
                    method = "GET",
                    url = "https://api.example.com/v1/users?page=2",
                    requestTimeMillis = 2000L,
                    statusCode = 200,
                ),
            ),
            UnifiedFeedItem.Event(
                TraceEvent(id = "c1", type = TraceEventType.CRASH, title = "NPE", timestampMillis = 1500L),
            ),
            UnifiedFeedItem.Event(
                TraceEvent(id = "c2", type = TraceEventType.CRASH, title = "NPE", timestampMillis = 1000L),
            ),
        )

        val groups = groupFeedItems(
            items = items,
            groupHttp = true,
            groupEvents = false,
            groupCrashes = false,
            groupAnrs = false,
        )

        // 1 grouped HTTP card + 2 ungrouped flat crash rows = 3 entries
        assertEquals(3, groups.size)
        assertTrue(groups[0].isGrouped)
        assertEquals(2, groups[0].items.size)
        assertFalse(groups[1].isGrouped)
        assertEquals(1, groups[1].items.size)
        assertFalse(groups[2].isGrouped)
        assertEquals(1, groups[2].items.size)
    }
}
