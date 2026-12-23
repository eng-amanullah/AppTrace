package com.apptrace.feature.mock.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonScaffold
import com.apptrace.core.ui.components.MockRuleEditorActions
import com.apptrace.core.ui.components.MockRuleEditorFormContent
import com.apptrace.core.ui.components.rememberMockRuleEditorFormState
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.MockRule

@Composable
fun MockRuleEditorScreen(
    editingRule: MockRule?,
    palette: AppTracePalette,
    onDismiss: () -> Unit,
    onSave: (MockRule) -> Unit,
    draft: MockRule? = null,
) {
    val state = rememberMockRuleEditorFormState(existingRule = editingRule, draft = draft)
    CommonScaffold(
        title = if (editingRule == null) {
            stringResource(id = R.string.apptrace_mock_editor_title_create)
        } else {
            stringResource(id = R.string.apptrace_mock_editor_title_edit)
        },
        subtitle = stringResource(id = R.string.apptrace_mock_editor_subtitle),
        palette = palette,
        onBackClick = onDismiss,
        bottomBar = {
            MockRuleEditorActions(
                existingRule = editingRule,
                palette = palette,
                state = state,
                onDismiss = onDismiss,
                onSave = onSave,
                modifier = Modifier
                    .background(color = palette.surface)
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            )
        },
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(all = 16.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues = innerPadding),
        ) {
            item {
                MockRuleEditorFormContent(
                    existingRule = editingRule,
                    palette = palette,
                    state = state,
                )
            }
        }
    }
}

@Preview(name = "MockRuleEditorScreen - Light", showBackground = true, widthDp = 412, heightDp = 760)
@Composable
private fun MockRuleEditorScreenLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        MockRuleEditorScreen(
            editingRule = null,
            palette = LocalAppTracePalette.current,
            onDismiss = {},
            onSave = {},
        )
    }
}

@Preview(name = "MockRuleEditorScreen - Dark", showBackground = true, widthDp = 412, heightDp = 760)
@Composable
private fun MockRuleEditorScreenDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        MockRuleEditorScreen(
            editingRule = MockRule(
                id = "preview-rule-1",
                method = "POST",
                pathPattern = "/v1/orders",
                statusCode = 201,
                delayMs = 180L,
                responseBody = """{"ok":true}""",
                responseHeaders = mapOf("content-type" to "application/json"),
                enabled = true,
            ),
            palette = LocalAppTracePalette.current,
            onDismiss = {},
            onSave = {},
        )
    }
}

