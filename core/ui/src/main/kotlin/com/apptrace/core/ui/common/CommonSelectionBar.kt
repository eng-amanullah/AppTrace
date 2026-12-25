package com.apptrace.core.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Shared contextual selection action bar used in multi-select lists (Activity Feed, Mock Rules, etc.).
 * Displays the selected count on the left and **All / Clear** + **Delete** actions on the right.
 */
@Composable
fun CommonSelectionBar(
    selectedCount: Int,
    allSelected: Boolean,
    palette: AppTracePalette,
    onToggleSelectAll: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DisableSelection {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = modifier
                .fillMaxWidth()
                .background(color = palette.surfaceContainerLow)
                .padding(horizontal = 16.dp, vertical = 4.dp),
        ) {
            Text(
                text = stringResource(id = R.string.apptrace_mock_selected_count, selectedCount),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.primary,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = onToggleSelectAll,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = if (allSelected) "Clear" else "All",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (allSelected) palette.onSurfaceVariant else palette.primary,
                    )
                }
                TextButton(
                    onClick = onDeleteClick,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.apptrace_studio_delete),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.error,
                    )
                }
            }
        }
    }
}

@Preview(name = "CommonSelectionBar — Light", showBackground = true, widthDp = 390)
@Composable
private fun CommonSelectionBarLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        CommonSelectionBar(
            selectedCount = 3,
            allSelected = false,
            palette = LocalAppTracePalette.current,
            onToggleSelectAll = {},
            onDeleteClick = {},
        )
    }
}

@Preview(name = "CommonSelectionBar — Dark (All)", showBackground = true, widthDp = 390)
@Composable
private fun CommonSelectionBarDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        CommonSelectionBar(
            selectedCount = 8,
            allSelected = true,
            palette = LocalAppTracePalette.current,
            onToggleSelectAll = {},
            onDeleteClick = {},
        )
    }
}
