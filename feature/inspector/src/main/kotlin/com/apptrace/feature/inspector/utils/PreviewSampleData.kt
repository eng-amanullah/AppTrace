package com.apptrace.feature.inspector.utils

import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.domain.model.AppTraceSettings
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.DbStoreType
import com.apptrace.domain.model.DbTable
import com.apptrace.domain.model.MockRule
import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.model.TraceEvent
import com.apptrace.domain.model.TraceEventType
import com.apptrace.feature.inspector.mvi.InspectorState

object PreviewSampleData {
    private const val now = 1_797_901_700_000L

    val successLog = NetworkLog(
        id = "log-1",
        method = "GET",
        url = "https://api.example.com/v1/products/1?include=reviews",
        requestTimeMillis = now - 5_000L,
        responseTimeMillis = now - 4_790L,
        durationMs = 210L,
        statusCode = 200,
        statusMessage = "OK",
        requestHeaders = mapOf(
            "Accept" to AppTraceConstants.MIME_JSON,
            "Authorization" to AppTraceConstants.REDACTED_PLACEHOLDER,
            "X-App-Version" to "5.0.23",
        ),
        responseHeaders = mapOf(
            "Content-Type" to "application/json; charset=UTF-8",
            "Cache-Control" to "max-age=60",
        ),
        responseBody = """{"id":1,"title":"Espresso Machine","price":199.99,"inStock":true,"rating":4.8,"tags":["coffee","kitchen"]}""",
        requestSizeBytes = 128L,
        responseSizeBytes = 1_240L,
        protocol = "h2",
        tlsVersion = "TLSv1.3",
        cipherSuite = "TLS_AES_128_GCM_SHA256",
        contentType = "application/json; charset=UTF-8",
    )

    val errorLog = NetworkLog(
        id = "log-2",
        method = "POST",
        url = "https://api.example.com/oauth2/token",
        requestTimeMillis = now - 2_000L,
        responseTimeMillis = now - 1_679L,
        durationMs = 321L,
        statusCode = 406,
        statusMessage = "Not Acceptable",
        requestHeaders = mapOf(
            "Content-Type" to AppTraceConstants.MIME_JSON,
            "X-Platform" to "Android",
            "X-Transaction-ID" to "46628681830876872",
        ),
        responseHeaders = mapOf(
            "Content-Type" to "application/json; charset=UTF-8",
            "X-Frame-Options" to "DENY",
        ),
        requestBody = """{"username":"demo_user","grantType":"password","remember":false}""",
        responseBody = """{"message":"Invalid username or password!","code":"AUTH_406","retryable":false}""",
        requestSizeBytes = 9_620L,
        responseSizeBytes = 78L,
        protocol = "http/1.1",
        tlsVersion = "TLSv1.3",
        cipherSuite = "TLS_AES_128_GCM_SHA256",
        contentType = AppTraceConstants.MIME_JSON,
    )

    val mockedSlowLog = NetworkLog(
        id = "log-3",
        method = "PUT",
        url = "http://staging.internal.local/v2/profile",
        requestTimeMillis = now - 10_000L,
        responseTimeMillis = now - 8_650L,
        durationMs = 1_350L,
        statusCode = 200,
        statusMessage = "MOCKED",
        requestBody = """{"name":"Amina Rahman"}""",
        responseBody = """{"updated":true,"mocked":true}""",
        requestSizeBytes = 240L,
        responseSizeBytes = 128L,
        protocol = "http/1.1",
        contentType = AppTraceConstants.MIME_JSON,
        isMocked = true,
        mockRuleId = "mock-1",
    )

    val networkFailLog = NetworkLog(
        id = "log-4",
        method = "DELETE",
        url = "https://api.example.com/v1/sessions/current",
        requestTimeMillis = now - 15_000L,
        responseTimeMillis = now - 14_500L,
        durationMs = 500L,
        error = "No internet connection",
        requestSizeBytes = 64L,
    )

