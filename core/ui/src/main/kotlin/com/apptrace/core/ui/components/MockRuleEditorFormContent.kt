package com.apptrace.core.ui.components

import android.net.Uri
import com.apptrace.core.ui.common.AppTraceMessageBus
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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

/** Header row in the mock editor. */
data class MockRuleHeaderInput(
    val key: String,
    val value: String,
)

/**
 * Hoisted form state shared by [MockRuleEditorFormContent] and [MockRuleEditorActions],
 * so the action buttons can live in a different slot (e.g. a Scaffold bottom bar).
 */
class MockRuleEditorFormState internal constructor(
    source: MockRule?,
    defaultPathPattern: String,
    defaultResponseBody: String,
) {
    val method = mutableStateOf(value = source?.method ?: "GET")
    val pattern = mutableStateOf(value = source?.pathPattern ?: defaultPathPattern)
    val status = mutableStateOf(value = (source?.statusCode ?: 200).toString())
    val delay = mutableStateOf(value = (source?.delayMs ?: 0L).toString())
    private val initialBody = source?.responseBody?.takeIf { it.isNotBlank() }?.let { prettyJsonOrSelf(raw = it) }
        ?: defaultResponseBody
    val body = mutableStateOf(value = initialBody)
    val modelInput = mutableStateOf(value = initialBody)
    val headers: SnapshotStateList<MockRuleHeaderInput> = mutableStateListOf<MockRuleHeaderInput>().apply {
        val initial = source?.responseHeaders?.entries?.ifEmpty {
            null
        } ?: mapOf("content-type" to "application/json").entries
        addAll(
            initial.map { entry ->
                MockRuleHeaderInput(
                    key = entry.key,
                    value = entry.value,
                )
            },
        )
    }

    val isValid: Boolean
        get() {
            val trimmedPattern = pattern.value.trim()
            val trimmedMethod = method.value.trim()
            val parsedStatus = status.value.trim().toIntOrNull()
            val rawDelay = delay.value.trim()
            val delayOk = rawDelay.isEmpty() || (rawDelay.toLongOrNull()?.let { it >= 0L } == true)
            return trimmedPattern.isNotEmpty() &&
                trimmedMethod.isNotEmpty() &&
                parsedStatus != null &&
                parsedStatus in 100..599 &&
                delayOk
        }

    fun toRule(existingRule: MockRule?): MockRule {
        val normalizedHeaders = headers
            .map { entry ->
                entry.key.trim().lowercase() to entry.value.trim()
            }
            .filter { (key, _) -> key.isNotEmpty() }
            .associate { (key, value) -> key to value }
            .ifEmpty {
                mapOf("content-type" to "application/json")
            }
        return MockRule(
            id = existingRule?.id ?: UUID.randomUUID().toString(),
            method = method.value.trim().uppercase().ifEmpty { "GET" },
            pathPattern = pattern.value.trim().ifEmpty { "/" },
            statusCode = status.value.trim().toIntOrNull() ?: 200,
            delayMs = delay.value.trim().toLongOrNull()?.coerceAtLeast(0L) ?: 0L,
            responseBody = normalizePayloadForMock(raw = body.value),
            responseHeaders = normalizedHeaders,
            enabled = existingRule?.enabled ?: true,
        )
    }
}

@Composable
fun rememberMockRuleEditorFormState(
    existingRule: MockRule?,
    draft: MockRule? = null,
): MockRuleEditorFormState {
    val defaultResponseBody = stringResource(id = R.string.apptrace_mock_default_body)
    return remember(key1 = existingRule?.id, key2 = draft?.id) {
        MockRuleEditorFormState(
            source = existingRule ?: draft,
            defaultPathPattern = "",
            defaultResponseBody = defaultResponseBody,
        )
    }
}

@Composable
fun MockRuleEditorFormContent(
    existingRule: MockRule?,
    palette: AppTracePalette,
    state: MockRuleEditorFormState,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var method by state.method
    var pattern by state.pattern
    var status by state.status
    var delay by state.delay
    var body by state.body
    var modelInput by state.modelInput
    val headers = state.headers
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
        AppTraceMessageBus.show(text = fileImportSuccess, isLong = false)
    }

    LaunchedEffect(key1 = fileImportError) {
        if (fileImportError.isNotBlank()) {
            AppTraceMessageBus.show(
                text = "$fileImportFailed: $fileImportError",
                isLong = false,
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
            onValueChange = { value -> modelInput = formatOnPaste(previous = modelInput, updated = value) },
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
            onValueChange = { value -> body = formatOnPaste(previous = body, updated = value) },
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
                    verticalAlignment = Alignment.CenterVertically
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
                    Box(
                        modifier = Modifier
                            .weight(weight = 0.6f)
                            .height(height = TextFieldDefaults.MinHeight),
                    ) {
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
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
            CommonOutlinedButton(
                text = stringResource(id = R.string.apptrace_add_header),
                palette = palette,
                onClick = {
                    headers.add(
                        MockRuleHeaderInput(
                            key = "",
                            value = "",
                        ),
                    )
                },
            )
        }
    }
}

@Composable
fun MockRuleEditorActions(
    existingRule: MockRule?,
    palette: AppTracePalette,
    state: MockRuleEditorFormState,
    onDismiss: () -> Unit,
    onSave: (MockRule) -> Unit,
    modifier: Modifier = Modifier,
) {
    CommonButton(
        text = if (existingRule == null) {
            stringResource(id = R.string.apptrace_save_rule)
        } else {
            stringResource(id = R.string.apptrace_update_rule)
        },
        palette = palette,
        enabled = state.isValid,
        onClick = { onSave(state.toRule(existingRule = existingRule)) },
        modifier = modifier.fillMaxWidth(),
    )
}

private fun prettyJsonOrSelf(raw: String): String {
    if (raw.length > 50_000) return raw
    val candidate = raw.trim()
    return runCatching {
        when {
            candidate.startsWith(prefix = "{") -> JSONObject(candidate).toString(2)
            candidate.startsWith(prefix = "[") -> JSONArray(candidate).toString(2)
            else -> null
        }
    }.getOrNull() ?: raw
}

/** Multi-character insertions are treated as pastes and pretty-printed when they are valid JSON. */
private fun formatOnPaste(previous: String, updated: String): String =
    if (updated.length - previous.length > 1) prettyJsonOrSelf(raw = updated) else updated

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

private fun ensureJsonContentType(headers: MutableList<MockRuleHeaderInput>) {
    val index = headers.indexOfFirst { item ->
        item.key.trim().equals(other = "content-type", ignoreCase = true)
    }
    if (index >= 0) {
        headers[index] = headers[index].copy(value = "application/json")
    } else {
        headers.add(MockRuleHeaderInput(key = "content-type", value = "application/json"))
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
            state = rememberMockRuleEditorFormState(existingRule = null),
        )
    }
}

@Preview(name = "MockRuleEditorFormContent — Dark", showBackground = true, widthDp = 412, heightDp = 640)
@Composable
private fun MockRuleEditorSheetDarkPreview() {
    val existingRule = MockRule(
        id = "edit-1",
        method = "PUT",
        pathPattern = "/v1/profile",
        statusCode = 200,
        delayMs = 100L,
        responseBody = "{\"ok\": true}",
    )
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        MockRuleEditorFormContent(
            existingRule = existingRule,
            palette = LocalAppTracePalette.current,
            state = rememberMockRuleEditorFormState(existingRule = existingRule),
        )
    }
}