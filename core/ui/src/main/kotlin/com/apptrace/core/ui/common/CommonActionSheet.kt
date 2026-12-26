package com.apptrace.core.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/** Action item rendered inside [CommonActionSheet]. */
data class CommonSheetAction(
    val title: String,
    val subtitle: String? = null,
    val icon: ImageVector,
    val tint: Color? = null,
    val enabled: Boolean = true,
    val onClick: () -> Unit,
)

/**
 * Reusable action list bottom sheet replacing popup menus and option dialogs.
 */
@Composable
fun CommonActionSheet(
    title: String,
    actions: List<CommonSheetAction>,
    palette: AppTracePalette,
    onDismissRequest: () -> Unit,
    subtitle: String? = null,
) {
    CommonBottomSheet(
        title = title,
        subtitle = subtitle,
        palette = palette,
        onDismissRequest = onDismissRequest,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(space = 8.dp)) {
            actions.forEach { action ->
                val accent = action.tint ?: palette.primary
                val contentAlpha = if (action.enabled) 1f else 0.4f
                Surface(
                    shape = RoundedCornerShape(size = 12.dp),
                    color = palette.surfaceContainerLow.copy(alpha = contentAlpha),
                    border = BorderStroke(width = 1.dp, color = palette.outlineVariant.copy(alpha = if (action.enabled) 0.6f else 0.3f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape = RoundedCornerShape(size = 12.dp))
                        .clickable(enabled = action.enabled) {
                            onDismissRequest()
                            action.onClick()
                        },
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(size = 36.dp)
                                .clip(shape = RoundedCornerShape(size = 10.dp))
                                .background(color = accent.copy(alpha = if (palette.isDark) 0.20f else 0.12f)),
                        ) {
                            Icon(
                                imageVector = action.icon,
                                contentDescription = null,
                                tint = accent.copy(alpha = contentAlpha),
                                modifier = Modifier.size(size = 18.dp),
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(weight = 1f)
                                .padding(start = 12.dp),
                        ) {
                            Text(
                                text = action.title,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = palette.onSurface.copy(alpha = contentAlpha),
                            )
                            if (!action.subtitle.isNullOrBlank()) {
                                Text(
                                    text = action.subtitle,
                                    fontSize = 11.sp,
                                    color = palette.onSurfaceVariant.copy(alpha = contentAlpha),
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = palette.onSurfaceVariant.copy(alpha = contentAlpha),
                            modifier = Modifier.size(size = 18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "CommonActionSheet — Light", showBackground = true, widthDp = 390, heightDp = 420)
@Composable
private fun CommonActionSheetLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        CommonActionSheet(
            title = "Actions",
            subtitle = "Choose an action",
            palette = LocalAppTracePalette.current,
            onDismissRequest = {},
            actions = listOf(
                CommonSheetAction(
                    title = "Copy URL",
                    subtitle = "Copy endpoint URL to clipboard",
                    icon = Icons.Rounded.ChevronRight,
                    onClick = {},
                ),
            ),
        )
    }
}
