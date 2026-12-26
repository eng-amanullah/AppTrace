package com.apptrace.feature.detail.network.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Empty state shown when a Request or Response has no payload body,
 * with an optional action chip to jump to Mock (for Response) or Overview (for Request).
 */
@Composable
internal fun MinimalBodyEmptyState(
    isResponse: Boolean,
    palette: AppTracePalette,
    onNavigateToTab: ((tabIndex: Int) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(space = 8.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp, horizontal = 16.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(size = 48.dp)
                .clip(shape = CircleShape)
                .background(color = palette.surfaceContainer),
        ) {
            Icon(
                imageVector = if (isResponse) Icons.Rounded.Inbox else Icons.Rounded.DataObject,
                contentDescription = null,
                tint = palette.onSurfaceVariant,
                modifier = Modifier.size(size = 24.dp),
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(space = 4.dp),
            modifier = Modifier.widthIn(max = 260.dp),
        ) {
            Text(
                text = if (isResponse) "No Response Body" else "No Request Body",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = if (isResponse) {
                    "No payload body was returned (0 B). You can still attach a mock payload from the Mock tab."
                } else {
                    "This request has no payload body (0 B). Check Overview for query parameters."
                },
                fontSize = 12.sp,
                color = palette.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        if (onNavigateToTab != null) {
            val targetTab = if (isResponse) 3 else 0
            val ctaLabel = if (isResponse) "Mock This Endpoint" else "View Overview"
            Surface(
                shape = RoundedCornerShape(size = 8.dp),
                color = palette.surface,
                border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
                modifier = Modifier
                    .padding(top = 4.dp)
                    .clip(shape = RoundedCornerShape(size = 8.dp))
                    .clickable { onNavigateToTab(targetTab) },
            ) {
                Text(
                    text = ctaLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.primary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@Preview(name = "MinimalBodyEmptyState — Request Light", showBackground = true)
@Composable
private fun MinimalBodyEmptyStateRequestLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        MinimalBodyEmptyState(
            isResponse = false,
            palette = LocalAppTracePalette.current,
            onNavigateToTab = {},
        )
    }
}

@Preview(name = "MinimalBodyEmptyState — Response Dark", showBackground = true)
@Composable
private fun MinimalBodyEmptyStateResponseDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        MinimalBodyEmptyState(
            isResponse = true,
            palette = LocalAppTracePalette.current,
            onNavigateToTab = {},
        )
    }
}
