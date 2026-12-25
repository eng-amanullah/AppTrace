package com.apptrace.core.network

import com.apptrace.core.config.AppTraceConfig
import com.apptrace.domain.model.MockRule
import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.model.NetworkSimulationMode
import com.apptrace.domain.repository.MockRuleRepository
import com.apptrace.domain.repository.NetworkLogRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.UnknownHostException

class NetworkSimulationAndReplayTest {

    private class FakeLogRepo : NetworkLogRepository {
        private val _logs = MutableStateFlow<List<NetworkLog>>(emptyList())
        override val logs: StateFlow<List<NetworkLog>> = _logs
        override var maxLogs: Int = 50
        override fun add(log: NetworkLog) { _logs.value = listOf(log) + _logs.value }
        override fun clear() { _logs.value = emptyList() }
    }

    private class FakeMockRepo : MockRuleRepository {
        override val rules: StateFlow<List<MockRule>> = MutableStateFlow(emptyList())
        override fun add(rule: MockRule) = Unit
        override fun toggle(id: String) = Unit
        override fun remove(id: String) = Unit
        override fun findMatch(method: String, url: String): MockRule? = null
        override fun clear() = Unit
    }

    @Test
    fun offlineSimulationThrowsAndRecordsLog() {
        val logRepo = FakeLogRepo()
        val client = OkHttpClient.Builder()
            .addInterceptor(
                AppTraceOkHttpInterceptor(
                    logRepository = logRepo,
                    mockRuleRepository = FakeMockRepo(),
                    configProvider = { AppTraceConfig() },
                    isPausedProvider = { false },
                    simulationModeProvider = { NetworkSimulationMode.OFFLINE },
                ),
            )
            .build()

        val err = runCatching {
            client.newCall(Request.Builder().url("https://example.com/test").build()).execute()
        }.exceptionOrNull()

        assertTrue(err is UnknownHostException)
        assertEquals("Simulated offline mode", logRepo.logs.value.single().error)
    }

    @Test
    fun server500SimulationReturnsSyntheticResponseWithoutNetwork() {
        val logRepo = FakeLogRepo()
        val client = OkHttpClient.Builder()
            .addInterceptor(
                AppTraceOkHttpInterceptor(
                    logRepository = logRepo,
                    mockRuleRepository = FakeMockRepo(),
                    configProvider = { AppTraceConfig() },
                    isPausedProvider = { false },
                    simulationModeProvider = { NetworkSimulationMode.SERVER_500 },
                ),
            )
            .build()

        client.newCall(Request.Builder().url("https://example.com/boom").build()).execute().use { res ->
            assertEquals(500, res.code)
            assertEquals("SIMULATED", res.message)
        }
        assertEquals(500, logRepo.logs.value.single().statusCode)
    }

    @Test
    fun replayBuildRequestStripsRedactedAndHopByHopHeaders() {
        val log = NetworkLog(
            id = "r1",
            method = "POST",
            url = "https://api.example.com/orders",
            requestTimeMillis = 1_000L,
            requestHeaders = mapOf(
                "Authorization" to "••••••",
                "Host" to "api.example.com",
                "Content-Length" to "12",
                "X-Custom" to "abc",
                "Content-Type" to "application/json",
            ),
            requestBody = """{"id":1}""",
        )

        val req = NetworkReplayClient.buildRequest(log)
        assertNull(req.header("Authorization"))
        assertNull(req.header("Host"))
        assertNull(req.header("Content-Length"))
        assertEquals("abc", req.header("X-Custom"))
        assertNotNull(req.body)

        val getReq = NetworkReplayClient.buildRequest(log, overrideMethod = "GET")
        assertNull(getReq.body)
    }

    @Test
    fun replayExecutesAgainstMockWebServerAndFormatsSummary() {
        val server = MockWebServer()
        server.enqueue(MockResponse().setResponseCode(201).setBody("""{"ok":true}"""))
        server.start()
        try {
            val log = NetworkLog(
                id = "r2",
                method = "POST",
                url = server.url("/create").toString(),
                requestTimeMillis = 1_000L,
                requestBody = """{"name":"item"}""",
            )
            val result = NetworkReplayClient.replay(log = log, clientOverride = OkHttpClient())
            assertTrue(result.isSuccess)
            assertEquals(201, result.statusCode)
            assertTrue(result.summary().contains("201"))
            assertFalse(result.summary().contains("failed"))
        } finally {
            server.shutdown()
        }
    }
}
