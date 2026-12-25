package com.apptrace.feature.settings.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonScaffold
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.settings.composable.BiometricPromptSection
import com.apptrace.feature.settings.composable.RequiredPermissionsSection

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
        title = stringResource(id = R.string.apptrace_sec_screen_title),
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
                BiometricPromptSection(
                    palette = palette,
                    onUnlock = onUnlock,
                )
            }
            item {
                RequiredPermissionsSection(
                    palette = palette,
                    notificationGranted = notificationGranted,
                    overlayGranted = overlayGranted,
                    onOpenOverlaySettings = onOpenOverlaySettings,
                )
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
