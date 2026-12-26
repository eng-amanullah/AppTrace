package com.apptrace.feature.detail.network.composable

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.ui.common.CommonScrollJumpControls
import com.apptrace.core.ui.common.verticalLazyScrollbar
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Chunked, scrollable raw text viewer for non-JSON Request / Response bodies
 * with search highlighting, pagination reporting, and scroll jump controls.
 */
@Composable
internal fun MinimalRawBodyViewer(
    rawBodyLength: Int,
    displayText: String,
    searchQuery: String,
    rawVisibleCharCount: Int,
    activeMatchIndex: Int,
    matchNavNonce: Int,
    fillAvailableHeight: Boolean,
    palette: AppTracePalette,
    onRawPaginationChange: ((shown: Int, total: Int) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val isPaginated = displayText.length > rawVisibleCharCount
    LaunchedEffect(
        key1 = displayText.length,
        key2 = rawVisibleCharCount,
        key3 = isPaginated,
    ) {
        if (isPaginated && displayText.isNotEmpty()) {
            val actualShown =
                ((rawVisibleCharCount.toDouble() / displayText.length) * rawBodyLength)
                    .toInt()
                    .coerceIn(minimumValue = 0, maximumValue = rawBodyLength)
            onRawPaginationChange?.invoke(actualShown, rawBodyLength)
        } else {
            onRawPaginationChange?.invoke(0, 0)
        }
    }
    val visibleText = remember(
        key1 = displayText.length,
        key2 = rawVisibleCharCount,
        key3 = isPaginated,
    ) {
        if (isPaginated) {
            displayText.substring(startIndex = 0, endIndex = rawVisibleCharCount)
        } else {
            displayText
        }
    }
    val rawChunks by produceState(
        initialValue = emptyList<Pair<Int, String>>(),
        key1 = visibleText,
    ) {
        value = if (visibleText.length <= 600) {
            listOf(0 to visibleText)
        } else {
            withContext(context = Dispatchers.Default) {
                val out = ArrayList<Pair<Int, String>>(visibleText.length / 450 + 1)
                var start = 0
                val len = visibleText.length
                while (start < len) {
                    val targetEnd = (start + 450).coerceAtMost(maximumValue = len)
                    val end = if (targetEnd < len) {
                        val nl = visibleText.indexOf(char = '\n', startIndex = targetEnd)
                        if (nl in targetEnd..(targetEnd + 160)) nl + 1 else targetEnd
                    } else {
                        len
                    }
                    out.add(
                        start to visibleText.substring(
                            startIndex = start,
                            endIndex = end,
                        ),
                    )
                    start = end
                }
                out
            }
        }
    }
    val rawListState = rememberLazyListState()
    val matchOffsets by produceState(
        initialValue = IntArray(0),
        key1 = visibleText,
        key2 = searchQuery,
    ) {
        if (searchQuery.isBlank()) {
            value = IntArray(0)
            return@produceState
        }
        value = if (visibleText.length <= 24_000) {
            findAllMatchOffsets(text = visibleText, query = searchQuery)
        } else {
            withContext(context = Dispatchers.Default) {
                findAllMatchOffsets(text = visibleText, query = searchQuery)
            }
        }
    }
    val activeGlobalOffset = remember(key1 = matchOffsets, key2 = activeMatchIndex) {
        if (matchOffsets.isNotEmpty() && activeMatchIndex in matchOffsets.indices) {
            matchOffsets[activeMatchIndex]
        } else {
            -1
        }
    }
    LaunchedEffect(
        matchNavNonce,
        activeGlobalOffset,
        rawChunks,
        searchQuery,
    ) {
        if (searchQuery.isBlank() || activeGlobalOffset < 0 || rawChunks.isEmpty()) {
            return@LaunchedEffect
        }
        var lo = 0
        var hi = rawChunks.lastIndex
        var chunkIdx = -1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            val (start, text) = rawChunks[mid]
            when {
                activeGlobalOffset < start -> hi = mid - 1
                activeGlobalOffset >= start + text.length -> lo = mid + 1
                else -> {
                    chunkIdx = mid
                    break
                }
            }
        }
        if (chunkIdx in rawChunks.indices) {
            rawListState.scrollToItem(index = chunkIdx)
        }
    }

    Surface(
        shape = RoundedCornerShape(size = 8.dp),
        color = palette.surfaceContainerLow,
        modifier = if (fillAvailableHeight) {
            modifier.fillMaxWidth()
        } else {
            modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
        },
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = rawListState,
                contentPadding = PaddingValues(all = 12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .verticalLazyScrollbar(
                        state = rawListState,
                        color = palette.primary,
                        alignEnd = true,
                    ),
            ) {
                itemsIndexed(
                    items = rawChunks,
                    key = { index, _ -> index },
                ) { _, (chunkStart, chunk) ->
                    val localActiveOffset = if (
                        activeGlobalOffset >= chunkStart &&
                        activeGlobalOffset < chunkStart + chunk.length
                    ) {
                        activeGlobalOffset - chunkStart
                    } else {
                        -1
                    }
                    val annotatedChunk = remember(
                        chunk,
                        searchQuery,
                        palette,
                        localActiveOffset,
                    ) {
                        highlightSearch(
                            text = chunk,
                            query = searchQuery,
                            palette = palette,
                            activeCharOffset = localActiveOffset,
                        )
                    }
                    Text(
                        text = annotatedChunk,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = palette.onSurface,
                    )
                }
            }
            if (fillAvailableHeight) {
                CommonScrollJumpControls(
                    listState = rawListState,
                    palette = palette,
                    modifier = Modifier
                        .align(alignment = Alignment.CenterEnd)
                        .padding(end = 10.dp),
                )
            }
        }
    }
}

@Preview(name = "MinimalRawBodyViewer — Light", showBackground = true, widthDp = 390, heightDp = 180)
@Composable
private fun MinimalRawBodyViewerLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        val sample = "<response><status>ok</status><message>Plain XML body preview</message></response>"
        MinimalRawBodyViewer(
            rawBodyLength = sample.length,
            displayText = sample,
            searchQuery = "status",
            rawVisibleCharCount = 6_000,
            activeMatchIndex = 0,
            matchNavNonce = 0,
            fillAvailableHeight = true,
            palette = LocalAppTracePalette.current,
            onRawPaginationChange = null,
            modifier = Modifier
                .padding(all = 16.dp)
                .height(height = 140.dp),
        )
    }
}
