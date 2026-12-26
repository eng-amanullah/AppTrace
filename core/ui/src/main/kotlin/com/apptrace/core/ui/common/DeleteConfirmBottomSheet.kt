package com.apptrace.core.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Confirmation warning bottom sheet displayed before permanently deleting selected items.
 * Delegates to [CommonWarningBottomSheet] (backed by [CommonBottomSheet]).
 */
@Composable
fun DeleteConfirmBottomSheet(
    title: String,
    message: String,
    palette: AppTracePalette,
    confirmLabel: String = "Delete",
    onConfirm: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    CommonWarningBottomSheet(
        title = title,
        message = message,
        palette = palette,
        primaryLabel = confirmLabel,
        onPrimaryClick = onConfirm,
        secondaryLabel = "Cancel",
        useErrorButtonColor = true,
        onDismissRequest = onDismissRequest,
    )
}

@Preview(name = "DeleteConfirmBottomSheet — Light", showBackground = true, widthDp = 390, heightDp = 360)
@Composable
private fun DeleteConfirmBottomSheetLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        DeleteConfirmBottomSheet(
            title = "Delete items?",
            message = "This will permanently remove the selected items.",
            palette = LocalAppTracePalette.current,
            onConfirm = {},
            onDismissRequest = {},
        )
    }
}
