package com.apptrace.feature.detail.network.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.common.CommonScrollJumpControls
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

/**
 * Interactive JSON tree viewer section with optional full-height scroll jump controls.
 */
@Composable
internal fun MinimalTreeBodyViewer(
    element: JsonElement,
    collapsedNodes: SnapshotStateMap<String, Boolean>,
    searchQuery: String,
    palette: AppTracePalette,
    fillAvailableHeight: Boolean,
    activeMatchIndex: Int,
    matchNavNonce: Int,
    loadMoreTrigger: Int,
    expandAllTrigger: Int,
    autoPaginate: Boolean,
    onPaginationChange: ((shown: Int, total: Int) -> Unit)?,
    onMatchCountChange: ((Int?) -> Unit)?,
    onCopyNode: (text: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val treeListState = rememberLazyListState()
    Column(
        verticalArrangement = Arrangement.spacedBy(space = 6.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = if (fillAvailableHeight) {
                Modifier
                    .fillMaxWidth()
                    .weight(weight = 1f)
            } else {
                Modifier.fillMaxWidth()
            },
        ) {
            JsonTreeLazyList(
                element = element,
                collapsedNodes = collapsedNodes,
                searchQuery = searchQuery,
                palette = palette,
                useMaxHeightCap = !fillAvailableHeight,
                listState = treeListState,
                activeMatchIndex = activeMatchIndex,
                matchNavNonce = matchNavNonce,
                loadMoreTrigger = loadMoreTrigger,
                expandAllTrigger = expandAllTrigger,
                autoPaginate = autoPaginate,
                onPaginationChange = onPaginationChange,
                modifier = Modifier.fillMaxSize(),
                onMatchCountChange = { count -> onMatchCountChange?.invoke(count) },
                onCopyNode = onCopyNode,
            )
            if (fillAvailableHeight) {
                CommonScrollJumpControls(
                    listState = treeListState,
                    palette = palette,
                    modifier = Modifier
                        .align(alignment = Alignment.CenterEnd)
                        .padding(end = 10.dp),
                )
            }
        }
    }
}

@Preview(name = "MinimalTreeBodyViewer — Light", showBackground = true, widthDp = 390, heightDp = 260)
@Composable
private fun MinimalTreeBodyViewerLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        val sample = remember {
            Json.parseToJsonElement(
                string = """{"status":true,"count":2,"items":[{"id":"A-1","name":"Alpha"},{"id":"B-2","name":"Beta"}]}""",
            )
        }
        MinimalTreeBodyViewer(
            element = sample,
            collapsedNodes = remember { mutableStateMapOf() },
            searchQuery = "",
            palette = LocalAppTracePalette.current,
            fillAvailableHeight = true,
            activeMatchIndex = 0,
            matchNavNonce = 0,
            loadMoreTrigger = 0,
            expandAllTrigger = 0,
            autoPaginate = false,
            onPaginationChange = null,
            onMatchCountChange = null,
            onCopyNode = {},
            modifier = Modifier.height(height = 240.dp),
        )
    }
}
