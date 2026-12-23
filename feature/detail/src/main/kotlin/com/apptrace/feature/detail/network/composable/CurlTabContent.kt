package com.apptrace.feature.detail.network.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonCard
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode

@Composable
fun CurlTabContent(
    curl: String,
    palette: AppTracePalette,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CommonCard(
        title = stringResource(id = R.string.apptrace_detail_curl_title),
        palette = palette,
        modifier = modifier,
        trailing = {
            Row {
                TextButton(onClick = onCopy) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(size = 16.dp),
                    )
                    Text(
                        modifier = Modifier.padding(start = 4.dp),
                        text = stringResource(id = R.string.apptrace_action_copy),
                        fontSize = 12.sp,
                    )
                }
                TextButton(
                    onClick = onShare,
                    enabled = curl.isNotBlank(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(size = 16.dp),
                    )
                    Text(
                        modifier = Modifier.padding(start = 4.dp),
                        text = stringResource(id = R.string.apptrace_action_share),
                        fontSize = 12.sp,
                    )
                }
            }
        },
    ) {
        Surface(
            shape = RoundedCornerShape(size = 8.dp),
            color = palette.surfaceContainerLow,
            border = BorderStroke(
                width = 1.dp,
                color = palette.outlineVariant.copy(alpha = 0.6f),
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            SelectionContainer {
                Text(
                    text = curl,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    color = palette.onSurface,
                    modifier = Modifier.padding(all = 12.dp),
                )
            }
        }
    }
}

@Preview(name = "CurlTabContent — Light", showBackground = true, widthDp = 390)
@Composable
private fun CurlTabContentLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        CurlTabContent(
            curl = "curl -X GET 'https://api.example.com/v1/products/42' -H 'Accept: application/json'",
            palette = LocalAppTracePalette.current,
            onCopy = {},
            onShare = {},
            modifier = Modifier.padding(all = 12.dp),
        )
    }
}

@Preview(name = "CurlTabContent — Dark", showBackground = true, widthDp = 390)
@Composable
private fun CurlTabContentDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        CurlTabContent(
            curl = "curl -X POST 'https://api.example.com/v1/orders' -d '{\"id\":1}'",
            palette = LocalAppTracePalette.current,
            onCopy = {},
            onShare = {},
            modifier = Modifier.padding(all = 12.dp),
        )
    }
}
