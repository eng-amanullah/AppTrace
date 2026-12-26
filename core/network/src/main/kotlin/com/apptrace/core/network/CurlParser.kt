package com.apptrace.core.network

import com.apptrace.core.common.extensions.equalsIgnoreCase
import com.apptrace.core.common.extensions.isHttpUrl

data class ParsedCurlRequest(
    val method: String,
    val url: String,
    val headers: Map<String, String> = emptyMap(),
    val body: String? = null,
)

/**
 * Pure, dependency-free parser for common `curl` commands (supports `-X/--request`,
 * `-H/--header`, `-d/--data/--data-raw/--data-binary`, single/double quotes, and
 * backslash line continuations).
 */
object CurlParser {
    fun parse(raw: String): ParsedCurlRequest? {
        val cleaned = raw
            .replace(oldValue = "\\\r\n", newValue = " ")
            .replace(oldValue = "\\\n", newValue = " ")
            .trim()
        if (cleaned.isEmpty()) return null

        val tokens = tokenize(input = cleaned)
        if (tokens.isEmpty()) return null

        val startIndex = if (tokens.first().equalsIgnoreCase("curl")) 1 else 0
        var method: String? = null
        var url: String? = null
        val headers = linkedMapOf<String, String>()
        var body: String? = null

        var i = startIndex
        while (i < tokens.size) {
            when (val token = tokens[i]) {
                "-X", "--request" -> {
                    val next = tokens.getOrNull(index = i + 1)
                    if (next != null) {
                        method = next.uppercase()
                        i += 2
                        continue
                    }
                }

                "-H", "--header" -> {
                    val next = tokens.getOrNull(index = i + 1)
                    if (next != null) {
                        val sep = next.indexOf(char = ':')
                        if (sep > 0) {
                            val k = next.substring(startIndex = 0, endIndex = sep).trim()
                            val v = next.substring(startIndex = sep + 1).trim()
                            if (k.isNotEmpty()) headers[k] = v
                        }
                        i += 2
                        continue
                    }
                }

                "-d", "--data", "--data-raw", "--data-binary" -> {
                    val next = tokens.getOrNull(index = i + 1)
                    if (next != null) {
                        body = next
                        i += 2
                        continue
                    }
                }

                "--url" -> {
                    val next = tokens.getOrNull(index = i + 1)
                    if (next != null) {
                        url = next
                        i += 2
                        continue
                    }
                }

                else -> {
                    if (url == null &&
                    token.isHttpUrl()
                    ) {
                        url = token
                    }
                }
            }
            i++
        }

        val resolvedUrl = url?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val resolvedMethod = method ?: if (body != null) "POST" else "GET"

        return ParsedCurlRequest(
            method = resolvedMethod,
            url = resolvedUrl,
            headers = headers,
            body = body,
        )
    }

    private fun tokenize(input: String): List<String> {
        val out = mutableListOf<String>()
        val current = StringBuilder()
        var inSingle = false
        var inDouble = false
        var escape = false
        var hasToken = false

        for (ch in input) {
            when {
                escape -> {
                    current.append(ch)
                    escape = false
                    hasToken = true
                }

                ch == '\\' && !inSingle -> {
                    escape = true
                }

                ch == '\'' && !inDouble -> {
                    inSingle = !inSingle
                    hasToken = true
                }

                ch == '"' && !inSingle -> {
                    inDouble = !inDouble
                    hasToken = true
                }

                ch.isWhitespace() && !inSingle && !inDouble -> {
                    if (hasToken) {
                        out.add(current.toString())
                        current.setLength(0)
                        hasToken = false
                    }
                }

                else -> {
                    current.append(ch)
                    hasToken = true
                }
            }
        }
        if (hasToken) {
            out.add(current.toString())
        }
        return out
    }
}
