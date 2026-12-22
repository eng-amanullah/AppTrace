package com.apptrace.feature.inspector.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.domain.model.MockRule
import com.apptrace.core.ui.components.AppTraceMethodBadge
import com.apptrace.core.ui.components.AppTraceToneBadge
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTone
import com.apptrace.core.ui.common.CommonBottomSheet
import com.apptrace.core.ui.common.CommonButton
import com.apptrace.core.ui.common.CommonDropdownField
import com.apptrace.core.ui.common.CommonOutlinedButton
import com.apptrace.core.ui.common.CommonTextField
import java.util.UUID

/**
 * Grouped card displaying all [MockRule]s sharing the same endpoint `pathPattern`,
 * with Edit, Enable/Disable Switch, and Delete controls on every rule.
 */
@Composable
fun MockRuleGroupCard(
    rules: List<MockRule>,
    palette: AppTracePalette,
    onEdit: (MockRule) -> Unit,
    onToggle: (String) -> Unit,
    onDelete: (String) -> Unit,
    highlightMatch: Boolean = false,
) {
    val endpoint = rules.first().pathPattern
    val endpointActiveCount = rules.count { it.enabled }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (endpointActiveCount > 0 || highlightMatch) {
                palette.primary.copy(alpha = 0.45f)
            } else {
                palette.outlineVariant
            },
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.surfaceContainerLow)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
            ) {
                Text(
                    text = endpoint,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                if (highlightMatch) {
                    AppTraceToneBadge("MATCH", AppTraceTone.INFO, palette)
                    Spacer(Modifier.width(6.dp))
                }
                AppTraceToneBadge(
                    label = if (endpointActiveCount > 0) {
                        "$endpointActiveCount/${rules.size} active"
                    } else {
                        "${rules.size} mock${if (rules.size == 1) "" else "s"}"
                    },
                    tone = if (endpointActiveCount > 0) AppTraceTone.SUCCESS else AppTraceTone.INFO,
                    palette = palette,
                )
            }

            rules.forEachIndexed { idx, rule ->
                if (idx > 0) {
                    HorizontalDivider(color = palette.outlineVariant.copy(alpha = 0.5f))
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    AppTraceMethodBadge(method = rule.method, palette = palette)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Status ${rule.statusCode}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.onSurface,
                        )
                        Text(
                            text = "Delay ${rule.delayMs} ms",
                            fontSize = 11.sp,
                            color = palette.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = { onEdit(rule) },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = palette.primary, modifier = Modifier.size(18.dp))
                    }
                    Switch(
                        checked = rule.enabled,
                        onCheckedChange = { onToggle(rule.id) },
                    )
                    IconButton(
                        onClick = { onDelete(rule.id) },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = palette.error, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

/**
 * Shared Create / Edit Mock Rule bottom sheet used in both `:feature-mock` and `NetworkDetailScreen`.
 */
@Composable
fun MockRuleEditorSheet(
    existingRule: MockRule?,
    newRuleTitle: String,
    palette: AppTracePalette,
    onDismiss: () -> Unit,
    onSave: (MockRule) -> Unit,
) {
    var method by remember(existingRule?.id) { mutableStateOf(existingRule?.method ?: "GET") }
    var pattern by remember(existingRule?.id) { mutableStateOf(existingRule?.pathPattern ?: "/products/1") }
    var status by remember(existingRule?.id) { mutableStateOf((existingRule?.statusCode ?: 200).toString()) }
    var delay by remember(existingRule?.id) { mutableStateOf((existingRule?.delayMs ?: 0L).toString()) }
    var body by remember(existingRule?.id) { mutableStateOf(existingRule?.responseBody ?: "{\"mocked\": true}") }

    CommonBottomSheet(
        title = if (existingRule == null) newRuleTitle else stringResource(R.string.apptrace_edit_mock_rule),
        subtitle = stringResource(R.string.apptrace_mock_rule_subtitle),
        palette = palette,
        onDismissRequest = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val methodOptions = listOf("GET", "POST", "PUT", "PATCH", "DELETE", "ANY")
            CommonDropdownField(
                label = stringResource(R.string.apptrace_field_method),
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
                label = stringResource(R.string.apptrace_field_url_contains),
                palette = palette,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                CommonTextField(
                    value = status,
                    onValueChange = { status = it },
                    label = stringResource(R.string.apptrace_field_status_code),
                    palette = palette,
                    modifier = Modifier.weight(1f),
                )
                CommonTextField(
                    value = delay,
                    onValueChange = { delay = it },
                    label = stringResource(R.string.apptrace_field_delay_ms),
                    palette = palette,
                    modifier = Modifier.weight(1f),
                )
            }
            CommonTextField(
                value = body,
                onValueChange = { body = it },
                label = stringResource(R.string.apptrace_field_response_json),
                palette = palette,
                singleLine = false,
                maxLines = 5,
            )
            Spacer(Modifier.height(4.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                CommonOutlinedButton(
                    text = stringResource(R.string.apptrace_cancel),
                    palette = palette,
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                CommonButton(
                    text = if (existingRule == null) {
                        stringResource(R.string.apptrace_save_rule)
                    } else {
                        stringResource(R.string.apptrace_update_rule)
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
                            responseHeaders = existingRule?.responseHeaders ?: mapOf("content-type" to "application/json"),
                            enabled = existingRule?.enabled ?: true,
                        )
                        onSave(updated)
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
