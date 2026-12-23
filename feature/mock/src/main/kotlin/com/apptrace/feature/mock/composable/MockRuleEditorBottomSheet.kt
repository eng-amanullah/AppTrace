package com.apptrace.feature.mock.composable

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonBottomSheet
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.domain.model.MockRule

/**
 * Shared Create / Edit Mock Rule bottom sheet used in both `:feature:mock` and `NetworkDetailScreen`.
 */
@Composable
fun MockRuleEditorBottomSheet(
    existingRule: MockRule?,
    newRuleTitle: String,
    palette: AppTracePalette,
    onDismiss: () -> Unit,
    onSave: (MockRule) -> Unit,
) {
    CommonBottomSheet(
        title = if (existingRule == null) newRuleTitle else stringResource(id = R.string.apptrace_edit_mock_rule),
        subtitle = stringResource(id = R.string.apptrace_mock_rule_subtitle),
        palette = palette,
        onDismissRequest = onDismiss,
    ) {
        MockRuleEditorBottomSheetContent(
            existingRule = existingRule,
            palette = palette,
            onDismiss = onDismiss,
            onSave = onSave
        )
    }
}
