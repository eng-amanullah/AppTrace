package com.apptrace.sample

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.apptrace.AppTrace
import com.apptrace.core.config.AppTraceConfig
import com.apptrace.core.ui.R as CoreUiR
import com.apptrace.domain.model.DbStoreType
import com.apptrace.domain.model.DbTable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import java.net.SocketTimeoutException

class MainActivity : ComponentActivity() {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private var cachedMaxAgeTimestamp: Long = 0L
    private var cachedMaxAgeBody: String? = null

    /**
     * Offline demo OkHttp client routed through [AppTrace.okhttpInterceptor] so every
     * UI state (long URL/path, headers/body, empty headers, empty 204, 406 error, large JSON,
     * timeout) can be previewed immediately without internet access.
     */
    private val demoClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor(AppTrace.okhttpInterceptor())
            .addInterceptor { chain ->
                val req = chain.request()
                val path = req.url.encodedPath
                when {
                    path.endsWith("/demo/timeout") ->
                        throw SocketTimeoutException("Simulated connect timeout after 10000ms")

                    path.endsWith("/demo/empty-204") -> Response.Builder()
                        .request(request = req)
                        .protocol(protocol = Protocol.HTTP_1_1)
                        .code(code = 204)
                        .message(message = "No Content")
                        .body(body = "".toResponseBody(contentType = null))
                        .build()

                    path.endsWith("/demo/no-headers-body") -> Response.Builder()
                        .request(request = req)
                        .protocol(protocol = Protocol.HTTP_1_1)
                        .code(code = 200)
                        .message(message = "OK")
                        .body(
                            body = """{"nonce":"9f41b2c8-77d1-4a0e","expiresIn":300,"mocked":true}"""
                                .toResponseBody(contentType = jsonMediaType),
                        )
                        .build()

                    path.endsWith("/demo/error-406") -> Response.Builder()
                        .request(request = req)
                        .protocol(protocol = Protocol.HTTP_1_1)
                        .code(code = 406)
                        .message(message = "Not Acceptable")
                        .header(name = "Content-Type", value = "application/json;charset=UTF-8")
                        .header(name = "Cache-Control", value = "no-cache, no-store")
                        .header(name = "X-Trace-Id", value = "46628681830876872")
                        .body(
                            body = """{"status":false,"code":"406.101.002","message":"Invalid username or password!"}"""
                                .toResponseBody(contentType = jsonMediaType),
                        )
                        .build()

                    path.endsWith("/demo/cached-max-age") -> {
                        val now = System.currentTimeMillis()
                        val existingBody = cachedMaxAgeBody
                        val isHit = existingBody != null && (now - cachedMaxAgeTimestamp) < 60_000L
                        if (isHit) {
                            val cachedResp = Response.Builder()
                                .request(request = req)
                                .protocol(protocol = Protocol.HTTP_1_1)
                                .code(code = 200)
                                .message(message = "OK")
                                .header(name = "Content-Type", value = "application/json;charset=UTF-8")
                                .header(name = "Cache-Control", value = "public, max-age=60")
                                .receivedResponseAtMillis(receivedResponseAtMillis = cachedMaxAgeTimestamp)
                                .sentRequestAtMillis(sentRequestAtMillis = cachedMaxAgeTimestamp)
                                .build()
                            Response.Builder()
                                .request(request = req)
                                .protocol(protocol = Protocol.HTTP_1_1)
                                .code(code = 200)
                                .message(message = "OK")
                                .header(name = "Content-Type", value = "application/json;charset=UTF-8")
                                .header(name = "Cache-Control", value = "public, max-age=60")
                                .cacheResponse(cacheResponse = cachedResp)
                                .body(body = existingBody.toResponseBody(contentType = jsonMediaType))
                                .build()
                        } else {
                            val freshBody = """{"status":true,"cacheMaxAgeSec":60,"servedAtMillis":$now,"items":["alpha","beta"]}"""
                            cachedMaxAgeTimestamp = now
                            cachedMaxAgeBody = freshBody
                            Response.Builder()
                                .request(request = req)
                                .protocol(protocol = Protocol.HTTP_1_1)
                                .code(code = 200)
                                .message(message = "OK")
                                .header(name = "Content-Type", value = "application/json;charset=UTF-8")
                                .header(name = "Cache-Control", value = "public, max-age=60")
                                .body(body = freshBody.toResponseBody(contentType = jsonMediaType))
                                .build()
                        }
                    }

                    path.endsWith("/demo/large-catalog") -> Response.Builder()
                        .request(request = req)
                        .protocol(protocol = Protocol.HTTP_1_1)
                        .code(code = 200)
                        .message(message = "OK")
                        .header(name = "Content-Type", value = "application/json;charset=UTF-8")
                        .header(name = "X-Cache", value = "MISS")
                        .body(
                            body = buildHugeCatalogJson(itemCount = 7_500)
                                .toResponseBody(contentType = jsonMediaType),
                        )
                        .build()

                    else -> Response.Builder()
                        .request(request = req)
                        .protocol(protocol = Protocol.HTTP_1_1)
                        .code(code = 200)
                        .message(message = "OK")
                        .header(name = "Content-Type", value = "application/json;charset=UTF-8")
                        .header(name = "X-Request-Id", value = "req-918273645")
                        .body(
                            body = """{"deviceId":"c8a91f02-99b4-41d0","status":"verified","appVersion":"5.0.23-stage"}"""
                                .toResponseBody(contentType = jsonMediaType),
                        )
                        .build()
                }
            }
            .build()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        AppTrace.init(
            context = this,
            config = AppTraceConfig(redactedHeaders = emptySet()),
        )
        installLeakWatcherIfAvailable()
        val statusInitial = getString(CoreUiR.string.apptrace_sample_status_initial)
        val statusLoggedCrash = getString(CoreUiR.string.apptrace_sample_status_logged_crash)
        val statusLoggedAnr = getString(CoreUiR.string.apptrace_sample_status_logged_anr)
        val statusLoggedEvent = getString(CoreUiR.string.apptrace_sample_status_logged_event)

