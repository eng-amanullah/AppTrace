package com.apptrace.core.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonButton
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.MockRule

@Composable
fun MockRuleEditorActions(
    existingRule: MockRule?,
    palette: AppTracePalette,
    state: MockRuleEditorFormState,
    onDismiss: () -> Unit,
    onSave: (rule: MockRule) -> Unit,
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

@Preview(name = "MockRuleEditorActions — Light", showBackground = true, widthDp = 360)
@Composable
private fun MockRuleEditorActionsLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        MockRuleEditorActions(
            existingRule = null,
            palette = LocalAppTracePalette.current,
            state = rememberMockRuleEditorFormState(existingRule = null),
            onDismiss = {},
            onSave = {},
            modifier = Modifier.padding(all = 12.dp),
        )
    }
}

@Preview(name = "MockRuleEditorActions — Update Dark", showBackground = true, widthDp = 360)
@Composable
private fun MockRuleEditorActionsDarkPreview() {
    val rule = MockRule(id = "m1", method = "GET", pathPattern = "/api/v1/items", statusCode = 200)
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        MockRuleEditorActions(
            existingRule = rule,
            palette = LocalAppTracePalette.current,
            state = rememberMockRuleEditorFormState(existingRule = rule),
            onDismiss = {},
            onSave = {},
            modifier = Modifier.padding(all = 12.dp),
        )
    }
}
