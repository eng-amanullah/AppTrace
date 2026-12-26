package com.apptrace.core.network

import com.apptrace.core.common.constants.AppTraceConstants

import com.apptrace.core.common.extensions.containsAnyIgnoreCase
import com.apptrace.core.config.AppTraceConfig
import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.model.NetworkSimulationMode
import com.apptrace.domain.repository.MockRuleRepository
import com.apptrace.domain.repository.NetworkLogRepository
import okhttp3.Headers
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import java.io.IOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.nio.charset.StandardCharsets
import java.util.UUID

/**
 * OkHttp [Interceptor] that captures HTTP transactions into [logRepository]
 * and serves active [Mock Rule] responses from [mockRuleRepository] when matched.
 */
class AppTraceOkHttpInterceptor(
    private val logRepository: NetworkLogRepository,
    private val mockRuleRepository: MockRuleRepository,
    private val configProvider: () -> AppTraceConfig,
    private val isPausedProvider: () -> Boolean,
    private val simulationModeProvider: () -> NetworkSimulationMode = { NetworkSimulationMode.NONE },
    private val redactHeadersProvider: () -> Boolean = { true },
) : Interceptor {

    @Throws(IOException::class)
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val config = configProvider()
        val shouldCapture = config.enabled && !isPausedProvider()
        val shouldRedactHeaders = redactHeadersProvider()
        fun captureHeaders(headers: Map<String, String>): Map<String, String> =
            if (shouldRedactHeaders) config.sanitizeHeaders(headers = headers) else headers

        val requestTime = System.currentTimeMillis()
        val method = request.method
        val url = request.url.toString()
        val reqHeaders = captureHeaders(request.headers.toSingleMap())
        val reqBodyStr = readRequestBody(request.body, config)
        val reqSize = request.body?.contentLength()?.coerceAtLeast(minimumValue = 0L)
            ?: reqBodyStr?.toByteArray(charset = StandardCharsets.UTF_8)?.size?.toLong()
            ?: 0L

        // Serve matching mock rule without hitting the real network
        val matchedRule = if (config.enabled) mockRuleRepository.findMatch(method, url) else null
        if (matchedRule != null) {
            if (matchedRule.delayMs > 0L) {
                runCatching { Thread.sleep(matchedRule.delayMs) }
            }
            val mockHeadersBuilder = Headers.Builder()
            matchedRule.responseHeaders.forEach { (k, v) -> mockHeadersBuilder.add(k, v) }
            val mockHeaders = mockHeadersBuilder.build()
            val contentType = (matchedRule.responseHeaders[AppTraceConstants.HEADER_CONTENT_TYPE] ?: AppTraceConstants.MIME_JSON)
                .toMediaTypeOrNull()
            val responseBytes =
                matchedRule.responseBody.toByteArray(charset = StandardCharsets.UTF_8)
            val response = Response.Builder()
                .request(request)
                .protocol(Protocol.HTTP_1_1)
                .code(matchedRule.statusCode)
                .message("MOCKED")
                .headers(mockHeaders)
                .body(matchedRule.responseBody.toResponseBody(contentType))
                .build()

            if (shouldCapture) {
                val responseTime = System.currentTimeMillis()
                logRepository.add(
                    NetworkLog(
                        id = UUID.randomUUID().toString(),
                        method = method,
                        url = url,
                        requestTimeMillis = requestTime,
                        responseTimeMillis = responseTime,
                        durationMs = (responseTime - requestTime).coerceAtLeast(minimumValue = 0L),
                        statusCode = matchedRule.statusCode,
                        statusMessage = "MOCKED",
                        requestHeaders = reqHeaders,
                        responseHeaders = captureHeaders(mockHeaders.toSingleMap()),
                        requestBody = reqBodyStr,
                        responseBody = config.sanitizeBody(body = matchedRule.responseBody),
                        requestSizeBytes = reqSize,
                        responseSizeBytes = responseBytes.size.toLong(),
                        protocol = Protocol.HTTP_1_1.toString(),
                        contentType = matchedRule.responseHeaders[AppTraceConstants.HEADER_CONTENT_TYPE]
                            ?: AppTraceConstants.MIME_JSON,
                        isMocked = true,
                        mockRuleId = matchedRule.id,
                    ),
                )
            }
            return response
        }

        // Apply simulated network condition (latency, offline, or synthetic 500 error)
        val simulationMode =
            if (config.enabled) simulationModeProvider() else NetworkSimulationMode.NONE
        if (simulationMode != NetworkSimulationMode.NONE) {
            if (simulationMode.latencyMs > 0L) {
                runCatching { Thread.sleep(simulationMode.latencyMs) }
            }
            if (simulationMode.failOffline) {
                if (shouldCapture) {
                    val responseTime = System.currentTimeMillis()
                    logRepository.add(
                        NetworkLog(
                            id = UUID.randomUUID().toString(),
                            method = method,
                            url = url,
                            requestTimeMillis = requestTime,
                            responseTimeMillis = responseTime,
                            durationMs = (responseTime - requestTime).coerceAtLeast(minimumValue = 0L),
                            requestHeaders = reqHeaders,
                            requestBody = reqBodyStr,
                            requestSizeBytes = reqSize,
                            error = "Simulated offline mode",
                        ),
                    )
                }
                throw UnknownHostException("Simulated offline mode")
            }
            val failCode = simulationMode.failStatusCode
            if (failCode != null) {
                val simBody = """{"error":"Simulated HTTP $failCode by AppTrace"}"""
                val simBytes = simBody.toByteArray(charset = StandardCharsets.UTF_8)
                val simResponse = Response.Builder()
                    .request(request = request)
                    .protocol(protocol = Protocol.HTTP_1_1)
                    .code(code = failCode)
                    .message(message = "SIMULATED")
                    .header(name = AppTraceConstants.HEADER_CONTENT_TYPE, value = AppTraceConstants.MIME_JSON)
                    .body(simBody.toResponseBody(contentType = AppTraceConstants.MIME_JSON.toMediaTypeOrNull()))
                    .build()
                if (shouldCapture) {
                    val responseTime = System.currentTimeMillis()
                    logRepository.add(
                        NetworkLog(
                            id = UUID.randomUUID().toString(),
                            method = method,
                            url = url,
                            requestTimeMillis = requestTime,
                            responseTimeMillis = responseTime,
                            durationMs = (responseTime - requestTime).coerceAtLeast(minimumValue = 0L),
                            statusCode = failCode,
                            statusMessage = "SIMULATED",
                            requestHeaders = reqHeaders,
                            responseHeaders = mapOf(AppTraceConstants.HEADER_CONTENT_TYPE to AppTraceConstants.MIME_JSON),
                            requestBody = reqBodyStr,
                            responseBody = simBody,
                            requestSizeBytes = reqSize,
                            responseSizeBytes = simBytes.size.toLong(),
                            protocol = Protocol.HTTP_1_1.toString(),
                            contentType = AppTraceConstants.MIME_JSON,
                        ),
                    )
                }
                return simResponse
            }
        }

        val response = try {
            chain.proceed(request)
        } catch (ioe: IOException) {
            if (shouldCapture) {
                val responseTime = System.currentTimeMillis()
                logRepository.add(
                    NetworkLog(
                        id = UUID.randomUUID().toString(),
                        method = method,
                        url = url,
                        requestTimeMillis = requestTime,
                        responseTimeMillis = responseTime,
                        durationMs = (responseTime - requestTime).coerceAtLeast(minimumValue = 0L),
                        requestHeaders = reqHeaders,
                        requestBody = reqBodyStr,
                        requestSizeBytes = reqSize,
                        error = friendlyNetworkError(error = ioe),
                    ),
                )
            }
            throw ioe
        }

        if (shouldCapture) {
            val responseTime = System.currentTimeMillis()
            val peeked = runCatching {
                response.peekBody(
                    byteCount = config.maxBodyLength.toLong().coerceAtLeast(minimumValue = 1024L)
                )
            }.getOrNull()
            val resBodyRaw = peeked?.string()
            val resSize = peeked?.contentLength()?.takeIf { it >= 0L }
                ?: resBodyRaw?.toByteArray(charset = StandardCharsets.UTF_8)?.size?.toLong()
                ?: 0L

            logRepository.add(
                NetworkLog(
                    id = UUID.randomUUID().toString(),
                    method = method,
                    url = url,
                    requestTimeMillis = requestTime,
                    responseTimeMillis = responseTime,
                    durationMs = (responseTime - requestTime).coerceAtLeast(minimumValue = 0L),
                    statusCode = response.code,
                    statusMessage = response.message,
                    requestHeaders = reqHeaders,
                    responseHeaders = captureHeaders(response.headers.toSingleMap()),
                    requestBody = reqBodyStr,
                    responseBody = config.sanitizeBody(body = resBodyRaw),
                    requestSizeBytes = reqSize,
                    responseSizeBytes = resSize,
                    protocol = response.protocol.toString(),
                    tlsVersion = response.handshake?.tlsVersion?.javaName,
                    cipherSuite = response.handshake?.cipherSuite?.javaName,
                    contentType = response.header(name = AppTraceConstants.HEADER_CONTENT_TYPE),
                    isCached = response.cacheResponse != null && response.networkResponse == null,
                    cachedFromMillis = if (response.cacheResponse != null && response.networkResponse == null) {
                        response.cacheResponse?.receivedResponseAtMillis?.takeIf { it > 0L }
                    } else {
                        null
                    },
                ),
            )
        }

        return response
    }

    private fun readRequestBody(body: okhttp3.RequestBody?, config: AppTraceConfig): String? {
        if (body == null || body.isOneShot() || body.isDuplex()) return null
        return runCatching {
            val buffer = Buffer()
            body.writeTo(sink = buffer)
            val charset = body.contentType()?.charset(defaultValue = StandardCharsets.UTF_8)
                ?: StandardCharsets.UTF_8
            config.sanitizeBody(buffer.readString(charset))
        }.getOrNull()
    }

    private fun Headers.toSingleMap(): Map<String, String> =
        names().associateWith { name -> values(name).joinToString(separator = ", ") }

    private fun friendlyNetworkError(error: IOException): String {
        val msg = error.message.orEmpty()
        return when {
            error is UnknownHostException ||
                    error is NoRouteToHostException ||
                    error is ConnectException ||
                    msg.containsAnyIgnoreCase(
                        "Unable to resolve host",
                        "Network is unreachable",
                        "ENETUNREACH",
                        "EAI_NODATA",
                    ) -> "No internet connection"

            error is SocketTimeoutException -> "Request timed out"
            msg.isNotBlank() -> msg
            else -> error::class.java.simpleName
        }
    }
}