        setContent {
            val scope = rememberCoroutineScope()
            var status by remember { mutableStateOf(value = statusInitial) }

            fun triggerDemoRequest(label: String, request: Request) {
                scope.launch {
                    status = "Calling $label..."
                    val result = withContext(context = Dispatchers.IO) {
                        runCatching {
                            demoClient.newCall(request = request).execute().use { res ->
                                "$label → HTTP ${res.code} ${res.message}"
                            }
                        }.getOrElse { err ->
                            "$label → Error: ${err.message}"
                        }
                    }
                    status = result
                }
            }

            AppTrace.Overlay(context = this) {
                MaterialTheme {
                    Scaffold { padding ->
                        Column(
                            verticalArrangement = Arrangement.spacedBy(space = 10.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(state = rememberScrollState())
                                .padding(paddingValues = padding)
                                .padding(all = 16.dp),
                        ) {
                            Text(
                                text = stringResource(id = CoreUiR.string.apptrace_sample_title),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                            )

                            Text(
                                text = status,
                                style = MaterialTheme.typography.bodyMedium,
                            )

                            Button(
                                onClick = {
                                    val req = Request.Builder()
                                        .url(
                                            "https://api-gateway-staging-internal.enterprise-platform-services.example.com" +
                                                "/api/v4/organizations/998877665544/workspaces/digital-commerce-south-asia" +
                                                "/product-offering-qualification/customer-eligibility/bundles/promotions/active" +
                                                "?channel=ANDROID_MOBILE_APP&appVersion=5.0.23-stage-rc12" +
                                                "&partnerId=BD20008376_RETAILER_ENTERPRISE&correlationId=46628681-8308-7687-99aa-bbccddeeff00" +
                                                "&includeExpired=false&sortBy=priorityDescending",
                                        )
                                        .header(
                                            name = "Authorization",
                                            value = "Bearer eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiJCRDIwMDA4Mzc2In0.signature-long-demo",
                                        )
                                        .header(
                                            name = "X-Correlation-Id",
                                            value = "46628681-8308-7687-99aa-bbccddeeff00",
                                        )
                                        .get()
                                        .build()
                                    triggerDemoRequest(label = "Long URL 200", request = req)
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(text = "Call Long URL & Endpoint (Offline)")
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                            Text(
                                text = "UI State Demos (Offline)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val req = Request.Builder()
                                            .url("https://api.example.com/demo/full-200")
                                            .header(
                                                name = "Authorization",
                                                value = "Bearer eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9.sample-long-token-value-for-expand-toggle",
                                            )
                                            .header(name = "X-App-Version", value = "5.0.23-stage")
                                            .post(
                                                body = """{"deviceId":"c8a91f02","platform":"ANDROID"}"""
                                                    .toRequestBody(contentType = jsonMediaType),
                                            )
                                            .build()
                                        triggerDemoRequest(label = "200 Full", request = req)
                                    },
                                    modifier = Modifier.weight(weight = 1f),
                                ) {
                                    Text(text = "200 Full")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val req = Request.Builder()
                                            .url("https://api.example.com/demo/error-406")
                                            .header(name = "X-Partner-Type", value = "RET")
                                            .post(
                                                body = """{"username":"demo","grantType":"password"}"""
                                                    .toRequestBody(contentType = jsonMediaType),
                                            )
                                            .build()
                                        triggerDemoRequest(label = "406 Error", request = req)
                                    },
                                    modifier = Modifier.weight(weight = 1f),
                                ) {
                                    Text(text = "406 Error")
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val req = Request.Builder()
                                            .url("https://api.example.com/demo/no-headers-body")
                                            .post(
                                                body = """{"deviceId":"c8a91f02","timestamp":1798014104}"""
                                                    .toRequestBody(contentType = jsonMediaType),
                                            )
                                            .build()
                                        triggerDemoRequest(label = "No Headers + Body", request = req)
                                    },
                                    modifier = Modifier.weight(weight = 1f),
                                ) {
                                    Text(text = "No Headers")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val req = Request.Builder()
                                            .url("https://api.example.com/demo/empty-204")
                                            .delete()
                                            .build()
                                        triggerDemoRequest(label = "Empty 204", request = req)
                                    },
                                    modifier = Modifier.weight(weight = 1f),
                                ) {
                                    Text(text = "Empty 204")
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            val payload = withContext(context = Dispatchers.Default) {
                                                buildLargeRequestPayloadJson(orderCount = 3_600)
                                            }
                                            val req = Request.Builder()
                                                .url("https://api.example.com/demo/large-catalog")
                                                .header(name = "Accept", value = "application/json")
                                                .header(name = "Content-Type", value = "application/json")
                                                .post(body = payload.toRequestBody(contentType = jsonMediaType))
                                                .build()
                                            triggerDemoRequest(label = "Large JSON", request = req)
                                        }
                                    },
                                    modifier = Modifier.weight(weight = 1f),
                                ) {
                                    Text(text = "Large JSON")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val req = Request.Builder()
                                            .url("https://api.example.com/demo/timeout")
                                            .get()
                                            .build()
                                        triggerDemoRequest(label = "Timeout", request = req)
                                    },
                                    modifier = Modifier.weight(weight = 1f),
                                ) {
                                    Text(text = "Timeout Err")
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    val req = Request.Builder()
                                        .url("https://api.example.com/demo/cached-max-age")
                                        .header(name = "Accept", value = "application/json")
                                        .get()
                                        .build()
                                    triggerDemoRequest(label = "Cached (max-age)", request = req)
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(text = "Cached (max-age=60s)")
                            }

                            OutlinedButton(
                                onClick = {
                                    seedDemoData()
                                    status = "Seeded Local DB tables & Preference stores"
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(text = "Seed DB & Prefs")
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        AppTrace.logCrash(
                                            throwable = IllegalStateException("Simulated checkout crash"),
                                            subtitle = "CheckoutScreen",
                                        )
                                        status = statusLoggedCrash
                                    },
                                    modifier = Modifier.weight(weight = 1f),
                                ) {
                                    Text(text = stringResource(id = CoreUiR.string.apptrace_sample_action_log_crash))
                                }
                                OutlinedButton(
                                    onClick = {
                                        AppTrace.logAnr(
                                            title = "Main thread stalled",
                                            blockedMs = 5400L,
                                            subtitle = "Prefs.commit",
                                        )
                                        status = statusLoggedAnr
                                    },
                                    modifier = Modifier.weight(weight = 1f),
                                ) {
                                    Text(text = stringResource(id = CoreUiR.string.apptrace_sample_action_log_anr))
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        AppTrace.logEvent(
                                            title = "button_clicked",
                                            subtitle = "home_screen",
                                        )
                                        status = statusLoggedEvent
                                    },
                                    modifier = Modifier.weight(weight = 1f),
                                ) {
                                    Text(text = stringResource(id = CoreUiR.string.apptrace_sample_action_log_event))
                                }
                                OutlinedButton(
                                    onClick = {
                                        val leaked = Any()
                                        simulatedLeaks.add(element = leaked)
                                        watchLeakIfAvailable(
                                            target = leaked,
                                            reason = "Simulated retained sample object",
                                        )
                                        status = "Watching simulated leak — check Device Studio → Leaks in 6s"
                                    },
                                    modifier = Modifier.weight(weight = 1f),
                                ) {
                                    Text(text = "Simulate Leak")
                                }
                            }

                            LiveRecomposeTickerCard()

                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        repeat(times = 12) { idx ->
                                            AppTrace.trackRecomposition(
                                                name = if (idx % 3 == 0) "SampleHeader" else "ProductCard",
                                                tag = "SampleScreen",
                                            )
                                            kotlinx.coroutines.delay(timeMillis = 80L)
                                        }
                                        status = "Tracked 12 recompositions — check Device Studio → Compose"
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(text = "Simulate Recomposition")
                            }

                            Button(
                                onClick = { AppTrace.openInspector(context = this@MainActivity) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                            ) {
                                Text(text = stringResource(id = CoreUiR.string.apptrace_sample_action_open_inspector))
                            }
                        }
                    }
                }
            }
        }
    }

    private fun seedDemoData() {
        val now = System.currentTimeMillis()

        // Local DB: Multi-row table with mixed types (tests expansion & pagination)
        val sessionRows = (1..25).map { idx ->
            mapOf(
                "id" to idx.toString(),
                "userId" to "BD${20008300 + idx}",
                "tokenExpiry" to (1798017600L + idx * 3600L).toString(),
                "partnerType" to when (idx % 3) {
                    0 -> "DIST"
                    1 -> "RET"
                    else -> "SE"
                },
                "isMigrated" to if (idx % 2 == 0) "1" else "0",
                "lastError" to if (idx % 5 == 0) "TOKEN_REFRESH_PENDING" else null,
            )
        }
        AppTrace.registerDbTable(
            DbTable(
                name = "user_sessions",
                type = DbStoreType.ROOM,
                columns = listOf("id", "userId", "tokenExpiry", "partnerType", "isMigrated", "lastError"),
                rows = sessionRows,
                updatedAtMillis = now,
            ),
        )

        // Local DB: SQLite table with feature flags
        AppTrace.registerDbTable(
            DbTable(
                name = "feature_flags",
                type = DbStoreType.SQLITE,
                columns = listOf("flagKey", "enabled", "rolloutPct", "environment", "notes"),
                rows = listOf(
                    mapOf("flagKey" to "mock_v2", "enabled" to "true", "rolloutPct" to "100", "environment" to "stage", "notes" to "Enabled for QA"),
                    mapOf("flagKey" to "new_checkout", "enabled" to "false", "rolloutPct" to "25", "environment" to "prod", "notes" to "A/B test cohort B"),
                    mapOf("flagKey" to "biometric_gate", "enabled" to "true", "rolloutPct" to "50", "environment" to "stage", "notes" to null),
                ),
                updatedAtMillis = now,
            ),
        )

        // Local DB: Empty table (tests empty state)
        AppTrace.registerDbTable(
            DbTable(
                name = "pending_uploads",
                type = DbStoreType.ROOM,
                columns = listOf("id", "filePath", "retryCount", "createdAt"),
                rows = emptyList(),
                updatedAtMillis = now,
            ),
        )

        // Preferences: SharedPreferences XML with String (long & short), Boolean, Long, Double, Null/Empty
        AppTrace.registerDbTable(
            DbTable(
                name = "cockpit_prefs.xml",
                type = DbStoreType.SHARED_PREFS,
                columns = listOf("key", "value"),
                rows = listOf(
                    mapOf(
                        "key" to "cached_auth_jwt",
                        "value" to "eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiJCRDIwMDA4Mzc2IiwiaXNzIjoiY29ja3BpdC1zdGFnZSIsInJvbGUiOiJSRVRBSUxFUiJ9.k9vX2mP8qL4wN7rT1yZ6cB3nM5vC8xZ0",
                    ),
                    mapOf("key" to "user_id", "value" to "BD20008376"),
                    mapOf("key" to "is_migrated", "value" to "true"),
                    mapOf("key" to "dark_mode_override", "value" to "false"),
                    mapOf("key" to "environment", "value" to "stage"),
                    mapOf("key" to "last_sync_epoch", "value" to "1798014105"),
                    mapOf("key" to "retry_backoff_factor", "value" to "1.5"),
                    mapOf("key" to "empty_note", "value" to ""),
                    mapOf("key" to "nullable_tag", "value" to null),
                ),
                updatedAtMillis = now,
            ),
        )

        // Preferences: DataStore
        AppTrace.registerDbTable(
            DbTable(
                name = "app_prefs",
                type = DbStoreType.DATA_STORE,
                columns = listOf("key", "value"),
                rows = listOf(
                    mapOf("key" to "theme", "value" to "system"),
                    mapOf("key" to "language", "value" to "en"),
                    mapOf("key" to "onboarding_done", "value" to "true"),
                    mapOf("key" to "session_count", "value" to "42"),
                ),
                updatedAtMillis = now,
            ),
        )

        // Preferences: SecureStorage (sensitive)
        AppTrace.registerDbTable(
            DbTable(
                name = "auth_tokens",
                type = DbStoreType.SECURE_STORAGE,
                columns = listOf("key", "value"),
                rows = listOf(
                    mapOf("key" to "access_token", "value" to "eyJhbGciOiJIUzI1NiJ9.secret_payload_signature"),
                    mapOf("key" to "refresh_token", "value" to "rt_9f8e7d6c5b4a3210"),
                    mapOf("key" to "biometric_enrolled", "value" to "true"),
                ),
                updatedAtMillis = now,
                sensitive = true,
            ),
        )
    }

    private fun buildLargeRequestPayloadJson(orderCount: Int): String = buildString(capacity = orderCount * 300) {
        append("""{"batchId":"BATCH-2026-1225","retailerCode":"RET-44902","submittedAt":"2026-12-25T10:15:00Z","channel":"POS_ANDROID","totalOrders":$orderCount,"orders":[""")
        for (i in 1..orderCount) {
            if (i > 1) append(',')
            val amount = 20 + (i * 13) % 950
            val channel = if (i % 3 == 0) "APP" else "POS"
            val msisdn = "017" + (10000000 + (i * 7919) % 89999999)
            append(
                """{"orderId":"ORD-${500000 + i}","msisdn":"$msisdn","channel":"$channel","productCode":"PRD-${100 + (i % 50)}","amount":$amount,"currency":"BDT","retryCount":${i % 3},"notes":"Submitted retail recharge order #$i from district hub ${i % 8} with standard validation."}""",
            )
        }
        append("]}")
    }

    private fun buildHugeCatalogJson(itemCount: Int): String = buildString(capacity = itemCount * 900) {
        append("""{"status":true,"totalCount":$itemCount,"generatedAt":"2026-12-24T21:59:00Z","currency":"BDT","meta":{"page":1,"pageSize":$itemCount,"region":"ap-south-1","cacheHit":false,"traceId":"tr-9f8e7d6c5b4a3210"},"items":[""")
        for (i in 1..itemCount) {
            if (i > 1) append(',')
            val eligible = i % 3 != 0
            val price = 49 + (i * 17) % 1900
            val dataGb = 1 + (i * 3) % 100
            val voiceMin = 50 + (i * 25) % 1200
            val validity = listOf(3, 7, 15, 30, 60)[i % 5]
            append(
                """{"id":"POQ-${80000 + i}","sku":"SKU-$i-BD","name":"Bundle Pack #$i (${dataGb}GB + ${voiceMin}Min)","category":"${if (i % 2 == 0) "combo" else "internet"}","price":$price,"discountPrice":${(price * 0.9).toInt()},"eligible":$eligible,"popular":${i % 7 == 0},"validityDays":$validity,"description":"High-speed 4G/5G retail bundle #$i with ${dataGb}GB data, ${voiceMin} minutes, and nationwide roaming eligibility.","tags":["4g","5g","retail","pack-$validity","tier-${i % 4}"],"specs":{"dataQuotaMb":${dataGb * 1024},"voiceMinutes":$voiceMin,"smsCount":${(i * 10) % 500},"throttleKbps":128,"autoRenew":${i % 2 == 0}},"availability":{"dhaka":true,"chittagong":$eligible,"sylhet":true,"khulna":${i % 4 != 0},"rajshahi":true},"pricingTiers":[{"tier":"standard","amount":$price},{"tier":"agent","amount":${(price * 0.95).toInt()}},{"tier":"vip","amount":${(price * 0.85).toInt()}}]}""",
            )
        }
        append("]}")
    }

    private fun installLeakWatcherIfAvailable() {
        runCatching {
            val clazz = Class.forName("com.apptrace.leaks.utils.LeakWatcher")
            val instance = clazz.getField("INSTANCE").get(null)
            clazz.getMethod("install", android.app.Application::class.java)
                .invoke(instance, application)
        }
    }

    private fun watchLeakIfAvailable(target: Any, reason: String) {
        runCatching {
            val clazz = Class.forName("com.apptrace.leaks.utils.LeakWatcher")
            val instance = clazz.getField("INSTANCE").get(null)
            clazz.getMethod("watch", Any::class.java, String::class.java)
                .invoke(instance, target, reason)
        }
    }

    companion object {
        // Intentionally retains simulated leak targets so LeakWatcher flags them after GC delay.
        private val simulatedLeaks = mutableListOf<Any>()
    }
}

/**
 * Auto-ticks every second with zero button clicks so you can immediately verify
 * Compose recomposition tracking under Device Studio → Compose.
 */
@Composable
private fun LiveRecomposeTickerCard() {
    AppTrace.trackRecomposition(name = "LiveRecomposeTickerCard", tag = "Sample")
    var tick by remember { mutableIntStateOf(value = 0) }
    LaunchedEffect(key1 = Unit) {
        while (true) {
            kotlinx.coroutines.delay(timeMillis = 1_000L)
            tick++
        }
    }
    Surface(
        tonalElevation = 1.dp,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = "Live auto-recompose tick: $tick (no click needed)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        )
    }
}
