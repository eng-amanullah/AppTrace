package com.apptrace.feature.settings.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonButton
import com.apptrace.core.ui.common.CommonOutlinedButton
import com.apptrace.core.ui.components.AppTraceToneBadge
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.AppTraceTone
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

@Composable
fun PermissionRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    actionLabel: String,
    palette: AppTracePalette,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(space = 8.dp),
        modifier = modifier
            .fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.weight(weight = 1f)) {
                Text(
                    text = title,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = palette.onSurface,
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = palette.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            AppTraceToneBadge(
                label = if (granted) {
                    stringResource(id = R.string.apptrace_perm_allowed)
                } else {
                    stringResource(id = R.string.apptrace_perm_off)
                },
                tone = if (granted) AppTraceTone.SUCCESS else AppTraceTone.WARNING,
                palette = palette,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        if (granted) {
            CommonOutlinedButton(
                text = actionLabel,
                palette = palette,
                enabled = false,
                onClick = onActionClick,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            CommonButton(
                text = actionLabel,
                palette = palette,
                onClick = onActionClick,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Preview(name = "PermissionRow — Allowed", showBackground = true, widthDp = 360)
@Composable
private fun PermissionRowAllowedPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        PermissionRow(
            title = "Notifications",
            subtitle = "Required for live inspector notifications.",
            granted = true,
            actionLabel = "Manage",
            palette = LocalAppTracePalette.current,
            onActionClick = {},
            modifier = Modifier
                .padding(all = 12.dp)
        )
    }
}

@Preview(name = "PermissionRow — Off Dark", showBackground = true, widthDp = 360)
@Composable
private fun PermissionRowOffDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        PermissionRow(
            title = "Display over other apps",
            subtitle = "Required to show the floating AppTrace bubble.",
            granted = false,
            actionLabel = "Open Settings",
            palette = LocalAppTracePalette.current,
            onActionClick = {},
            modifier = Modifier
                .padding(all = 12.dp)
        )
    }
}
