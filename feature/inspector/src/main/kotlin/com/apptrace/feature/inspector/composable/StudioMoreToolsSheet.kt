package com.apptrace.feature.inspector.composable

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.common.CommonBottomSheet
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Lightweight UI item rendered inside [StudioMoreToolsSheet].
 */
internal data class StudioMoreToolItem(
    val key: String,
    val label: String,
    val description: String,
    val icon: ImageVector,
    val selected: Boolean,
)

/**
 * Bottom sheet displaying overflow Device Studio tools so the bottom navigation bar
 * always stays a clean, non-scrollable 5-item bar on small phones.
 */
@Composable
internal fun StudioMoreToolsSheet(
    title: String,
    items: List<StudioMoreToolItem>,
    palette: AppTracePalette,
    onSelect: (key: String) -> Unit,
    onDismissRequest: () -> Unit,
) {
    CommonBottomSheet(
        title = title,
        palette = palette,
        onDismissRequest = onDismissRequest,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(space = 6.dp)) {
            items.forEach { item ->
                val bgColor = if (item.selected) {
                    palette.primary.copy(alpha = 0.1f)
                } else {
                    palette.surfaceContainerLow
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape = RoundedCornerShape(size = 10.dp))
                        .background(color = bgColor)
                        .clickable { onSelect(item.key) }
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(size = 36.dp)
                            .clip(shape = RoundedCornerShape(size = 8.dp))
                            .background(color = palette.primary.copy(alpha = 0.12f)),
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = palette.primary,
                            modifier = Modifier.size(size = 20.dp),
                        )
                    }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(space = 2.dp),
                        modifier = Modifier.weight(weight = 1f),
                    ) {
                        Text(
                            text = item.label,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.onSurface,
                        )
                        if (item.description.isNotBlank()) {
                            Text(
                                text = item.description,
                                fontSize = 12.sp,
                                color = palette.onSurfaceVariant,
                            )
                        }
                    }
                    if (item.selected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = palette.primary,
                            modifier = Modifier.size(size = 18.dp),
                        )
                    }
                }
            }
        }
    }
}

private val previewMoreTools = listOf(
    StudioMoreToolItem(
        key = "recomposition",
        label = "Compose",
        description = "Tracks recomposition count, rate, and stability",
        icon = Icons.Rounded.Layers,
        selected = true,
    ),
    StudioMoreToolItem(
        key = "lifecycle",
        label = "Lifecycle",
        description = "Activity, Fragment, and Compose screen events",
        icon = Icons.Rounded.History,
        selected = false,
    ),
)

@Preview(name = "StudioMoreToolsSheet — Light", showBackground = true, widthDp = 390, heightDp = 320)
@Composable
private fun StudioMoreToolsSheetLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        StudioMoreToolsSheet(
            title = "More Tools",
            items = previewMoreTools,
            palette = LocalAppTracePalette.current,
            onSelect = {},
            onDismissRequest = {},
        )
    }
}

@Preview(name = "StudioMoreToolsSheet — Dark", showBackground = true, widthDp = 390, heightDp = 320)
@Composable
private fun StudioMoreToolsSheetDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        StudioMoreToolsSheet(
            title = "More Tools",
            items = previewMoreTools,
            palette = LocalAppTracePalette.current,
            onSelect = {},
            onDismissRequest = {},
        )
    }
}
