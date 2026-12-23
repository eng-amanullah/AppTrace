package com.apptrace.core.ui.common

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.TextSnippet
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTracePalette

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
                icon = Icons.Rounded.TextSnippet,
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
