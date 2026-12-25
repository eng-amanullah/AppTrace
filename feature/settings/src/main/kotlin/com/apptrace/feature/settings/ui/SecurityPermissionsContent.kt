package com.apptrace.feature.settings.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.common.CommonScaffold
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

@Composable
fun SecurityPermissionsContent(
    palette: AppTracePalette,
    notificationGranted: Boolean,
    overlayGranted: Boolean,
    onBack: () -> Unit,
    onUnlock: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
) {
    CommonScaffold(
        title = "Security & Permissions",
        palette = palette,
        onBackClick = onBack,
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(bottom = 24.dp),
            modifier = Modifier
                .fillMaxSize()
                .background(color = palette.background)
                .padding(paddingValues = innerPadding),
        ) {
            item {
                Column(
                    modifier = Modifier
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
                        text = "Verify Identity to Open AppTrace",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.onSurface,
                    )
                    Text(
                        text = "Use fingerprint or face unlock to inspect HTTP tokens, mocks, and local database rows.",
                        fontSize = 14.sp,
                        color = palette.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Surface(
                        color = palette.surfaceContainerLow,
                        modifier = Modifier.padding(top = 4.dp),
                    ) {
                        Text(
                            text = "Re-lock delay: 1 min after background",
                            fontSize = 12.sp,
                            color = palette.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                    Button(
                        onClick = onUnlock,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Unlock with Fingerprint / Face")
                    }
                    TextButton(onClick = onUnlock) {
                        Text("Use Device PIN / Pattern")
                    }
                }
            }
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Text(
                        text = "Required Android Permissions",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.primary,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    Text(
                        text = "Display Over Other Apps",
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
                        text = if (overlayGranted) "GRANTED" else "REQUIRED",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (overlayGranted) palette.success else palette.warning,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    TextButton(onClick = onOpenOverlaySettings) {
                        Text("Open Overlay Settings")
                    }
                    Text(
                        text = "Notifications (Android 13+)",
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
                        text = if (notificationGranted) "GRANTED" else "NOT GRANTED",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (notificationGranted) palette.success else palette.warning,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
        }
    }
}

@Preview(name = "SecurityPermissions — Light", showBackground = true, widthDp = 390, heightDp = 760)
@Composable
private fun SecurityPermissionsLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        SecurityPermissionsContent(
            palette = LocalAppTracePalette.current,
            notificationGranted = true,
            overlayGranted = false,
            onBack = {},
            onUnlock = {},
            onOpenOverlaySettings = {},
        )
    }
}

@Preview(name = "SecurityPermissions — Dark", showBackground = true, widthDp = 390, heightDp = 760)
@Composable
private fun SecurityPermissionsDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        SecurityPermissionsContent(
            palette = LocalAppTracePalette.current,
            notificationGranted = true,
            overlayGranted = true,
            onBack = {},
            onUnlock = {},
            onOpenOverlaySettings = {},
        )
    }
}
