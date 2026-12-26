package com.apptrace.feature.curl.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.extensions.isHttpUrl
import com.apptrace.core.network.CurlParser
import com.apptrace.core.network.NetworkReplayClient
import com.apptrace.core.network.NetworkReplayResult
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.NetworkLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

internal fun parseCurlHeaders(raw: String): Map<String, String> = buildMap {
    raw.lineSequence().forEach { line ->
        val sep = line.indexOf(char = ':')
        if (sep > 0) {
            val k = line.substring(0, sep).trim()
            val v = line.substring(startIndex = sep + 1).trim()
            if (k.isNotEmpty()) put(k, v)
        }
    }
}

internal fun isValidCurlUrl(raw: String): Boolean = raw.isHttpUrl()

/**
 * Dedicated **cURL** runner bottom tab: paste any `curl ...` command, preview the
 * parsed method/URL/headers, and send it directly into the Activity feed.
 */
@Composable
fun CurlScreen(
    palette: AppTracePalette,
) {
    val scope = rememberCoroutineScope()
    var curlInput by remember { mutableStateOf(value = "") }
    var isSending by remember { mutableStateOf(value = false) }
    var lastResult by remember { mutableStateOf<NetworkReplayResult?>(value = null) }

    val parsedCurl = remember(key1 = curlInput) { CurlParser.parse(raw = curlInput) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(color = palette.background),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(weight = 1f)
                .verticalScroll(state = rememberScrollState())
                .padding(all = 16.dp),
        ) {
            OutlinedTextField(
                value = curlInput,
                onValueChange = { curlInput = it },
                label = { Text(text = "Paste cURL command", fontSize = 11.sp) },
                placeholder = {
                    Text(
                        text = "curl -X POST https://api.example.com/items -H \"Content-Type: application/json\" -d '{\"a\":1}'",
                        fontSize = 11.sp,
                    )
                },
                minLines = 8,
                maxLines = 18,
                textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(weight = 1f),
            )
            if (parsedCurl != null) {
                Text(
                    text = "${parsedCurl.method} ${parsedCurl.url} • ${parsedCurl.headers.size} header(s)",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = palette.success,
                )
            } else if (curlInput.isNotBlank()) {
                Text(
                    text = "Could not find a valid http/https URL in cURL",
                    fontSize = 11.sp,
                    color = palette.error,
                )
            }

            if (lastResult != null) {
                val res = lastResult!!
                Text(
                    text = res.summary(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (res.isSuccess) palette.success else palette.error,
                )
            }
        }

        val canSend = !isSending && parsedCurl != null
        Button(
            onClick = {
                val parsed = parsedCurl ?: return@Button
                if (isSending) return@Button
                val draftLog = NetworkLog(
                    id = UUID.randomUUID().toString(),
                    method = parsed.method,
                    url = parsed.url,
                    requestTimeMillis = System.currentTimeMillis(),
                    requestHeaders = parsed.headers,
                    requestBody = parsed.body,
                )
                isSending = true
                scope.launch {
                    val result = withContext(context = Dispatchers.IO) {
                        NetworkReplayClient.replay(log = draftLog)
                    }
                    lastResult = result
                    isSending = false
                }
            },
            enabled = canSend,
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.primary,
                contentColor = palette.onPrimary,
                disabledContainerColor = palette.disabledContainerColor,
                disabledContentColor = palette.disabledContentColor,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    bottom = 16.dp,
                ),
        ) {
            Text(
                text = if (isSending) "Sending..." else "Send cURL",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Preview(name = "CurlScreen — Light", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun CurlScreenLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        CurlScreen(palette = LocalAppTracePalette.current)
    }
}

@Preview(name = "CurlScreen — Dark", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun CurlScreenDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        CurlScreen(palette = LocalAppTracePalette.current)
    }
}
