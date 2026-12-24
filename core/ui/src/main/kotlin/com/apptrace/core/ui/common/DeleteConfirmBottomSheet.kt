package com.apptrace.core.ui.common

import androidx.compose.runtime.Composable
import com.apptrace.core.ui.theme.AppTracePalette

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
