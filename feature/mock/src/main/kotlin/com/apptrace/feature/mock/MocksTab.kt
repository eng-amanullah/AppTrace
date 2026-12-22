package com.apptrace.feature.mock

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.domain.model.MockRule
import com.apptrace.core.ui.R
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.mvi.InspectorState
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTone
import com.apptrace.core.ui.components.AppTraceToneBadge
import com.apptrace.feature.inspector.ui.MockRuleEditorSheet
import com.apptrace.feature.inspector.ui.MockRuleGroupCard
import com.apptrace.core.ui.common.CommonButton

/**
 * Standalone Mock Engine tab module (`:feature-mock`).
 * Groups mock rules by endpoint inside shared cards and supports create, edit, toggle, and delete.
 */
@Composable
fun MocksTab(
    state: InspectorState,
    palette: AppTracePalette,
    onIntent: (InspectorIntent) -> Unit,
) {
    var showEditorSheet by remember { mutableStateOf(false) }
    var editingRule by remember { mutableStateOf<MockRule?>(null) }
    val activeCount = state.mockRules.count { it.enabled }

    val groupedRules = remember(state.mockRules) {
        state.mockRules
            .groupBy { it.pathPattern.trim().lowercase() }
            .values
            .toList()
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(14.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(R.string.apptrace_mock_engine_title),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                color = palette.onSurface,
                            )
                            Spacer(Modifier.width(8.dp))
                            AppTraceToneBadge("$activeCount active", AppTraceTone.SUCCESS, palette)
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.apptrace_mock_engine_subtitle),
                            fontSize = 12.sp,
                            color = palette.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    CommonButton(
                        text = stringResource(R.string.apptrace_new_rule),
                        icon = Icons.Rounded.Add,
                        palette = palette,
                        onClick = {
                            editingRule = null
                            showEditorSheet = true
                        },
                    )
                }
            }
        }

        items(groupedRules, key = { it.first().pathPattern.trim().lowercase() }) { rules ->
            MockRuleGroupCard(
                rules = rules,
                palette = palette,
                onEdit = { rule ->
                    editingRule = rule
                    showEditorSheet = true
                },
                onToggle = { id -> onIntent(InspectorIntent.ToggleMockRule(id)) },
                onDelete = { id -> onIntent(InspectorIntent.RemoveMockRule(id)) },
            )
        }
    }

    if (showEditorSheet) {
        MockRuleEditorSheet(
            existingRule = editingRule,
            newRuleTitle = stringResource(R.string.apptrace_new_rule),
            palette = palette,
            onDismiss = {
                showEditorSheet = false
                editingRule = null
            },
            onSave = { updated ->
                onIntent(InspectorIntent.AddMockRule(updated))
                showEditorSheet = false
                editingRule = null
            },
        )
    }
}

@Preview(name = "Mocks Tab — Light", showBackground = true, widthDp = 412, heightDp = 700)
@Composable
private fun MocksTabLightPreview() {
    val state = com.apptrace.feature.inspector.ui.PreviewSampleData.state(com.apptrace.domain.model.AppTraceThemeMode.LIGHT, activeHubTab = 1)
    com.apptrace.core.ui.theme.AppTraceTheme(themeMode = com.apptrace.domain.model.AppTraceThemeMode.LIGHT) {
        MocksTab(state = state, palette = com.apptrace.core.ui.theme.LocalAppTracePalette.current, onIntent = {})
    }
}

@Preview(name = "Mocks Tab — Dark", showBackground = true, widthDp = 412, heightDp = 700)
@Composable
private fun MocksTabDarkPreview() {
    val state = com.apptrace.feature.inspector.ui.PreviewSampleData.state(com.apptrace.domain.model.AppTraceThemeMode.DARK, activeHubTab = 1)
    com.apptrace.core.ui.theme.AppTraceTheme(themeMode = com.apptrace.domain.model.AppTraceThemeMode.DARK) {
        MocksTab(state = state, palette = com.apptrace.core.ui.theme.LocalAppTracePalette.current, onIntent = {})
    }
}
