package com.apptrace.core.ui.common

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TextSnippet
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

/**
 * Standard Chucker-style share bottom sheet with all 4 options:
 * Share as text, Share as cURL command, Share as file, and Share as .har file.
 */
@Composable
fun CommonShareSheet(
    subtitle: String,
    palette: AppTracePalette,
    onDismissRequest: () -> Unit,
    onShareText: () -> Unit,
    onShareCurl: () -> Unit,
    onShareFile: () -> Unit,
    onShareHar: () -> Unit,
) {
    CommonActionSheet(
        title = stringResource(id = R.string.apptrace_share_title),
        subtitle = subtitle,
        palette = palette,
        onDismissRequest = onDismissRequest,
        actions = listOf(
            CommonSheetAction(
                title = stringResource(id = R.string.apptrace_share_text_title),
                subtitle = stringResource(id = R.string.apptrace_share_text_subtitle),
                icon = Icons.AutoMirrored.Rounded.TextSnippet,
                tint = palette.primary,
                onClick = onShareText,
            ),
            CommonSheetAction(
                title = stringResource(id = R.string.apptrace_share_curl_title),
                subtitle = stringResource(id = R.string.apptrace_share_curl_subtitle),
                icon = Icons.Rounded.Terminal,
                tint = palette.info,
                onClick = onShareCurl,
            ),
            CommonSheetAction(
                title = stringResource(id = R.string.apptrace_share_file_title),
                subtitle = stringResource(id = R.string.apptrace_share_file_subtitle),
                icon = Icons.Rounded.Description,
                tint = palette.success,
                onClick = onShareFile,
            ),
            CommonSheetAction(
                title = stringResource(id = R.string.apptrace_share_har_title),
                subtitle = stringResource(id = R.string.apptrace_share_har_subtitle),
                icon = Icons.Rounded.DataObject,
                tint = palette.warning,
                onClick = onShareHar,
            ),
        ),
    )
}

@Preview(name = "CommonShareSheet — Light", showBackground = true, widthDp = 390, heightDp = 460)
@Composable
private fun CommonShareSheetLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        CommonShareSheet(
            subtitle = "GET /api/v1/items",
            palette = LocalAppTracePalette.current,
            onDismissRequest = {},
            onShareText = {},
            onShareCurl = {},
            onShareFile = {},
            onShareHar = {},
        )
    }
}
