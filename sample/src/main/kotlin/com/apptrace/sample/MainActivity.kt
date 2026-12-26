package com.apptrace.sample

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class MainActivity : FragmentActivity() {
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

                    path.endsWith("/demo/offline") ->
                        throw UnknownHostException("Unable to resolve host api.example.com")

                    path.endsWith("/demo/reset") ->
                        throw IOException("Connection reset by peer")

                    path.endsWith("/demo/xml") -> Response.Builder()
                        .request(request = req)
                        .protocol(protocol = Protocol.HTTP_1_1)
                        .code(code = 200)
                        .message(message = "OK")
                        .header(name = "Content-Type", value = "application/xml; charset=utf-8")
                        .body(
                            body = """<?xml version="1.0" encoding="UTF-8"?><catalog><item id="1"><name>Starter Plan</name><price>19</price></item></catalog>"""
                                .toResponseBody(contentType = "application/xml".toMediaType()),
                        )
                        .build()

                    path.endsWith("/demo/html") -> Response.Builder()
                        .request(request = req)
                        .protocol(protocol = Protocol.HTTP_1_1)
                        .code(code = 200)
                        .message(message = "OK")
                        .header(name = "Content-Type", value = "text/html; charset=utf-8")
                        .body(
                            body = """<!DOCTYPE html><html><body><h1>AppTrace Demo</h1><p>Sample HTML response.</p></body></html>"""
                                .toResponseBody(contentType = "text/html".toMediaType()),
                        )
                        .build()

                    path.endsWith("/demo/plain") -> Response.Builder()
                        .request(request = req)
                        .protocol(protocol = Protocol.HTTP_1_1)
                        .code(code = 200)
                        .message(message = "OK")
                        .header(name = "Content-Type", value = "text/plain; charset=utf-8")
                        .body(body = "OK - plain text response body from AppTrace demo".toResponseBody(contentType = "text/plain".toMediaType()))
                        .build()

                    path.endsWith("/demo/broken-json") -> Response.Builder()
                        .request(request = req)
                        .protocol(protocol = Protocol.HTTP_1_1)
                        .code(code = 200)
                        .message(message = "OK")
                        .header(name = "Content-Type", value = "application/json")
                        .body(body = """{"broken":true,"missing_quote:123""".toResponseBody(contentType = jsonMediaType))
                        .build()

                    path.contains("/demo/status/") -> {
                        val code = path.substringAfterLast('/').toIntOrNull() ?: 500
                        val msg = when (code) {
                            201 -> "Created"
                            304 -> "Not Modified"
                            400 -> "Bad Request"
                            401 -> "Unauthorized"
                            403 -> "Forbidden"
                            404 -> "Not Found"
                            422 -> "Unprocessable Entity"
                            429 -> "Too Many Requests"
                            500 -> "Internal Server Error"
                            502 -> "Bad Gateway"
                            503 -> "Service Unavailable"
                            else -> "Status $code"
                        }
                        Response.Builder()
                            .request(request = req)
                            .protocol(protocol = Protocol.HTTP_1_1)
                            .code(code = code)
                            .message(message = msg)
                            .header(name = "Content-Type", value = "application/json")
                            .apply {
                                if (code == 429) header(name = "Retry-After", value = "30")
                                if (code == 304) header(name = "Cache-Control", value = "max-age=300")
                            }
                            .body(
                                body = (if (code == 304) "" else """{"status":$code,"message":"$msg","traceId":"tr-demo-$code"}""")
                                    .toResponseBody(contentType = jsonMediaType),
                            )
                            .build()
                    }

                    path.endsWith("/demo/many-res-headers-no-body") -> Response.Builder()
                        .request(request = req)
                        .protocol(protocol = Protocol.HTTP_1_1)
                        .code(code = 204)
                        .message(message = "No Content")
                        .apply {
                            for (i in 1..20) {
                                header(name = "X-Res-Header-$i", value = "response-sample-value-$i-abcdefghijklmnopqrstuvwxyz")
                            }
                        }
                        .body(body = "".toResponseBody(contentType = null))
                        .build()

                    path.endsWith("/demo/many-both-headers-body") -> Response.Builder()
                        .request(request = req)
                        .protocol(protocol = Protocol.HTTP_1_1)
                        .code(code = 200)
                        .message(message = "OK")
                        .header(name = "Content-Type", value = "application/json;charset=UTF-8")
                        .apply {
                            for (i in 1..20) {
                                header(name = "X-Res-Header-$i", value = "response-sample-value-$i-abcdefghijklmnopqrstuvwxyz")
                            }
                        }
                        .body(
                            body = """{"status":true,"message":"Many headers + body demo","items":[1,2,3,4,5],"meta":{"page":1,"total":20}}"""
                                .toResponseBody(contentType = jsonMediaType),
                        )
                        .build()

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

                    path.endsWith("/demo/auth-profile") -> Response.Builder()
                        .request(request = req)
                        .protocol(protocol = Protocol.HTTP_1_1)
                        .code(code = 200)
                        .message(message = "OK")
                        .header(name = "Content-Type", value = "application/json;charset=UTF-8")
                        .header(name = "Set-Cookie", value = "apptrace_session=demo-secret-cookie-42; Path=/; HttpOnly")
                        .header(name = "X-Request-Id", value = "req-auth-demo-001")
                        .body(
                            body = """{"user":"demo","hasAuthHeader":${req.header("Authorization") != null},"hasApiKey":${req.header("X-Api-Key") != null}}"""
                                .toResponseBody(contentType = jsonMediaType),
                        )
                        .build()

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
                            body = """{"deviceId":"c8a91f02-99b4-41d0","status":"verified","appVersion":"1.0.4-demo"}"""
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

        AppTrace.init(context = this)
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
                    val tabTitles = listOf("API", "DB", "Events", "Compose")
                    val pagerState = rememberPagerState(initialPage = 0, pageCount = { tabTitles.size })

                    Scaffold(
                        bottomBar = {
                            Surface(tonalElevation = 2.dp) {
                                Button(
                                    onClick = { AppTrace.openInspector(context = this@MainActivity) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                ) {
                                    Text(text = stringResource(id = CoreUiR.string.apptrace_sample_action_open_inspector))
                                }
                            }
                        },
                    ) { padding ->
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(paddingValues = padding),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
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
                            }

                            TabRow(selectedTabIndex = pagerState.currentPage) {
                                tabTitles.forEachIndexed { index, title ->
                                    Tab(
                                        selected = pagerState.currentPage == index,
                                        onClick = {
                                            scope.launch { pagerState.animateScrollToPage(page = index) }
                                        },
                                        text = { Text(text = title) },
                                    )
                                }
                            }

                            HorizontalPager(
                                state = pagerState,
                                verticalAlignment = Alignment.Top,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(weight = 1f),
                            ) { page ->
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(space = 10.dp),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(state = rememberScrollState())
                                        .padding(all = 16.dp),
                                ) {
                                    when (page) {
                                    0 -> {

                            Button(
                                onClick = {
                                    val req = Request.Builder()
                                        .url(
                                            "https://api-demo.apptrace.example.com" +
                                                "/api/v2/workspaces/demo-studio-01/projects/sample-catalog" +
                                                "/collections/featured-items/recommendations/active" +
                                                "?channel=ANDROID_APP&appVersion=1.0.4-demo" +
                                                "&accountId=acct-10042&requestId=46628681-8308-7687-99aa-bbccddeeff00" +
                                                "&includeArchived=false&sortBy=rankAscending",
                                        )
                                        .header(
                                            name = "Authorization",
                                            value = "Bearer sample.jwt.token.apptrace-demo-preview-value",
                                        )
                                        .header(
                                            name = "X-Request-Id",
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
                                                value = "Bearer sample.demo.token-value-for-expand-toggle",
                                            )
                                            .header(name = "X-App-Version", value = "1.0.4-demo")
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
                                            .header(name = "X-Client-Type", value = "ANDROID")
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

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val req = Request.Builder()
                                            .url("https://api.example.com/demo/empty-204")
                                            .apply {
                                                for (i in 1..20) {
                                                    header(name = "X-Req-Header-$i", value = "request-sample-value-$i-abcdefghijklmnopqrstuvwxyz")
                                                }
                                            }
                                            .get()
                                            .build()
                                        triggerDemoRequest(label = "Req Hdr (No Body)", request = req)
                                    },
                                    modifier = Modifier.weight(weight = 1f),
                                ) {
                                    Text(text = "Req Hdr Only")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val req = Request.Builder()
                                            .url("https://api.example.com/demo/no-headers-body")
                                            .apply {
                                                for (i in 1..20) {
                                                    header(name = "X-Req-Header-$i", value = "request-sample-value-$i-abcdefghijklmnopqrstuvwxyz")
                                                }
                                            }
                                            .post(
                                                body = """{"demo":"many-request-headers-with-body","count":20}"""
                                                    .toRequestBody(contentType = jsonMediaType),
                                            )
                                            .build()
                                        triggerDemoRequest(label = "Req Hdr + Body", request = req)
                                    },
                                    modifier = Modifier.weight(weight = 1f),
                                ) {
                                    Text(text = "Req Hdr + Body")
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val req = Request.Builder()
                                            .url("https://api.example.com/demo/many-res-headers-no-body")
                                            .get()
                                            .build()
                                        triggerDemoRequest(label = "Res Hdr (No Body)", request = req)
                                    },
                                    modifier = Modifier.weight(weight = 1f),
                                ) {
                                    Text(text = "Res Hdr Only")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val req = Request.Builder()
                                            .url("https://api.example.com/demo/many-both-headers-body")
                                            .apply {
                                                for (i in 1..20) {
                                                    header(name = "X-Req-Header-$i", value = "request-sample-value-$i-abcdefghijklmnopqrstuvwxyz")
                                                }
                                            }
                                            .post(
                                                body = """{"demo":"both-many-headers-and-body","count":20}"""
                                                    .toRequestBody(contentType = jsonMediaType),
                                            )
                                            .build()
                                        triggerDemoRequest(label = "Both Hdr + Body", request = req)
                                    },
                                    modifier = Modifier.weight(weight = 1f),
                                ) {
                                    Text(text = "Both Hdr + Body")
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
                                    val req = Request.Builder()
                                        .url("https://api.example.com/demo/auth-profile")
                                        .header(name = "Authorization", value = "Bearer demo-jwt-token-xyz-987654")
                                        .header(name = "X-Api-Key", value = "demo-api-key-123456")
                                        .header(name = "Accept", value = "application/json")
                                        .get()
                                        .build()
                                    triggerDemoRequest(label = "Auth Headers", request = req)
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(text = "Auth & API Key Headers (Test Redaction)")
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Text(
                                text = "HTTP Methods & Forms",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            val methodItems = listOf(
                                Triple("PUT 200", "PUT", """{"name":"updated"}"""),
                                Triple("PATCH 200", "PATCH", """{"active":true}"""),
                                Triple("HEAD 200", "HEAD", null),
                                Triple("OPTIONS 204", "OPTIONS", null),
                                Triple("POST 201", "POST", """{"create":true}"""),
                                Triple("Form POST", "FORM", null),
                            )
                            methodItems.chunked(size = 2).forEach { pair ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    pair.forEach { (label, method, body) ->
                                        OutlinedButton(
                                            onClick = {
                                                val builder = Request.Builder()
                                                when (method) {
                                                    "POST" -> builder
                                                        .url("https://api.example.com/demo/status/201")
                                                        .post(body.orEmpty().toRequestBody(jsonMediaType))
                                                    "FORM" -> builder
                                                        .url("https://api.example.com/demo/full-200")
                                                        .post(
                                                            "user=demo&role=qa"
                                                                .toRequestBody("application/x-www-form-urlencoded".toMediaType()),
                                                        )
                                                    "HEAD" -> builder
                                                        .url("https://api.example.com/demo/full-200")
                                                        .head()
                                                    "OPTIONS" -> builder
                                                        .url("https://api.example.com/demo/empty-204")
                                                        .method("OPTIONS", null)
                                                    else -> builder
                                                        .url("https://api.example.com/demo/full-200")
                                                        .method(method, body?.toRequestBody(jsonMediaType))
                                                }
                                                triggerDemoRequest(label = label, request = builder.build())
                                            },
                                            modifier = Modifier.weight(weight = 1f),
                                        ) {
                                            Text(text = label)
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Text(
                                text = "Status Codes (3xx / 4xx / 5xx)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            val statusCodes = listOf(304, 400, 401, 403, 404, 422, 429, 500, 502, 503)
                            statusCodes.chunked(size = 2).forEach { pair ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    pair.forEach { code ->
                                        OutlinedButton(
                                            onClick = {
                                                val req = Request.Builder()
                                                    .url("https://api.example.com/demo/status/$code")
                                                    .get()
                                                    .build()
                                                triggerDemoRequest(label = "HTTP $code", request = req)
                                            },
                                            modifier = Modifier.weight(weight = 1f),
                                        ) {
                                            Text(text = "HTTP $code")
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Text(
                                text = "Content Types & Network Errors",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            val extraScenarios = listOf(
                                "XML" to "https://api.example.com/demo/xml",
                                "HTML" to "https://api.example.com/demo/html",
                                "Plain Text" to "https://api.example.com/demo/plain",
                                "Broken JSON" to "https://api.example.com/demo/broken-json",
                                "Offline Err" to "https://api.example.com/demo/offline",
                                "Reset Err" to "https://api.example.com/demo/reset",
                            )
                            extraScenarios.chunked(size = 2).forEach { pair ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    pair.forEach { (label, url) ->
                                        OutlinedButton(
                                            onClick = {
                                                val req = Request.Builder().url(url).get().build()
                                                triggerDemoRequest(label = label, request = req)
                                            },
                                            modifier = Modifier.weight(weight = 1f),
                                        ) {
                                            Text(text = label)
                                        }
                                    }
                                }
                            }

                            }
                                    1 -> {
                                        Text(
                                            text = "Database & Preference Demos",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            text = "Seeds Room tables (user_sessions, feature_flags, pending_uploads), SharedPreferences, DataStore, and SecureStorage.",
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                        OutlinedButton(
                                            onClick = {
                                                seedDemoData()
                                                status = "Seeded Local DB tables & Preference stores"
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text(text = "Seed DB & Prefs")
                                        }
                                    }
                                    2 -> {
                                        Text(
                                            text = "Crash, ANR, Event & Leak Demos",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                        )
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
                                    }
                                    else -> {
                                        Text(
                                            text = "Compose Recomposition Demos",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                        )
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
                                                    status = "Tracked 12 recompositions — check Device Studio → More → Compose"
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text(text = "Simulate Recomposition")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                scope.launch {
                                                    val tag = "demo_lifecycle_fragment"
                                                    val frag = DemoLifecycleFragment()
                                                    supportFragmentManager.beginTransaction()
                                                        .add(frag, tag)
                                                        .commitNow()
                                                    kotlinx.coroutines.delay(timeMillis = 300L)
                                                    supportFragmentManager.beginTransaction()
                                                        .remove(frag)
                                                        .commitNow()
                                                    status = "Triggered Fragment lifecycle — check Device Studio → More → Lifecycle"
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text(text = "Simulate Fragment Lifecycle")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                scope.launch {
                                                    recordDemoScreen(name = "com.apptrace.sample.ui.HomeScreen", event = "RESUMED")
                                                    kotlinx.coroutines.delay(timeMillis = 120L)
                                                    recordDemoScreen(
                                                        name = "com.apptrace.sample.ui.HomeScreen",
                                                        event = "PAUSED",
                                                        durationMs = 1_240L,
                                                    )
                                                    recordDemoScreen(name = "com.apptrace.sample.ui.CheckoutScreen", event = "RESUMED")
                                                    status = "Recorded Compose screen events — check Device Studio → Screens → Lifecycle"
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text(text = "Simulate Compose Screen Lifecycle")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                recordDemoBackgroundJobs()
                                                status = "Simulated WorkManager & JobScheduler jobs — check Device Studio → Tools → Background Jobs"
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text(text = "Simulate Background Jobs")
                                        }
                                    }
                                    }
                                }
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
                "userId" to "user_${1000 + idx}",
                "tokenExpiry" to (1798017600L + idx * 3600L).toString(),
                "role" to when (idx % 3) {
                    0 -> "ADMIN"
                    1 -> "EDITOR"
                    else -> "VIEWER"
                },
                "isVerified" to if (idx % 2 == 0) "1" else "0",
                "lastError" to if (idx % 5 == 0) "SYNC_RETRY_PENDING" else null,
            )
        }
        AppTrace.registerDbTable(
            DbTable(
                name = "user_sessions",
                type = DbStoreType.ROOM,
                columns = listOf("id", "userId", "tokenExpiry", "role", "isVerified", "lastError"),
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
                    mapOf("flagKey" to "mock_v2", "enabled" to "true", "rolloutPct" to "100", "environment" to "dev", "notes" to "Enabled for testing"),
                    mapOf("flagKey" to "new_onboarding", "enabled" to "false", "rolloutPct" to "25", "environment" to "prod", "notes" to "A/B test cohort B"),
                    mapOf("flagKey" to "biometric_gate", "enabled" to "true", "rolloutPct" to "50", "environment" to "dev", "notes" to null),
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
                name = "sample_app_prefs.xml",
                type = DbStoreType.SHARED_PREFS,
                columns = listOf("key", "value"),
                rows = listOf(
                    mapOf(
                        "key" to "sample_session_token",
                        "value" to "sample.header.payload.signature-value-apptrace-demo-0123456789abcdef",
                    ),
                    mapOf("key" to "account_id", "value" to "acct_10042"),
                    mapOf("key" to "onboarding_completed", "value" to "true"),
                    mapOf("key" to "dark_mode_override", "value" to "false"),
                    mapOf("key" to "environment", "value" to "demo"),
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
        append("""{"batchId":"BATCH-SAMPLE-01","accountCode":"DEMO-1001","submittedAt":"2026-12-25T10:15:00Z","channel":"ANDROID_SAMPLE","totalTasks":$orderCount,"tasks":[""")
        for (i in 1..orderCount) {
            if (i > 1) append(',')
            val points = 10 + (i * 13) % 200
            val source = if (i % 3 == 0) "MOBILE" else "WEB"
            append(
                """{"taskId":"TSK-${500000 + i}","owner":"user_${100 + (i % 50)}","source":"$source","category":"cat-${1 + (i % 12)}","points":$points,"priority":${i % 4},"retryCount":${i % 3},"notes":"Sample task item #$i generated locally by the AppTrace demo app for large payload testing."}""",
            )
        }
        append("]}")
    }

    private fun buildHugeCatalogJson(itemCount: Int): String = buildString(capacity = itemCount * 900) {
        append("""{"status":true,"totalCount":$itemCount,"generatedAt":"2026-12-25T10:15:00Z","currency":"USD","meta":{"page":1,"pageSize":$itemCount,"region":"us-east-1","cacheHit":false,"traceId":"tr-sample-0001"},"items":[""")
        for (i in 1..itemCount) {
            if (i > 1) append(',')
            val available = i % 3 != 0
            val price = 19 + (i * 17) % 500
            val storageGb = 10 + (i * 5) % 500
            val seats = 1 + (i * 3) % 100
            val billingCycle = listOf("weekly", "monthly", "quarterly", "annual")[i % 4]
            append(
                """{"id":"ITEM-${80000 + i}","sku":"DEMO-$i","name":"Sample Plan #$i (${storageGb}GB, $seats seats)","category":"${if (i % 2 == 0) "team" else "starter"}","price":$price,"discountPrice":${(price * 0.9).toInt()},"available":$available,"featured":${i % 7 == 0},"billingCycle":"$billingCycle","description":"Synthetic catalog item #$i created for testing large JSON parsing, search, and tree scrolling inside AppTrace.","tags":["demo","sample","plan-$billingCycle","tier-${i % 4}"],"specs":{"storageGb":$storageGb,"maxSeats":$seats,"apiCallsPerMin":${(i * 100) % 10000},"autoSync":${i % 2 == 0}},"regions":{"usEast":true,"usWest":$available,"euCentral":true,"apEast":${i % 4 != 0}},"pricingTiers":[{"tier":"standard","amount":$price},{"tier":"annual","amount":${(price * 0.85).toInt()}},{"tier":"enterprise","amount":${(price * 0.75).toInt()}}]}""",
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

/** Headless demo fragment used to showcase automatic Fragment lifecycle tracking in Device Studio. */
class DemoLifecycleFragment : Fragment()

private fun recordDemoScreen(
    name: String,
    event: String = "RESUMED",
    durationMs: Long? = null,
) {
    runCatching {
        val clazz = Class.forName("com.apptrace.feature.lifecycle.tracker.ActivityLifecycleTracker")
        val instance = clazz.getField("INSTANCE").get(null)
        clazz.getMethod("recordScreen", String::class.java, String::class.java, java.lang.Long::class.java)
            .invoke(instance, name, event, durationMs)
    }
}

private fun recordDemoBackgroundJobs() {
    runCatching {
        val registryClass = Class.forName("com.apptrace.feature.tools.devtools.BackgroundJobsRegistry")
        val recordClass = Class.forName("com.apptrace.feature.tools.devtools.BackgroundJobRecord")
        val statusClass = Class.forName("com.apptrace.feature.tools.devtools.BackgroundJobStatus")
        val registryInstance = registryClass.getField("INSTANCE").get(null)
        val recordMethod = registryClass.getMethod("record", recordClass)
        val ctor = recordClass.getConstructor(
            String::class.java,
            String::class.java,
            statusClass,
            Int::class.javaPrimitiveType,
            String::class.java,
            Long::class.javaPrimitiveType,
            String::class.java,
            Map::class.java,
            List::class.java,
        )
        fun enumVal(name: String): Any = statusClass.enumConstants?.first { it.toString() == name }!!
        val now = System.currentTimeMillis()

        val wmSteps = listOf(
            Triple("ENQUEUED", 0, null),
            Triple("RUNNING", 1, null),
            Triple("FAILED", 1, "SocketTimeoutException: timeout after 10s"),
            Triple("SUCCEEDED", 2, null),
        )
        wmSteps.forEachIndexed { idx, (state, attempts, error) ->
            val record = ctor.newInstance(
                "wm_demo_sync_orders",
                "SyncOrdersWorker",
                enumVal(state),
                attempts,
                error,
                now - (wmSteps.size - idx) * 2_000L,
                "WorkManager",
                mapOf(
                    "Work ID" to "demo-4f8b92c1-12ab-4cd0-8f91",
                    "State" to state,
                    "Run Attempts" to attempts.toString(),
                    "Tags" to "com.apptrace.sample.worker.SyncOrdersWorker\norders_sync",
                    "Progress" to if (state == "SUCCEEDED") "100%" else "45%",
                    "Output Data" to if (state == "SUCCEEDED") "Data {syncedCount=18, status=OK}" else "Data {}",
                ),
                emptyList<String>(),
            )
            recordMethod.invoke(registryInstance, record)
        }

        val jobRecord = ctor.newInstance(
            "job_42",
            "UploadLogsJob (#42)",
            enumVal("ENQUEUED"),
            0,
            null,
            now,
            "JobScheduler",
            mapOf(
                "Job ID" to "42",
                "Service" to "com.apptrace.sample.job.UploadLogsJobService",
                "Network" to "UNMETERED",
                "Periodic" to "true",
                "Persisted" to "true",
                "Requires Charging" to "false",
                "Requires Idle" to "false",
                "Interval" to "900000 ms",
            ),
            listOf("Scheduled periodic upload every 15 minutes"),
        )
        recordMethod.invoke(registryInstance, jobRecord)
    }
}
