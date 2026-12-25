package com.apptrace

import com.apptrace.core.config.AppTraceConfig
import com.apptrace.domain.model.DbStoreType
import com.apptrace.domain.model.DbTable
import com.apptrace.domain.model.MockRule
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class AppTraceNoOpTest {

    @Test
    fun noOpInterceptorPassesRequestsThroughUntouched() {
        val server = MockWebServer()
        server.enqueue(MockResponse().setResponseCode(202).setBody("ok-release"))
        server.start()
        try {
            val client = OkHttpClient.Builder()
                .addInterceptor(AppTrace.okhttpInterceptor())
                .build()

            client.newCall(Request.Builder().url(server.url("/health")).build()).execute().use { res ->
                assertEquals(202, res.code)
                assertEquals("ok-release", res.body?.string())
            }
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun noOpConfigStaysDisabledAndMethodsAreSafe() {
        assertFalse(AppTrace.config.enabled)
        assertEquals(77102, AppTrace.NOTIFICATION_PERMISSION_REQUEST_CODE)

        AppTrace.logEvent(title = "tap", subtitle = "home")
        AppTrace.logCrash(throwable = IllegalStateException("boom"))
        AppTrace.logAnr(title = "ANR", blockedMs = 5000L)
        AppTrace.trackRecomposition(name = "HomeScreen")
        AppTrace.addMockRule(MockRule(id = "r1", method = "GET", pathPattern = "/x", statusCode = 200))
        AppTrace.toggleMockRule("r1")
        AppTrace.removeMockRule("r1")
        AppTrace.registerDbTable(
            DbTable(
                name = "users",
                type = DbStoreType.ROOM,
                columns = listOf("id"),
                rows = emptyList(),
                updatedAtMillis = 0L,
            ),
        )
        AppTrace.refreshDbTables()
        AppTrace.clearDbTable("users")
        AppTrace.pruneExpiredLogs()
        AppTrace.clearAll()
        AppTrace.shutdown(clearData = true)
        AppTrace.refreshNotification()

        assertFalse(AppTraceConfig(enabled = false).enabled)
    }
}
