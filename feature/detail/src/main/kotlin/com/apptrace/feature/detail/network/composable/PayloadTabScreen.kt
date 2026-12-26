package com.apptrace.feature.detail.network.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.common.CommonScrollJumpControls
import com.apptrace.core.ui.common.verticalScrollScrollbar
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.feature.inspector.mvi.InspectorIntent

/**
 * Full-height Request / Response tab layout so the JSON card stretches down to the bottom bar
 * with `16.dp` bottom padding and only the JSON content scrolls inside the card.
 * When there is no body or headers are expanded, the entire tab scrolls cleanly with
 * outer [CommonScrollJumpControls].
 */
@Composable
fun PayloadTabScreen(
    label: String,
    headers: Map<String, String>,
    body: String?,
    error: String?,
    searchQuery: String,
    palette: AppTracePalette,
    onIntent: (intent: InspectorIntent) -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToTab: ((tabIndex: Int) -> Unit)? = null,
    rawVisibleCharCount: Int = 6_000,
    onRawPaginationChange: ((shown: Int, total: Int) -> Unit)? = null,
    activeMatchIndex: Int = 0,
    matchNavNonce: Int = 0,
    onLoadingChange: ((isLoading: Boolean) -> Unit)? = null,
    onTreeMatchCountChange: ((count: Int?) -> Unit)? = null,
    onTreePaginationChange: ((shown: Int, total: Int) -> Unit)? = null,
    treeLoadMoreTrigger: Int = 0,
    treeExpandAllTrigger: Int = 0,
    autoPaginate: Boolean = false,
    onViewModeChange: ((isTree: Boolean) -> Unit)? = null,
    isHydratingBody: Boolean = false,
) {
    val hasBody = !body.isNullOrBlank() || isHydratingBody
    var headersExpanded by remember(key1 = label, key2 = hasBody) {
        mutableStateOf(value = !hasBody)
    }
    val useOuterScroll = !hasBody || headersExpanded
    val outerScrollState = rememberScrollState()

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            verticalArrangement = Arrangement.spacedBy(space = 12.dp),
            modifier = Modifier
                .fillMaxSize()
                .then(
                    other = if (useOuterScroll) {
                        Modifier
                            .verticalScrollScrollbar(
                                state = outerScrollState,
                                color = palette.primary,
                            )
                            .verticalScroll(state = outerScrollState)
                    } else {
                        Modifier
                    },
                )
                .padding(top = 8.dp),
        ) {
            if (!error.isNullOrBlank()) {
                PayloadErrorBanner(
                    error = error,
                    palette = palette,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            MinimalHeadersSection(
                label = label,
                headers = headers,
                searchQuery = searchQuery,
                collapsible = true,
                defaultExpanded = !hasBody,
                expandedOverride = headersExpanded,
                onToggleExpanded = { headersExpanded = !headersExpanded },
                maxExpandedHeight = null,
                palette = palette,
                onCopySingle = { k, v ->
                    onIntent(InspectorIntent.CopyText(label = k, text = v))
                },
            )
            MinimalBodySection(
                label = label,
                rawBody = body,
                searchQuery = searchQuery,
                palette = palette,
                onCopy = { text ->
                    onIntent(InspectorIntent.CopyText(label = "$label Body", text = text))
                },
                onNavigateToTab = onNavigateToTab,
                rawVisibleCharCount = rawVisibleCharCount,
                onRawPaginationChange = onRawPaginationChange,
                activeMatchIndex = activeMatchIndex,
                matchNavNonce = matchNavNonce,
                onLoadingChange = onLoadingChange,
                onTreeMatchCountChange = onTreeMatchCountChange,
                onTreePaginationChange = onTreePaginationChange,
                treeLoadMoreTrigger = treeLoadMoreTrigger,
                treeExpandAllTrigger = treeExpandAllTrigger,
                autoPaginate = autoPaginate,
                onViewModeChange = onViewModeChange,
                isHydratingBody = isHydratingBody,
                fillAvailableHeight = !useOuterScroll,
                modifier = if (!useOuterScroll) {
                    Modifier.weight(weight = 1f)
                } else {
                    Modifier.fillMaxWidth()
                },
            )
        }
        if (useOuterScroll) {
            CommonScrollJumpControls(
                scrollState = outerScrollState,
                palette = palette,
                modifier = Modifier
                    .align(alignment = Alignment.CenterEnd)
                    .padding(end = 10.dp),
            )
        }
    }
}

@Preview(name = "PayloadTabScreen — Light", showBackground = true, widthDp = 390, heightDp = 520)
@Composable
private fun PayloadTabScreenLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        PayloadTabScreen(
            label = "Response",
            headers = mapOf("Content-Type" to "application/json; charset=UTF-8"),
            body = """{"status":true,"items":[1,2,3]}""",
            error = null,
            searchQuery = "",
            palette = LocalAppTracePalette.current,
            onIntent = {},
            onNavigateToTab = {},
        )
    }
}
