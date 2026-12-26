package com.apptrace.core.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonOutlinedButton
import com.apptrace.core.ui.components.AppTraceMethodBadge
import com.apptrace.core.ui.components.AppTraceToneBadge
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.AppTraceTone
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.MockRule

/**
 * Grouped card displaying all [MockRule]s sharing the same endpoint `pathPattern`,
 * with Edit, Enable/Disable Switch, and Delete controls on every rule.
 */
@Composable
fun MockRuleGroupCard(
    rules: List<MockRule>,
    palette: AppTracePalette,
    onEdit: (rule: MockRule) -> Unit,
    onToggle: (id: String) -> Unit,
    onDelete: (id: String) -> Unit,
    modifier: Modifier = Modifier,
    highlightMatch: Boolean = false,
) {
    val endpoint = rules.first().pathPattern
    val endpointActiveCount = rules.count { it.enabled }

    Surface(
        shape = RoundedCornerShape(size = 12.dp),
        color = palette.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (endpointActiveCount > 0 || highlightMatch) {
                palette.primary.copy(alpha = 0.45f)
            } else {
                palette.outlineVariant
            },
        ),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(color = palette.surfaceContainerLow)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text(
                    text = endpoint,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.onSurface,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .padding(bottom = 8.dp)
                        .weight(weight = 1f),
                )

                if (highlightMatch) {
                    AppTraceToneBadge(
                        label = stringResource(id = R.string.apptrace_badge_match),
                        tone = AppTraceTone.INFO,
                        palette = palette,
                        modifier = Modifier.padding(end = 6.dp),
                    )
                }

                AppTraceToneBadge(
                    label = if (endpointActiveCount > 0) {
                        stringResource(
                            id = R.string.apptrace_mock_active_count,
                            endpointActiveCount,
                            rules.size,
                        )
                    } else {
                        pluralStringResource(
                            id = R.plurals.apptrace_mock_count,
                            count = rules.size,
                            rules.size,
                        )
                    },
                    tone = if (endpointActiveCount > 0) AppTraceTone.SUCCESS else AppTraceTone.INFO,
                    palette = palette,
                )
            }

            rules.forEachIndexed { idx, rule ->
                if (idx > 0) {
                    HorizontalDivider(color = palette.outlineVariant.copy(alpha = 0.5f))
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        AppTraceMethodBadge(
                            method = rule.method,
                            palette = palette,
                            modifier = Modifier.padding(end = 10.dp),
                        )

                        Column(modifier = Modifier.weight(weight = 1f)) {
                            Text(
                                text = stringResource(id = R.string.apptrace_mock_status_label, rule.statusCode),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.onSurface,
                            )

                            Text(
                                text = stringResource(id = R.string.apptrace_mock_delay_label, rule.delayMs),
                                fontSize = 11.sp,
                                color = palette.onSurfaceVariant,
                            )
                        }

                        Switch(
                            checked = rule.enabled,
                            onCheckedChange = { onToggle(rule.id) },
                        )
                    }

                    AnimatedVisibility(visible = rule.enabled) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(space = 10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp),
                        ) {
                            CommonOutlinedButton(
                                text = stringResource(id = R.string.apptrace_action_edit),
                                icon = Icons.Rounded.Edit,
                                palette = palette,
                                onClick = { onEdit(rule) },
                                modifier = Modifier.weight(weight = 1f),
                            )
                            CommonOutlinedButton(
                                text = stringResource(id = R.string.apptrace_action_delete),
                                icon = Icons.Rounded.DeleteOutline,
                                tint = palette.error,
                                palette = palette,
                                onClick = { onDelete(rule.id) },
                                modifier = Modifier.weight(weight = 1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

private val previewMockRules = listOf(
    MockRule(
        id = "mock-1",
        method = "GET",
        pathPattern = "/v1/products/1",
        statusCode = 200,
        delayMs = 150L,
        responseBody = "{\"id\": 1}",
        enabled = true,
    ),
    MockRule(
        id = "mock-2",
        method = "POST",
        pathPattern = "/v1/products/1",
        statusCode = 500,
        delayMs = 0L,
        responseBody = "{\"error\": \"fail\"}",
        enabled = false,
    ),
)

@Preview(name = "MockRuleGroupCard — Light", showBackground = true, widthDp = 390)
@Composable
private fun MockRuleGroupCardLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        MockRuleGroupCard(
            rules = previewMockRules,
            palette = LocalAppTracePalette.current,
            onEdit = {},
            onToggle = {},
            onDelete = {},
            highlightMatch = true,
            modifier = Modifier.padding(all = 12.dp),
        )
    }
}

@Preview(name = "MockRuleGroupCard — Dark", showBackground = true, widthDp = 390)
@Composable
private fun MockRuleGroupCardDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        MockRuleGroupCard(
            rules = previewMockRules,
            palette = LocalAppTracePalette.current,
            onEdit = {},
            onToggle = {},
            onDelete = {},
            modifier = Modifier.padding(all = 12.dp),
        )
    }
}
