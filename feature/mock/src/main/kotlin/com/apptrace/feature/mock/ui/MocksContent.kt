package com.apptrace.feature.mock.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonButton
import com.apptrace.core.ui.common.CommonEmptyState
import com.apptrace.core.ui.components.MockRuleGroupCard
import com.apptrace.core.ui.components.AppTraceToneBadge
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.AppTraceTone
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.MockRule
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.utils.PreviewSampleData
import com.apptrace.feature.mock.contract.MocksState
import com.apptrace.feature.mock.contract.MocksEvent

/**
 * Pure stateless UI for the Mocks tab.
 * Receives [MocksState] and emits [MocksEvent].
 */
@Composable
fun MocksContent(
    mockRules: List<MockRule>,
    groupedRules: List<List<MockRule>>,
    activeCount: Int,
    uiState: MocksState,
    palette: AppTracePalette,
    onEvent: (MocksEvent) -> Unit,
    onIntent: (InspectorIntent) -> Unit,
) {
    if (uiState.showEditorScreen) {
        MockRuleEditorScreen(
            editingRule = uiState.editingRule,
            palette = palette,
            onDismiss = { onEvent(MocksEvent.DismissEditor) },
            onSave = { updated ->
                onEvent(
                    MocksEvent.SaveRule(
                        rule = updated,
                        onIntent = onIntent,
                    ),
                )
            },
        )
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(all = 16.dp),
        verticalArrangement = Arrangement.spacedBy(space = 10.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(color = palette.background),
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(size = 12.dp),
                color = palette.surface,
                border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(all = 14.dp),
                ) {
                    Column(modifier = Modifier.weight(weight = 1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(space = 8.dp),
                        ) {
                            Text(
                                text = stringResource(id = R.string.apptrace_mock_engine_title),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                color = palette.onSurface,
                            )
                            AppTraceToneBadge(
                                label = stringResource(
                                    id = R.string.apptrace_mock_active_count,
                                    activeCount,
                                    mockRules.size,
                                ),
                                tone = if (activeCount > 0) AppTraceTone.SUCCESS else AppTraceTone.INFO,
                                palette = palette,
                            )
                        }
                        Text(
                            text = stringResource(id = R.string.apptrace_mock_engine_subtitle),
                            fontSize = 12.sp,
                            color = palette.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    CommonButton(
                        text = stringResource(id = R.string.apptrace_new_rule),
                        icon = Icons.Rounded.Add,
                        palette = palette,
                        onClick = { onEvent(MocksEvent.OpenCreateEditor) },
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        }

        if (groupedRules.isEmpty()) {
            item {
                CommonEmptyState(
                    icon = Icons.Rounded.Add,
                    title = stringResource(id = R.string.apptrace_mock_empty_title),
                    subtitle = stringResource(id = R.string.apptrace_mock_empty_subtitle),
                    palette = palette,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                )
            }
        } else {
            items(
                items = groupedRules,
                key = { rules -> rules.first().pathPattern.trim().lowercase() },
            ) { rules ->
                MockRuleGroupCard(
                    rules = rules,
                    palette = palette,
                    onEdit = { rule -> onEvent(MocksEvent.OpenEditEditor(rule = rule)) },
                    onToggle = { id -> onEvent(MocksEvent.ToggleRule(id = id, onIntent = onIntent)) },
                    onDelete = { id -> onEvent(MocksEvent.DeleteRule(id = id, onIntent = onIntent)) },
                )
            }
        }
    }
}

@Preview(name = "MocksContent — Light", showBackground = true, widthDp = 412, heightDp = 700)
@Composable
private fun MocksContentLightPreview() {
    val rules = PreviewSampleData.sampleMockRules
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        MocksContent(
            mockRules = rules,
            groupedRules = rules.groupBy { it.pathPattern }.values.toList(),
            activeCount = rules.count { it.enabled },
            uiState = MocksState(),
            palette = LocalAppTracePalette.current,
            onEvent = {},
            onIntent = {},
        )
    }
}

@Preview(name = "MocksContent — Dark", showBackground = true, widthDp = 412, heightDp = 700)
@Composable
private fun MocksContentDarkPreview() {
    val rules = PreviewSampleData.sampleMockRules
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        MocksContent(
            mockRules = rules,
            groupedRules = rules.groupBy { it.pathPattern }.values.toList(),
            activeCount = rules.count { it.enabled },
            uiState = MocksState(),
            palette = LocalAppTracePalette.current,
            onEvent = {},
            onIntent = {},
        )
    }
}
