package com.apptrace.feature.settings.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.common.CommonBottomSheet
import com.apptrace.core.ui.common.CommonButton
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Reusable permission rationale item displayed inside [PermissionRequestBottomSheet].
 */
internal data class PermissionRationaleItem(
    val title: String,
    val description: String,
)

/**
 * Bottom sheet explaining which permission(s) are required and why before triggering
 * the in-app permission dialog or navigating to system settings.
 */
@Composable
internal fun PermissionRequestBottomSheet(
    title: String,
    subtitle: String,
    permissions: List<PermissionRationaleItem>,
    actionLabel: String,
    palette: AppTracePalette,
    onAllowClick: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    CommonBottomSheet(
        title = title,
        subtitle = subtitle,
        palette = palette,
        onDismissRequest = onDismissRequest,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(space = 10.dp)) {
            permissions.forEach { item ->
                Column(verticalArrangement = Arrangement.spacedBy(space = 2.dp)) {
                    Text(
                        text = item.title,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = palette.onSurface,
                    )
                    Text(
                        text = item.description,
                        fontSize = 12.sp,
                        color = palette.onSurfaceVariant,
                    )
                }
            }
            CommonButton(
                text = actionLabel,
                palette = palette,
                onClick = onAllowClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
            )
        }
    }
}

@Preview(name = "PermissionRequestBottomSheet — Light", showBackground = true, widthDp = 390, heightDp = 420)
@Composable
private fun PermissionRequestBottomSheetLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        PermissionRequestBottomSheet(
            title = "Floating Bubble Permissions",
            subtitle = "Required to display the live inspector bubble over your app",
            permissions = listOf(
                PermissionRationaleItem(
                    title = "Notifications (POST_NOTIFICATIONS)",
                    description = "Shows the persistent inspector bubble and live request updates.",
                ),
                PermissionRationaleItem(
                    title = "Display over other apps (SYSTEM_ALERT_WINDOW)",
                    description = "Allows opening AppTrace quickly from any screen.",
                ),
            ),
            actionLabel = "Allow",
            palette = LocalAppTracePalette.current,
            onAllowClick = {},
            onDismissRequest = {},
        )
    }
}

@Preview(name = "PermissionRequestBottomSheet — Dark", showBackground = true, widthDp = 390, heightDp = 360)
@Composable
private fun PermissionRequestBottomSheetDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        PermissionRequestBottomSheet(
            title = "Notification Permission",
            subtitle = "Required to show live network and crash summaries",
            permissions = listOf(
                PermissionRationaleItem(
                    title = "Notifications (POST_NOTIFICATIONS)",
                    description = "Keeps a silent summary notification in the shade so you can open AppTrace anytime.",
                ),
            ),
            actionLabel = "Allow",
            palette = LocalAppTracePalette.current,
            onAllowClick = {},
            onDismissRequest = {},
        )
    }
}
