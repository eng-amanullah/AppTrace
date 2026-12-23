package com.apptrace.domain.export

import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.model.TraceEvent
import com.apptrace.domain.model.TraceEventType
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import java.net.URI
import java.time.Instant

/**
 * Exports captured network traffic and events as HAR 1.2 JSON, session bundles,
 * or human-readable QA bug summaries.
 */
object HarFormatter {
    private val json = Json { prettyPrint = true }

    @Suppress("NewApi")
    fun toHar(logs: List<NetworkLog>): String {
        val root = buildJsonObject {
            putJsonObject("log") {
                put("version", "1.2")
                putJsonObject("creator") {
                    put("name", "AppTrace Android")
                    put("version", "0.1.0")
                }
                put("entries", buildJsonArray {
                    logs.forEach { log ->
                        add(buildJsonObject {
                            put("startedDateTime", Instant.ofEpochMilli(log.requestTimeMillis).toString())
                            put("time", log.durationMs ?: 0L)
                            val httpVersion = when (log.protocol?.lowercase()) {
                                "h2", "http/2" -> "HTTP/2.0"
                                "http/1.0" -> "HTTP/1.0"
                                else -> "HTTP/1.1"
                            }
                            putJsonObject("request") {
                                put("method", log.method)
                                put("url", log.url)
                                put("httpVersion", httpVersion)
                                put("queryString", buildJsonArray {
                                    parseQueryParams(log.url).forEach { (k, v) ->
                                        add(buildJsonObject {
                                            put("name", k)
                                            put("value", v)
                                        })
                                    }
                                })
                                put("headers", buildJsonArray {
                                    log.requestHeaders.forEach { (k, v) ->
                                        add(buildJsonObject {
                                            put("name", k)
                                            put("value", v)
                                        })
                                    }
                                })
                                put("bodySize", log.requestSizeBytes)
                                if (log.requestBody != null) {
                                    putJsonObject("postData") {
                                        put("mimeType", log.requestHeaders["content-type"] ?: "application/json")
                                        put("text", log.requestBody)
                                    }
                                }
                            }
                            putJsonObject("response") {
                                put("status", log.statusCode ?: 0)
                                put("statusText", log.statusMessage ?: log.error.orEmpty())
                                put("httpVersion", httpVersion)
                                put("headers", buildJsonArray {
                                    log.responseHeaders.forEach { (k, v) ->
                                        add(buildJsonObject {
                                            put("name", k)
                                            put("value", v)
                                        })
                                    }
                                })
                                put("bodySize", log.responseSizeBytes)
                                putJsonObject("content") {
                                    put("size", log.responseSizeBytes)
                                    put("mimeType", log.contentType ?: log.responseHeaders["content-type"] ?: "text/plain")
                                    if (log.responseBody != null) put("text", log.responseBody)
                                }
                            }
                            putJsonObject("timings") {
                                put("send", 0)
                                put("wait", log.durationMs ?: 0L)
                                put("receive", 0)
                            }
                        })
                    }
                })
            }
        }
        return json.encodeToString(root)
    }

    fun toQaSummary(logs: List<NetworkLog>, events: List<TraceEvent>): String = buildString {
        val failedLogs = logs.filter { it.isClientError || it.isServerOrNetworkError }
        val crashes = events.filter { it.type == TraceEventType.CRASH }
        val anrs = events.filter { it.type == TraceEventType.ANR }

        appendLine("=== AppTrace QA Summary ===")
        appendLine("API Calls: ${logs.size} (Failed: ${failedLogs.size})")
        appendLine("Crashes: ${crashes.size}")
        appendLine("ANRs: ${anrs.size}")
        appendLine("Events: ${events.size - crashes.size - anrs.size}")

        if (crashes.isNotEmpty()) {
            appendLine("\n--- Crashes ---")
            crashes.forEach { appendLine("• ${it.title} (${it.subtitle})") }
        }
        if (anrs.isNotEmpty()) {
            appendLine("\n--- ANRs ---")
            anrs.forEach { appendLine("• ${it.title} [${it.secondaryLabel}]") }
        }
        if (failedLogs.isNotEmpty()) {
            appendLine("\n--- Failed Requests ---")
            failedLogs.forEach {
                val reason = it.error ?: it.statusMessage.orEmpty()
                val dur = it.durationMs?.let { ms -> " · ${ms}ms" }.orEmpty()
                appendLine("• [${it.statusCode ?: "ERR"}] ${it.method} ${it.url}$dur ${if (reason.isNotBlank()) "($reason)" else ""}".trim())
            }
        }
    }.trim()

    private fun parseQueryParams(url: String): List<Pair<String, String>> = runCatching {
        val raw = URI(url).rawQuery ?: return emptyList()
        if (raw.isBlank()) return emptyList()
        raw.split("&").mapNotNull { pair ->
            if (pair.isBlank()) return@mapNotNull null
            val idx = pair.indexOf('=')
            if (idx < 0) pair to "" else pair.substring(0, idx) to pair.substring(idx + 1)
        }
    }.getOrDefault(emptyList())
}
