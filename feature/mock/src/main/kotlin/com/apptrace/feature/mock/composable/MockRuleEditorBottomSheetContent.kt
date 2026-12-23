package com.apptrace.feature.mock.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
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
import java.util.UUID

@Composable
fun MockRuleEditorBottomSheetContent(
    existingRule: MockRule?,
    palette: AppTracePalette,
    onDismiss: () -> Unit,
    onSave: (MockRule) -> Unit,
) {
    var method by remember(key1 = existingRule?.id) {
        mutableStateOf(
            value = existingRule?.method ?: "GET"
        )
    }
    var pattern by remember(key1 = existingRule?.id) {
        mutableStateOf(
            value = existingRule?.pathPattern ?: "/products/1"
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
            value = existingRule?.responseBody ?: "{\"mocked\": true}"
        )
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(space = 10.dp)
    ) {
        val methodOptions = listOf("GET", "POST", "PUT", "PATCH", "DELETE", "ANY")
        CommonDropdownField(
            label = stringResource(id = R.string.apptrace_field_method),
            selectedValue = method,
            options = methodOptions,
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
            value = body,
            onValueChange = { body = it },
            label = stringResource(id = R.string.apptrace_field_response_json),
            palette = palette,
            singleLine = false,
            maxLines = 5,
        )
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
                    val updated = MockRule(
                        id = existingRule?.id ?: UUID.randomUUID().toString(),
                        method = method.trim().uppercase().ifEmpty { "GET" },
                        pathPattern = pattern.trim().ifEmpty { "/" },
                        statusCode = status.trim().toIntOrNull() ?: 200,
                        delayMs = delay.trim().toLongOrNull()?.coerceAtLeast(0L) ?: 0L,
                        responseBody = body,
                        responseHeaders = existingRule?.responseHeaders
                            ?: mapOf("content-type" to "application/json"),
                        enabled = existingRule?.enabled ?: true,
                    )
                    onSave(updated)
                },
                modifier = Modifier.weight(weight = 1f),
            )
        }
    }
}

@Preview(
    name = "MockRuleEditorBottomSheetContent — Light",
    showBackground = true,
    widthDp = 412,
    heightDp = 640
)
@Composable
private fun MockRuleEditorSheetLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        Text(text = "")
        MockRuleEditorBottomSheetContent(
            existingRule = null,
            palette = LocalAppTracePalette.current,
            onDismiss = {},
            onSave = {},
        )
    }
}

@Preview(name = "MockRuleEditorBottomSheet — Dark", showBackground = true, widthDp = 412, heightDp = 640)
@Composable
private fun MockRuleEditorSheetDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        Text(text = "")
        MockRuleEditorBottomSheetContent(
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