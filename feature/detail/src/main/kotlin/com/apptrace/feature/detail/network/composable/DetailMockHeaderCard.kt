package com.apptrace.feature.detail.network.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonButton
import com.apptrace.core.ui.common.CommonCard
import com.apptrace.core.ui.components.MockRuleGroupCard
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.MockRule

@Composable
fun DetailMockHeaderCard(
    method: String,
    endpointPath: String,
    totalCount: Int,
    activeCount: Int,
    palette: AppTracePalette,
    onCreateMock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CommonCard(
        title = if (totalCount > 0) {
            stringResource(
                id = R.string.apptrace_detail_mock_header_title,
                totalCount,
                activeCount,
            )
        } else {
            stringResource(id = R.string.apptrace_detail_mock_header_title_empty)
        },
        palette = palette,
        modifier = modifier,
    ) {
        Text(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            text = if (totalCount > 0) {
                stringResource(
                    id = R.string.apptrace_detail_mock_header_subtitle_with_mocks,
                    method,
                    endpointPath,
                )
            } else {
                stringResource(
                    id = R.string.apptrace_detail_mock_header_subtitle_empty,
                    method,
                    endpointPath,
                )
            },
            fontSize = 12.sp,
            color = palette.onSurfaceVariant,
        )

        CommonButton(
            text = stringResource(id = R.string.apptrace_detail_create_mock),
            icon = Icons.Rounded.DataObject,
            palette = palette,
            modifier = Modifier
                .fillMaxWidth()
                .padding(all = 12.dp,),
            onClick = onCreateMock,
        )
    }
}

@Preview(name = "DetailMockHeaderCard — Empty", showBackground = true, widthDp = 390)
@Composable
private fun DetailMockHeaderCardEmptyPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        DetailMockHeaderCard(
            method = "GET",
            endpointPath = "/v1/products/42",
            totalCount = 0,
            activeCount = 0,
            palette = LocalAppTracePalette.current,
            onCreateMock = {},
            modifier = Modifier.padding(all = 12.dp),
        )
    }
}

@Preview(name = "DetailMockHeaderCard — With Mocks Dark", showBackground = true, widthDp = 390)
@Composable
private fun DetailMockHeaderCardActiveDarkPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 10.dp),
            modifier = Modifier.padding(all = 12.dp),
        ) {
            DetailMockHeaderCard(
                method = "POST",
                endpointPath = "/v1/orders",
                totalCount = 2,
                activeCount = 1,
                palette = LocalAppTracePalette.current,
                onCreateMock = {},
            )
            MockRuleGroupCard(
                rules = listOf(
                    MockRule(
                        id = "m1",
                        method = "POST",
                        pathPattern = "/v1/orders",
                        statusCode = 200,
                        responseBody = "{\"ok\":true}",
                        enabled = true,
                    ),
                ),
                palette = LocalAppTracePalette.current,
                onEdit = {},
                onToggle = {},
                onDelete = {},
                highlightMatch = true,
            )
        }
    }
}
