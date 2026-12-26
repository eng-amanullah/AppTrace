package com.apptrace.core.network

import com.apptrace.core.config.AppTraceConfig
import com.apptrace.domain.model.MockRule
import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.repository.MockRuleRepository
import com.apptrace.domain.repository.NetworkLogRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class AppTraceOkHttpInterceptorTest {
    private class FakeLogs : NetworkLogRepository {
        val state = MutableStateFlow<List<NetworkLog>>(value = emptyList())
        override val logs: StateFlow<List<NetworkLog>> = state
        override var maxLogs: Int = 500
        override fun add(log: NetworkLog) {
            state.value = listOf(log) + state.value
        }

        override fun clear() {
            state.value = emptyList()
        }
    }

    private class FakeMocks : MockRuleRepository {
        val state = MutableStateFlow<List<MockRule>>(value = emptyList())
        override val rules: StateFlow<List<MockRule>> = state
        override fun add(rule: MockRule) {
            state.value = listOf(rule) + state.value
        }

        override fun toggle(id: String) {}
        override fun remove(id: String) {}
        override fun findMatch(method: String, url: String): MockRule? =
            state.value.firstOrNull { it.matches(requestMethod = method, requestUrl = url) }

        override fun clear() {
            state.value = emptyList()
        }
    }

    @Test
    fun capturesProtocolHeadersAndBody() {
        val server = MockWebServer()
        server.enqueue(
            response = MockResponse().setResponseCode(200)
                .setHeader(name = "Content-Type", value = "application/json")
                .setBody("""{"ok":true}""")
        )
        server.start()
        try {
            val logs = FakeLogs()
            val client = OkHttpClient.Builder()
                .addInterceptor(
                    AppTraceOkHttpInterceptor(
                        logRepository = logs,
                        mockRuleRepository = FakeMocks(),
                        configProvider = { AppTraceConfig() },
                        isPausedProvider = { false })
                )
                .build()

            client.newCall(
                Request.Builder().url(server.url(path = "/ping"))
                    .addHeader(name = "Authorization", value = "Bearer secret").build(),
            ).execute().use { assertEquals(200, it.code) }

            val captured = logs.state.value.first()
            assertEquals("http/1.1", captured.protocol)
            assertEquals("••••••", captured.requestHeaders["Authorization"])
            assertEquals("""{"ok":true}""", captured.responseBody)
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun capturesUnmaskedHeadersWhenRedactionDisabled() {
        val server = MockWebServer()
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader(name = "Set-Cookie", value = "session=abc123")
                .setBody("""{"ok":true}"""),
        )
        server.start()
        try {
            val logs = FakeLogs()
            val client = OkHttpClient.Builder()
                .addInterceptor(
                    AppTraceOkHttpInterceptor(
                        logRepository = logs,
                        mockRuleRepository = FakeMocks(),
                        configProvider = { AppTraceConfig() },
                        isPausedProvider = { false },
                        redactHeadersProvider = { false },
                    ),
                )
                .build()

            client.newCall(
                Request.Builder().url(server.url(path = "/ping"))
                    .addHeader(name = "Authorization", value = "Bearer secret").build(),
            ).execute().use { assertEquals(200, it.code) }

            val captured = logs.state.value.first()
            assertEquals("Bearer secret", captured.requestHeaders["Authorization"])
            assertEquals("session=abc123", captured.responseHeaders["Set-Cookie"])
        } finally {
            server.shutdown()
        }
    }

    @Test
    fun servesActiveMockRuleWithoutNetworkCall() {
        val logs = FakeLogs()
        val mocks = FakeMocks()
        mocks.add(
            MockRule(
                id = "m1",
                method = "GET",
                pathPattern = "/mocked",
                statusCode = 201,
                responseBody = """{"m":1}"""
            )
        )
        val client = OkHttpClient.Builder()
            .addInterceptor(
                AppTraceOkHttpInterceptor(
                    logRepository = logs,
                    mockRuleRepository = mocks,
                    configProvider = { AppTraceConfig() },
                    isPausedProvider = { false })
            )
            .build()

        client.newCall(Request.Builder().url("https://example.invalid/mocked").build()).execute()
            .use {
                assertEquals(201, it.code)
                assertEquals("""{"m":1}""", it.body?.string())
            }
        assertTrue(logs.state.value.first().isMocked)
    }

    @Test
    fun mapsUnknownHostToNoInternetConnection() {
        val logs = FakeLogs()
        val client = OkHttpClient.Builder()
            .addInterceptor(
                AppTraceOkHttpInterceptor(
                    logRepository = logs,
                    mockRuleRepository = FakeMocks(),
                    configProvider = { AppTraceConfig() },
                    isPausedProvider = { false })
            )
            .build()

        val res = runCatching {
            client.newCall(Request.Builder().url("https://doesnotexist.invalid.test/a").build())
                .execute()
        }
        assertTrue(res.isFailure)
        assertEquals("No internet connection", logs.state.value.first().error)
    }

    @Test
    fun mapsTimeoutToRequestTimedOut() {
        val server = MockWebServer()
        server.enqueue(
            response = MockResponse().setHeadersDelay(500, unit = TimeUnit.MILLISECONDS)
                .setBody("slow")
        )
        server.start()
        try {
            val logs = FakeLogs()
            val client = OkHttpClient.Builder()
                .readTimeout(100, TimeUnit.MILLISECONDS)
                .addInterceptor(
                    AppTraceOkHttpInterceptor(
                        logRepository = logs,
                        mockRuleRepository = FakeMocks(),
                        configProvider = { AppTraceConfig() },
                        isPausedProvider = { false })
                )
                .build()

            val res = runCatching {
                client.newCall(Request.Builder().url(server.url("/slow")).build()).execute()
            }
            assertTrue(res.isFailure)
            assertEquals("Request timed out", logs.state.value.first().error)
        } finally {
            server.shutdown()
        }
    }
}
