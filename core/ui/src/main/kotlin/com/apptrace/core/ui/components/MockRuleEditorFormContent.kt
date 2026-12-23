package com.apptrace.core.ui.components

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonButton
import com.apptrace.core.ui.common.CommonDropdownField
import com.apptrace.core.ui.common.CommonOutlinedButton
import com.apptrace.core.ui.common.CommonTextField
import com.apptrace.core.ui.components.AppTraceMethodBadge
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.MockRule
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.io.BufferedReader
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import java.util.UUID

private data class HeaderInput(
    val key: String,
    val value: String,
)

@Composable
fun MockRuleEditorFormContent(
    existingRule: MockRule?,
    palette: AppTracePalette,
    onDismiss: () -> Unit,
    onSave: (MockRule) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val defaultPathPattern = stringResource(id = R.string.apptrace_mock_default_path)
    val defaultResponseBody = stringResource(id = R.string.apptrace_mock_default_body)
    var method by remember(key1 = existingRule?.id) {
        mutableStateOf(
            value = existingRule?.method ?: "GET"
        )
    }
    var pattern by remember(key1 = existingRule?.id) {
        mutableStateOf(
            value = existingRule?.pathPattern ?: defaultPathPattern
        )
    }
    var status by remember(key1 = existingRule?.id) {
        mutableStateOf(
            value = (existingRule?.statusCode ?: 200).toString()
        )
    }
    var delay by remember(key1 = existingRule?.id) {
        mutableStateOf(
            value = (existingRule?.delayMs ?: 0L).toString()
        )
    }
    var body by remember(key1 = existingRule?.id) {
        mutableStateOf(
            value = existingRule?.responseBody ?: defaultResponseBody
        )
    }
    var modelInput by remember(key1 = existingRule?.id) {
        mutableStateOf(
            value = existingRule?.responseBody ?: defaultResponseBody,
        )
    }
    val successTemplateMessage = stringResource(id = R.string.apptrace_mock_template_success_message)
    val failedTemplateMessage = stringResource(id = R.string.apptrace_mock_template_failed_message)
    val errorTemplateMessage = stringResource(id = R.string.apptrace_mock_template_error_message)
    var fileImportError by remember(key1 = existingRule?.id) { mutableStateOf(value = "") }
    val fileImportSuccess = stringResource(id = R.string.apptrace_mock_import_success)
    val fileImportFailed = stringResource(id = R.string.apptrace_mock_import_failed)
    val fileImportEmpty = stringResource(id = R.string.apptrace_mock_import_empty)

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val imported = runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                BufferedReader(InputStreamReader(input, StandardCharsets.UTF_8)).readText()
            }.orEmpty()
        }.getOrNull()
        if (imported.isNullOrBlank()) {
            fileImportError = fileImportEmpty
            return@rememberLauncherForActivityResult
        }
        val normalized = normalizePayloadForMock(raw = imported)
        modelInput = normalized
        body = normalized
        fileImportError = ""
        Toast.makeText(context, fileImportSuccess, Toast.LENGTH_SHORT).show()
    }

    LaunchedEffect(key1 = fileImportError) {
        if (fileImportError.isNotBlank()) {
            Toast.makeText(
                context,
                "$fileImportFailed: $fileImportError",
                Toast.LENGTH_SHORT,
            ).show()
        }
    }
    val headers = remember(key1 = existingRule?.id) {
        mutableStateListOf<HeaderInput>().apply {
            val initial = existingRule?.responseHeaders?.entries?.ifEmpty {
                null
            } ?: mapOf("content-type" to "application/json").entries
            addAll(
                initial.map { entry ->
                    HeaderInput(
                        key = entry.key,
                        value = entry.value,
                    )
                },
            )
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(space = 10.dp),
        modifier = modifier,
    ) {
        CommonDropdownField(
            label = stringResource(id = R.string.apptrace_field_method),
            selectedValue = method,
            options = AppTraceConstants.MOCK_HTTP_METHODS,
            onOptionSelected = { method = it },
            palette = palette,
            leadingContent = { opt ->
                AppTraceMethodBadge(method = opt, palette = palette)
            },
        )
        CommonTextField(
            value = pattern,
            onValueChange = { pattern = it },
            label = stringResource(id = R.string.apptrace_field_url_contains),
            palette = palette,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(space = 10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            CommonTextField(
                value = status,
                onValueChange = { status = it },
                label = stringResource(id = R.string.apptrace_field_status_code),
                palette = palette,
                modifier = Modifier.weight(weight = 1f),
            )
            CommonTextField(
                value = delay,
                onValueChange = { delay = it },
                label = stringResource(id = R.string.apptrace_field_delay_ms),
                palette = palette,
                modifier = Modifier.weight(weight = 1f),
            )
        }
        CommonTextField(
            value = modelInput,
            onValueChange = { modelInput = it },
            label = stringResource(id = R.string.apptrace_mock_model_input_label),
            placeholder = stringResource(id = R.string.apptrace_mock_model_input_placeholder),
            palette = palette,
            singleLine = false,
            maxLines = 6,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            CommonOutlinedButton(
                text = stringResource(id = R.string.apptrace_mock_import_file),
                palette = palette,
                onClick = {
                    fileImportError = ""
                    filePickerLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
                },
                modifier = Modifier.weight(weight = 1f),
            )
            CommonOutlinedButton(
                text = stringResource(id = R.string.apptrace_mock_apply_payload_to_response),
                palette = palette,
                onClick = {
                    val normalized = normalizePayloadForMock(raw = modelInput)
                    modelInput = normalized
                    body = normalized
                },
                modifier = Modifier.weight(weight = 1f),
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            CommonOutlinedButton(
                text = stringResource(id = R.string.apptrace_mock_generate_success),
                palette = palette,
                onClick = {
                    val payload = parseModelPayload(modelInput.ifBlank { body })
                    status = "200"
                    body = buildMockSuccessBody(
                        payload = payload,
                        message = successTemplateMessage,
                    )
                    ensureJsonContentType(headers = headers)
                },
                modifier = Modifier.weight(weight = 1f),
            )
            CommonOutlinedButton(
                text = stringResource(id = R.string.apptrace_mock_generate_failed),
                palette = palette,
                onClick = {
                    val payload = parseModelPayload(modelInput.ifBlank { body })
                    status = "400"
                    body = buildMockFailedBody(
                        payload = payload,
                        message = failedTemplateMessage,
                    )
                    ensureJsonContentType(headers = headers)
                },
                modifier = Modifier.weight(weight = 1f),
            )
            CommonOutlinedButton(
                text = stringResource(id = R.string.apptrace_mock_generate_error),
                palette = palette,
                onClick = {
                    val payload = parseModelPayload(modelInput.ifBlank { body })
                    status = "500"
                    body = buildMockErrorBody(
                        payload = payload,
                        message = errorTemplateMessage,
                    )
                    ensureJsonContentType(headers = headers)
                },
                modifier = Modifier.weight(weight = 1f),
            )
        }
        CommonTextField(
            value = body,
            onValueChange = { body = it },
            label = stringResource(id = R.string.apptrace_field_response_json),
            palette = palette,
            singleLine = false,
            maxLines = 5,
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 8.dp),
        ) {
            headers.forEachIndexed { index, item ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    CommonTextField(
                        value = item.key,
                        onValueChange = { value ->
                            headers[index] = item.copy(key = value)
                        },
                        label = stringResource(id = R.string.apptrace_field_header_key),
                        palette = palette,
                        modifier = Modifier.weight(weight = 1f),
                    )
                    CommonTextField(
                        value = item.value,
                        onValueChange = { value ->
                            headers[index] = item.copy(value = value)
                        },
                        label = stringResource(id = R.string.apptrace_field_header_value),
                        palette = palette,
                        modifier = Modifier.weight(weight = 1f),
                    )
                    Box(modifier = Modifier.weight(weight = 0.6f)) {
                        CommonOutlinedButton(
                            text = stringResource(id = R.string.apptrace_remove_header),
                            palette = palette,
                            onClick = {
                                if (headers.size > 1) {
                                    headers.removeAt(index)
                                } else {
                                    headers[index] = headers[index].copy(key = "", value = "")
                                }
                            },
                        )
                    }
                }
            }
            CommonOutlinedButton(
                text = stringResource(id = R.string.apptrace_add_header),
                palette = palette,
                onClick = {
                    headers.add(
                        HeaderInput(
                            key = "",
                            value = "",
                        ),
                    )
                },
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(space = 10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
        ) {
            CommonOutlinedButton(
                text = stringResource(id = R.string.apptrace_cancel),
                palette = palette,
                onClick = onDismiss,
                modifier = Modifier.weight(weight = 1f),
            )
            CommonButton(
                text = if (existingRule == null) {
                    stringResource(id = R.string.apptrace_save_rule)
                } else {
                    stringResource(id = R.string.apptrace_update_rule)
                },
                palette = palette,
                onClick = {
                    val normalizedBody = normalizePayloadForMock(raw = body)
                    val normalizedHeaders = headers
                        .map { entry ->
                            entry.key.trim().lowercase() to entry.value.trim()
                        }
                        .filter { (key, _) -> key.isNotEmpty() }
                        .associate { (key, value) -> key to value }
                        .ifEmpty {
                            mapOf("content-type" to "application/json")
                        }
                    val updated = MockRule(
                        id = existingRule?.id ?: UUID.randomUUID().toString(),
                        method = method.trim().uppercase().ifEmpty { "GET" },
                        pathPattern = pattern.trim().ifEmpty { "/" },
                        statusCode = status.trim().toIntOrNull() ?: 200,
                        delayMs = delay.trim().toLongOrNull()?.coerceAtLeast(0L) ?: 0L,
                        responseBody = normalizedBody,
                        responseHeaders = normalizedHeaders,
                        enabled = existingRule?.enabled ?: true,
                    )
                    onSave(updated)
                },
                modifier = Modifier.weight(weight = 1f),
            )
        }
    }
}

private fun parseModelPayload(raw: String): Any {
    val candidate = normalizePayloadForMock(raw = raw).trim()
    if (candidate.isEmpty()) return JSONObject()
    return when {
        candidate.startsWith(prefix = "{") && candidate.endsWith(suffix = "}") -> {
            runCatching { JSONObject(candidate) }.getOrElse { candidate }
        }

        candidate.startsWith(prefix = "[") && candidate.endsWith(suffix = "]") -> {
            runCatching { JSONArray(candidate) }.getOrElse { candidate }
        }

        else -> candidate
    }
}

private fun normalizePayloadForMock(raw: String): String {
    val candidate = raw.trim()
    if (candidate.isEmpty()) {
        return JSONObject().toString(2)
    }
    val parsedDirect = runCatching {
        JSONTokener(candidate).nextValue()
    }.getOrNull()
    if (parsedDirect is JSONObject) return parsedDirect.toString(2)
    if (parsedDirect is JSONArray) return parsedDirect.toString(2)

    val repaired = repairCommonJsonIssues(raw = candidate)
    val parsedRepaired = runCatching {
        JSONTokener(repaired).nextValue()
    }.getOrNull()
    if (parsedRepaired is JSONObject) return parsedRepaired.toString(2)
    if (parsedRepaired is JSONArray) return parsedRepaired.toString(2)

    if (candidate.startsWith(prefix = "{") || candidate.startsWith(prefix = "[")) {
        return JSONObject()
            .put("success", false)
            .put("message", "Invalid JSON input was auto-wrapped")
            .put("raw", candidate)
            .toString(2)
    }

    return candidate
}

private fun repairCommonJsonIssues(raw: String): String {
    val noBom = raw.removePrefix(prefix = "\uFEFF")
    val normalizedQuotes = noBom
        .replace(oldChar = '“', newChar = '"')
        .replace(oldChar = '”', newChar = '"')
        .replace(oldChar = '‘', newChar = '\'')
        .replace(oldChar = '’', newChar = '\'')
    val noTrailingCommas = Regex(pattern = ",\\s*([}\\]])").replace(
        input = normalizedQuotes,
        replacement = "\$1",
    )
    val quotedKeys = Regex(pattern = "([\\{,]\\s*)([A-Za-z_][A-Za-z0-9_\\-]*)(\\s*:)").replace(
        input = noTrailingCommas,
        replacement = "\$1\"\$2\"\$3",
    )
    return Regex(pattern = "'([^'\\\\]*(?:\\\\.[^'\\\\]*)*)'").replace(
        input = quotedKeys,
        replacement = "\"$1\"",
    )
}

private fun buildMockSuccessBody(payload: Any, message: String): String {
    val root = JSONObject()
    root.put("success", true)
    root.put("message", message)
    root.put("data", payload)
    return root.toString(2)
}

private fun buildMockFailedBody(payload: Any, message: String): String {
    val root = JSONObject()
    root.put("success", false)
    root.put("message", message)
    root.put(
        "error",
        JSONObject()
            .put("code", "VALIDATION_FAILED")
            .put("details", payload),
    )
    return root.toString(2)
}

private fun buildMockErrorBody(payload: Any, message: String): String {
    val root = JSONObject()
    root.put("success", false)
    root.put("message", message)
    root.put(
        "error",
        JSONObject()
            .put("code", "INTERNAL_SERVER_ERROR")
            .put("details", payload),
    )
    return root.toString(2)
}

private fun ensureJsonContentType(headers: MutableList<HeaderInput>) {
    val index = headers.indexOfFirst { item ->
        item.key.trim().equals(other = "content-type", ignoreCase = true)
    }
    if (index >= 0) {
        headers[index] = headers[index].copy(value = "application/json")
    } else {
        headers.add(HeaderInput(key = "content-type", value = "application/json"))
    }
}

@Preview(
    name = "MockRuleEditorFormContent — Light",
    showBackground = true,
    widthDp = 412,
    heightDp = 640
)
@Composable
private fun MockRuleEditorSheetLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        MockRuleEditorFormContent(
            existingRule = null,
            palette = LocalAppTracePalette.current,
            onDismiss = {},
            onSave = {},
        )
    }
}

@Preview(name = "MockRuleEditorFormContent — Dark", showBackground = true, widthDp = 412, heightDp = 640)
@Composable
private fun MockRuleEditorSheetDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        MockRuleEditorFormContent(
            existingRule = MockRule(
                id = "edit-1",
                method = "PUT",
                pathPattern = "/v1/profile",
                statusCode = 200,
                delayMs = 100L,
                responseBody = "{\"ok\": true}",
            ),
            palette = LocalAppTracePalette.current,
            onDismiss = {},
            onSave = {},
        )
    }
}