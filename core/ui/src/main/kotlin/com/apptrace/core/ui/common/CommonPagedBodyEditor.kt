package com.apptrace.core.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apptrace.core.format.AppTraceFormat
import com.apptrace.core.ui.components.CommonJsonShimmer
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.abs

private const val LARGE_BODY_THRESHOLD = 50_000
private const val BODY_CHUNK_STEP = 40_000
private const val VIRTUAL_CHUNK_CHARS = 1_000

/**
 * Crash-free editable body card that handles small and multi-MB payloads safely:
 * - Small payloads (`<= 50 KB`): single native `BasicTextField` (instant edit & cursor).
 * - Large payloads (`> 50 KB`, on prefill or paste): **virtualized `LazyColumn`** of ~1 KB
 *   chunks so `StaticLayout` never crashes or stalls on multi-MB strings. Shows delayed shimmer
 *   on initial load, progressively fetches chunks with a live progress bar while locked, and
 *   allows tapping any chunk to edit it inline once loaded.
 */
@Composable
fun CommonPagedBodyEditor(
    value: String,
    onValueChange: (value: String) -> Unit,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
) {
    val totalLength = value.length
    val isLarge = totalLength > LARGE_BODY_THRESHOLD
    var visibleChars by remember {
        mutableIntStateOf(value = if (isLarge) BODY_CHUNK_STEP else Int.MAX_VALUE)
    }
    var lastObservedLargeLen by remember {
        mutableIntStateOf(value = if (isLarge) totalLength else 0)
    }
    var editingChunkIndex by remember { mutableIntStateOf(value = -1) }

    LaunchedEffect(key1 = totalLength) {
        if (totalLength > LARGE_BODY_THRESHOLD && abs(n = totalLength - lastObservedLargeLen) > 1_000) {
            lastObservedLargeLen = totalLength
            visibleChars = BODY_CHUNK_STEP
            editingChunkIndex = -1
        } else if (totalLength <= LARGE_BODY_THRESHOLD) {
            lastObservedLargeLen = 0
            visibleChars = Int.MAX_VALUE
            editingChunkIndex = -1
        }
    }
    val isFetching = isLarge && visibleChars < totalLength

    LaunchedEffect(key1 = lastObservedLargeLen, key2 = visibleChars) {
        if (!isLarge || visibleChars >= totalLength) return@LaunchedEffect
        delay(timeMillis = 120L)
        visibleChars = (visibleChars + BODY_CHUNK_STEP).coerceAtMost(maximumValue = totalLength)
    }

    Surface(
        shape = RoundedCornerShape(size = 8.dp),
        color = palette.surfaceContainerLow,
        border = BorderStroke(width = 1.dp, color = palette.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (!isLarge) {
                val scrollState = rememberScrollState()
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    textStyle = TextStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = palette.onSurface,
                    ),
                    cursorBrush = SolidColor(value = palette.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(weight = 1f)
                        .verticalScroll(state = scrollState)
                        .padding(all = 12.dp),
                )
            } else {
                val fullText = value
                val chunkList by produceState<List<Pair<Int, String>>>(
                    initialValue = emptyList(),
                    key1 = lastObservedLargeLen,
                    key2 = visibleChars,
                    key3 = editingChunkIndex,
                ) {
                    val end = visibleChars.coerceAtMost(maximumValue = totalLength)
                    this.value = withContext(context = Dispatchers.Default) {
                        val out = ArrayList<Pair<Int, String>>((end / VIRTUAL_CHUNK_CHARS) + 1)
                        var offset = 0
                        while (offset < end) {
                            val nextEnd = (offset + VIRTUAL_CHUNK_CHARS).coerceAtMost(maximumValue = end)
                            out.add(offset to fullText.substring(startIndex = offset, endIndex = nextEnd))
                            offset = nextEnd
                        }
                        out
                    }
                }
                val listState = rememberLazyListState()
                if (chunkList.isEmpty()) {
                    CommonJsonShimmer(
                        palette = palette,
                        modifier = Modifier
                            .weight(weight = 1f)
                            .padding(all = 12.dp),
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(weight = 1f)
                            .verticalLazyScrollbar(
                                state = listState,
                                color = palette.primary,
                                alignEnd = true,
                            )
                            .padding(all = 12.dp),
                    ) {
                        itemsIndexed(
                            items = chunkList,
                            key = { idx, pair -> "${idx}_${pair.first}" },
                        ) { idx, (startOffset, chunkText) ->
                            val isEditingThis = !isFetching && editingChunkIndex == idx
                            if (isEditingThis) {
                                BasicTextField(
                                    value = chunkText,
                                    onValueChange = { updatedChunk ->
                                        val endOffset = (startOffset + chunkText.length)
                                            .coerceAtMost(maximumValue = value.length)
                                        val replaced = buildString(
                                            capacity = value.length - chunkText.length + updatedChunk.length,
                                        ) {
                                            append(value, 0, startOffset)
                                            append(updatedChunk)
                                            if (endOffset < value.length) {
                                                append(value, endOffset, value.length)
                                            }
                                        }
                                        onValueChange(replaced)
                                    },
                                    textStyle = TextStyle(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 12.sp,
                                        lineHeight = 18.sp,
                                        color = palette.onSurface,
                                    ),
                                    cursorBrush = SolidColor(value = palette.primary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(color = palette.surface)
                                        .padding(vertical = 2.dp),
                                )
                            } else {
                                Text(
                                    text = chunkText,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp,
                                    color = if (isFetching) palette.onSurfaceVariant else palette.onSurface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = !isFetching) {
                                            editingChunkIndex = idx
                                        },
                                )
                            }
                        }
                        if (isFetching) {
                            item(key = "paged_body_shimmer") {
                                CommonJsonShimmer(
                                    palette = palette,
                                    lineCount = 4,
                                    modifier = Modifier.padding(top = 6.dp),
                                )
                            }
                        }
                    }
                }
            }
            if (isFetching) {
                val shown = visibleChars.coerceAtMost(maximumValue = totalLength)
                val progress = (shown.toFloat() / totalLength.toFloat()).coerceIn(0f, 1f)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(color = palette.surface),
                ) {
                    LinearProgressIndicator(
                        progress = { progress },
                        color = palette.primary,
                        trackColor = palette.outlineVariant.copy(alpha = 0.35f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(height = 2.dp),
                    )
                    Text(
                        text = "Fetching… (${AppTraceFormat.bytes(size = shown.toLong())} / ${AppTraceFormat.bytes(size = totalLength.toLong())})",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

@Preview(name = "CommonPagedBodyEditor — Light", showBackground = true, widthDp = 360, heightDp = 180)
@Composable
private fun CommonPagedBodyEditorLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        CommonPagedBodyEditor(
            value = """{"status":true,"message":"Preview body"}""",
            onValueChange = {},
            palette = LocalAppTracePalette.current,
            modifier = Modifier.height(height = 140.dp),
        )
    }
}