    val sampleLogs = listOf(errorLog, successLog, mockedSlowLog, networkFailLog)

    val crashEvent = TraceEvent(
        id = "ev-1",
        type = TraceEventType.CRASH,
        title = "java.lang.IllegalStateException: Checkout state invalid",
        subtitle = "CheckoutScreen",
        meta = "Uncaught Exception",
        timestampMillis = now - 3_000L,
        details = "Expected cart total > 0 before submitting payment.",
        stackTrace = "at com.example.CheckoutViewModel.submit(CheckoutViewModel.kt:84)\nat com.example.CheckoutScreenKt.Checkout(CheckoutScreen.kt:142)",
    )

    val anrEvent = TraceEvent(
        id = "ev-2",
        type = TraceEventType.ANR,
        title = "Main Thread Blocked (5400 ms)",
        subtitle = "SharedPreferences.commit()",
        meta = "Main Thread Watchdog",
        timestampMillis = now - 7_000L,
        blockedMs = 5_400L,
        stackTrace = "at android.app.SharedPreferencesImpl.commit(SharedPreferencesImpl.java:510)",
    )

    val customEvent = TraceEvent(
        id = "ev-3",
        type = TraceEventType.EVENT,
        title = "checkout_completed",
        subtitle = "order_id=ORD-9921",
        meta = "Analytics",
        timestampMillis = now - 1_000L,
    )

    val sampleEvents = listOf(customEvent, crashEvent, anrEvent)

    val sampleMockRules = listOf(
        MockRule(
            id = "mock-1",
            method = "GET",
            pathPattern = "/products/1",
            statusCode = 200,
            delayMs = 150L,
            responseBody = """{"id":1,"mocked":true}""",
            enabled = true,
        ),
        MockRule(
            id = "mock-2",
            method = "POST",
            pathPattern = "/oauth2/token",
            statusCode = 500,
            delayMs = 300L,
            responseBody = """{"error":"Simulated outage"}""",
            enabled = false,
        ),
    )

    val sampleDbTables = listOf(
        DbTable(
            name = "users",
            type = DbStoreType.ROOM,
            columns = listOf("id", "name", "email"),
            rows = listOf(
                mapOf("id" to "1", "name" to "Amina", "email" to "amina@example.com"),
                mapOf("id" to "2", "name" to "Rahim", "email" to "rahim@example.com"),
            ),
            updatedAtMillis = now - 12_000L,
        ),
        DbTable(
            name = "app_prefs",
            type = DbStoreType.DATA_STORE,
            columns = listOf("key", "value"),
            rows = listOf(
                mapOf("key" to "theme", "value" to "dark"),
                mapOf("key" to "language", "value" to "en"),
            ),
            updatedAtMillis = now - 8_000L,
        ),
        DbTable(
            name = "auth_tokens",
            type = DbStoreType.SECURE_STORAGE,
            columns = listOf("key", "value"),
            rows = listOf(mapOf("key" to "access_token", "value" to "eyJhbGciOiJIUzI1NiJ9.secret")),
            updatedAtMillis = now - 2_000L,
            sensitive = true,
        ),
    )

    fun state(
        themeMode: AppTraceThemeMode = AppTraceThemeMode.LIGHT,
        activeHubTab: Int = 0,
        activeFeedPageIndex: Int = 0,
        logs: List<NetworkLog> = sampleLogs,
        events: List<TraceEvent> = sampleEvents,
        mockRules: List<MockRule> = sampleMockRules,
        dbTables: List<DbTable> = sampleDbTables,
    ): InspectorState = InspectorState(
        activeHubTab = activeHubTab,
        activeFeedPageIndex = activeFeedPageIndex,
        logs = logs,
        events = events,
        mockRules = mockRules,
        dbTables = dbTables,
        settings = AppTraceSettings(themeMode = themeMode),
    )
}
