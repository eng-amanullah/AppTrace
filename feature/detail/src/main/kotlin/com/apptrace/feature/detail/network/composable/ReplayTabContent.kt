package com.apptrace.feature.detail.network.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.format.AppTraceFormat
import com.apptrace.core.network.NetworkReplayClient
import com.apptrace.core.network.NetworkReplayResult
import com.apptrace.core.ui.common.CommonButton
import com.apptrace.core.ui.common.CommonDropdownField
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.NetworkLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Pure parser converting multi-line `"Header: Value"` text into a header map.
 */
internal fun parseHeaderLines(raw: String): Map<String, String> = buildMap {
    raw.lineSequence().forEach { line ->
        val sep = line.indexOf(':')
        if (sep > 0) {
            val k = line.substring(0, sep).trim()
            val v = line.substring(sep + 1).trim()
            if (k.isNotEmpty()) put(k, v)
        }
    }
}

private val HTTP_METHODS = listOf("GET", "POST", "PUT", "PATCH", "DELETE", "HEAD", "OPTIONS")
internal const val MAX_INLINE_REPLAY_BODY_CHARS = 32_768

internal fun isLargeReplayBody(body: String?): Boolean =
    (body?.length ?: 0) > MAX_INLINE_REPLAY_BODY_CHARS

/**
 * Standalone **Replay** tab for [com.apptrace.feature.detail.network.ui.NetworkDetailContent].
 * Allows developers to edit Method, URL, Headers, and Body and re-send the request live.
 */
@Composable
internal fun ReplayTabContent(
    log: NetworkLog,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val methodOptions = remember(key1 = log.method) {
        val current = log.method.uppercase()
        if (current in HTTP_METHODS) HTTP_METHODS else listOf(current) + HTTP_METHODS
    }
    var method by remember(key1 = log.id) { mutableStateOf(value = log.method.uppercase()) }
    var url by remember(key1 = log.id) { mutableStateOf(value = log.url) }
    var headersText by remember(key1 = log.id) {
        mutableStateOf(
            value = log.requestHeaders.entries
                .filterNot { it.value == AppTraceConstants.REDACTED_PLACEHOLDER }
                .joinToString(separator = "\n") { (k, v) -> "$k: $v" },
        )
    }
    val isLargeBody = remember(key1 = log.requestBody) { isLargeReplayBody(log.requestBody) }
    var useOriginalLargeBody by remember(key1 = log.id, key2 = isLargeBody) {
        mutableStateOf(value = isLargeBody)
    }
    var body by remember(key1 = log.id, key2 = isLargeBody) {
        mutableStateOf(value = if (isLargeBody) "" else log.requestBody.orEmpty())
    }
    var isSending by remember { mutableStateOf(value = false) }
    var lastResult by remember { mutableStateOf<NetworkReplayResult?>(value = null) }

    Column(modifier = modifier.fillMaxSize()) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
            modifier = Modifier
                .weight(weight = 1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(all = 16.dp),
        ) {
        Column(verticalArrangement = Arrangement.spacedBy(space = 2.dp)) {
            Text(
                text = "Replay & Edit Request",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.onSurface,
            )
            Text(
                text = "Previous status: ${log.statusCode ?: log.error ?: "Pending"}" +
                    (log.durationMs?.let { " (${it}ms)" } ?: ""),
                fontSize = 12.sp,
                color = palette.onSurfaceVariant,
            )
        }

        CommonDropdownField(
            label = "Method",
            selectedValue = method,
            options = methodOptions,
            onOptionSelected = { method = it },
            palette = palette,
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = url,
            onValueChange = { url = it },
            label = { Text(text = "URL", fontSize = 11.sp) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = headersText,
            onValueChange = { headersText = it },
            label = { Text(text = "Headers (Key: Value per line)", fontSize = 11.sp) },
            minLines = 2,
            maxLines = 6,
            textStyle = TextStyle(
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
            ),
            modifier = Modifier.fillMaxWidth(),
        )

        if (isLargeBody && useOriginalLargeBody) {
            val sizeLabel = remember(key1 = log.requestBody) {
                AppTraceFormat.bytes(size = (log.requestBody?.length ?: 0).toLong())
            }
            Surface(
                shape = RoundedCornerShape(size = 10.dp),
                color = palette.surfaceContainerLow,
                border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                    modifier = Modifier.padding(all = 12.dp),
                ) {
                    Text(
                        text = "Large request body ($sizeLabel) attached",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onSurface,
                    )
                    Text(
                        text = "The full original payload will be sent on replay without loading it into the text editor.",
                        fontSize = 11.sp,
                        color = palette.onSurfaceVariant,
                    )
                    TextButton(onClick = { useOriginalLargeBody = false }) {
                        Text(
                            text = "Replace with custom body",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.primary,
                        )
                    }
                }
            }
        } else {
            OutlinedTextField(
                value = body,
                onValueChange = { body = it },
                label = { Text(text = "Body", fontSize = 11.sp) },
                minLines = 3,
                maxLines = 8,
                textStyle = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            if (isLargeBody) {
                TextButton(onClick = { useOriginalLargeBody = true }) {
                    Text(
                        text = "Restore original large body",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primary,
                    )
                }
            }
        }

        if (lastResult != null) {
            val res = lastResult!!
            val statusColor = if (res.isSuccess) palette.success else palette.error
            Surface(
                shape = RoundedCornerShape(size = 10.dp),
                color = statusColor.copy(alpha = 0.08f),
                border = BorderStroke(width = 1.dp, color = statusColor.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = res.summary(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = statusColor,
                    modifier = Modifier.padding(all = 12.dp),
                )
            }
        }

        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(insets = WindowInsets.navigationBars.union(insets = WindowInsets.ime))
                .background(color = palette.surface),
        ) {
            HorizontalDivider(
                thickness = 1.dp,
                color = palette.outlineVariant,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                CommonButton(
                    text = if (isSending) "Sending..." else "Send Replay",
                    palette = palette,
                    enabled = !isSending && url.isNotBlank(),
                    onClick = {
                        if (isSending) return@CommonButton
                        focusManager.clearFocus(force = true)
                        keyboardController?.hide()
                        isSending = true
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                NetworkReplayClient.replay(
                                    log = log,
                                    overrideUrl = url.trim(),
                                    overrideMethod = method.trim().ifEmpty { log.method },
                                    overrideHeaders = parseHeaderLines(headersText),
                                    overrideBody = if (isLargeBody && useOriginalLargeBody) {
                                        log.requestBody
                                    } else {
                                        body.ifEmpty { null }
                                    },
                                )
                            }
                            lastResult = result
                            isSending = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

private val previewReplayLog = NetworkLog(
    id = "replay-preview-1",
    method = "POST",
    url = "https://api.example.com/v1/items",
    requestTimeMillis = 1_797_901_700_000L,
    durationMs = 148L,
    statusCode = 200,
    contentType = "application/json",
    requestHeaders = mapOf("Accept" to "application/json"),
    requestBody = """{"name":"sample"}""",
)

@Preview(name = "ReplayTabContent — Light", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun ReplayTabContentLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        ReplayTabContent(
            log = previewReplayLog,
            palette = LocalAppTracePalette.current,
        )
    }
}

@Preview(name = "ReplayTabContent — Dark", showBackground = true, widthDp = 390, heightDp = 640)
@Composable
private fun ReplayTabContentDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        ReplayTabContent(
            log = previewReplayLog,
            palette = LocalAppTracePalette.current,
        )
    }
}
