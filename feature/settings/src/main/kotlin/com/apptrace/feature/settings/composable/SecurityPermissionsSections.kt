package com.apptrace.feature.settings.composable

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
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

@Composable
internal fun BiometricPromptSection(
    palette: AppTracePalette,
    onUnlock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(space = 12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(space = 16.dp)) {
            Icon(
                imageVector = Icons.Rounded.Fingerprint,
                contentDescription = null,
                tint = palette.primary,
                modifier = Modifier.size(size = 32.dp),
            )
            Icon(
                imageVector = Icons.Rounded.Face,
                contentDescription = null,
                tint = palette.primary,
                modifier = Modifier.size(size = 32.dp),
            )
        }
        Text(
            text = stringResource(id = R.string.apptrace_sec_verify_title),
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = palette.onSurface,
        )
        Text(
            text = stringResource(id = R.string.apptrace_sec_verify_subtitle),
            fontSize = 14.sp,
            color = palette.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
        )
        Surface(
            color = palette.surfaceContainerLow,
            modifier = Modifier.padding(top = 4.dp),
        ) {
            Text(
                text = stringResource(id = R.string.apptrace_sec_relock_delay_hint),
                fontSize = 12.sp,
                color = palette.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
        Button(
            onClick = onUnlock,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = stringResource(id = R.string.apptrace_sec_unlock_biometric))
        }
        TextButton(onClick = onUnlock) {
            Text(text = stringResource(id = R.string.apptrace_sec_unlock_credential))
        }
    }
}

@Composable
internal fun RequiredPermissionsSection(
    palette: AppTracePalette,
    notificationGranted: Boolean,
    overlayGranted: Boolean,
    onOpenOverlaySettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        Text(
            text = stringResource(id = R.string.apptrace_sec_required_permissions),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = palette.primary,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        Text(
            text = stringResource(id = R.string.apptrace_sec_overlay_title),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.onSurface,
        )
        Text(
            text = "SYSTEM_ALERT_WINDOW",
            fontSize = 12.sp,
            color = palette.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp),
        )
        Text(
            text = stringResource(
                id = if (overlayGranted) R.string.apptrace_sec_granted else R.string.apptrace_sec_required,
            ),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (overlayGranted) palette.success else palette.warning,
            modifier = Modifier.padding(top = 6.dp),
        )
        TextButton(onClick = onOpenOverlaySettings) {
            Text(text = stringResource(id = R.string.apptrace_sec_open_overlay_settings))
        }
        Text(
            text = stringResource(id = R.string.apptrace_sec_notifications_title),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.onSurface,
            modifier = Modifier.padding(top = 12.dp),
        )
        Text(
            text = "POST_NOTIFICATIONS",
            fontSize = 12.sp,
            color = palette.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp),
        )
        Text(
            text = stringResource(
                id = if (notificationGranted) R.string.apptrace_sec_granted else R.string.apptrace_sec_not_granted,
            ),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (notificationGranted) palette.success else palette.warning,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Preview(name = "BiometricPromptSection — Light", showBackground = true, widthDp = 390)
@Composable
private fun BiometricPromptSectionLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        val palette = LocalAppTracePalette.current
        Column(modifier = Modifier.background(color = palette.background)) {
            BiometricPromptSection(palette = palette, onUnlock = {})
        }
    }
}

@Preview(name = "RequiredPermissionsSection — Dark", showBackground = true, widthDp = 390)
@Composable
private fun RequiredPermissionsSectionDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        val palette = LocalAppTracePalette.current
        Column(modifier = Modifier.background(color = palette.background).padding(vertical = 16.dp)) {
            RequiredPermissionsSection(
                palette = palette,
                notificationGranted = true,
                overlayGranted = false,
                onOpenOverlaySettings = {},
            )
        }
    }
}
