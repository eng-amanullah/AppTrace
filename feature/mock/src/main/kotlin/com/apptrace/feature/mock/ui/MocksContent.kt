package com.apptrace.feature.mock.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.format.AppTraceFormat
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.CommonEmptyState
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceInterfaceMode
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.MockRule
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.navigation.MockEditorRoute
import com.apptrace.feature.inspector.utils.PreviewSampleData
import com.apptrace.feature.mock.contract.MocksEvent

/**
 * Pure stateless UI for the Mocks bottom tab matching `code copy 3.html` (API Mocks — Minimal) 1:1.
 */
@Composable
fun MocksContent(
    mockRules: List<MockRule>,
    groupedRules: List<List<MockRule>>,
    activeCount: Int,
    palette: AppTracePalette,
    onEvent: (MocksEvent) -> Unit,
    onIntent: (InspectorIntent) -> Unit,
) {
    val flatRules = groupedRules.flatten()
    val listState = rememberLazyListState()
    var visibleCount by remember(key1 = flatRules.size) {
        mutableIntStateOf(value = AppTraceConstants.DEFAULT_PAGE_SIZE)
    }
    val pagedRules = remember(key1 = flatRules, key2 = visibleCount) {
        flatRules.take(n = visibleCount)
    }
    val shouldLoadMore by remember(key1 = listState, key2 = pagedRules.size, key3 = flatRules.size) {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            pagedRules.size < flatRules.size && lastVisible >= pagedRules.size - 3
        }
    }
    LaunchedEffect(key1 = shouldLoadMore) {
        if (shouldLoadMore) {
            visibleCount += AppTraceConstants.DEFAULT_PAGE_SIZE
        }
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(bottom = 16.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(color = palette.surface),
    ) {
        item(key = "mock_summary_bar") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(color = palette.surfaceContainerLow)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Text(
                    text = "$activeCount active • ${mockRules.size} rules",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.onSurfaceVariant,
                )
                TextButton(
                    onClick = {
                        onIntent(InspectorIntent.PushRoute(MockEditorRoute()))
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .size(size = 16.dp),
                    )
                    Text(
                        text = stringResource(id = R.string.apptrace_new_rule),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primary,
                    )
                }
            }
            HorizontalDivider(
                thickness = 1.dp,
                color = palette.outlineVariant.copy(alpha = 0.6f),
            )
        }

        if (flatRules.isEmpty()) {
            item(key = "mock_empty") {
                CommonEmptyState(
                    icon = Icons.Rounded.Science,
                    title = stringResource(id = R.string.apptrace_mock_empty_title),
                    subtitle = stringResource(id = R.string.apptrace_mock_empty_subtitle),
                    palette = palette,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                )
            }
        } else {
            items(
                items = pagedRules,
                key = { rule -> rule.id },
            ) { rule ->
                val statusColor = if (!rule.enabled) {
                    palette.onSurfaceVariant
                } else {
                    when {
                        rule.statusCode in 200..299 -> palette.success
                        rule.statusCode in 400..499 -> palette.warning
                        rule.statusCode >= 500 -> palette.error
                        else -> palette.onSurfaceVariant
                    }
                }
                val titleColor = if (rule.enabled && rule.statusCode >= 400) {
                    statusColor
                } else {
                    palette.onSurface
                }
                val bodyBytes = rule.responseBody.toByteArray().size.toLong()
                val stateLabel = if (rule.enabled) "Active" else "Paused"

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color = if (rule.enabled) palette.surface else palette.surfaceContainerLow,
                        ),
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(space = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onIntent(
                                    InspectorIntent.PushRoute(
                                        MockEditorRoute(existingRule = rule),
                                    ),
                                )
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Text(
                            text = rule.statusCode.toString(),
                            color = statusColor,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .width(width = 44.dp)
                                .padding(top = 2.dp),
                        )

                        Column(
                            verticalArrangement = Arrangement.spacedBy(space = 4.dp),
                            modifier = Modifier.weight(weight = 1f),
                        ) {
                            Text(
                                text = "${rule.method} ${rule.pathPattern}",
                                color = titleColor,
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Delay ${rule.delayMs} ms • ${AppTraceFormat.bytes(size = bodyBytes)} • $stateLabel",
                                color = palette.onSurfaceVariant,
                                fontSize = 12.sp,
                            )
                        }

                        Switch(
                            checked = rule.enabled,
                            onCheckedChange = {
                                onEvent(MocksEvent.ToggleRule(id = rule.id, onIntent = onIntent))
                            },
                        )
                    }
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = palette.outlineVariant.copy(alpha = 0.6f),
                    )
                }
            }
        }
    }
}

@Preview(name = "MocksContent — Light", showBackground = true, widthDp = 390, heightDp = 700)
@Composable
private fun MocksContentLightPreview() {
    val rules = PreviewSampleData.sampleMockRules
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        MocksContent(
            mockRules = rules,
            groupedRules = rules.groupBy { it.pathPattern }.values.toList(),
            activeCount = rules.count { it.enabled },
            palette = LocalAppTracePalette.current,
            onEvent = {},
            onIntent = {},
        )
    }
}

@Preview(name = "MocksContent — Dark", showBackground = true, widthDp = 390, heightDp = 700)
@Composable
private fun MocksContentDarkPreview() {
    val rules = PreviewSampleData.sampleMockRules
    AppTraceTheme(themeMode = AppTraceThemeMode.DARK) {
        MocksContent(
            mockRules = rules,
            groupedRules = rules.groupBy { it.pathPattern }.values.toList(),
            activeCount = rules.count { it.enabled },
            palette = LocalAppTracePalette.current,
            onEvent = {},
            onIntent = {},
        )
    }
}
