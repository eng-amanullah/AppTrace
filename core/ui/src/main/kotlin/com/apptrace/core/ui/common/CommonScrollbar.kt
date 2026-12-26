package com.apptrace.core.ui.common

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowDown
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.model.AppTraceThemeMode
import kotlinx.coroutines.launch

/**
 * Draws a thin vertical scrollbar thumb on the left edge inside a scrollable container
 * that moves proportionally with [state], showing how much content remains.
 */
fun Modifier.verticalLazyScrollbar(
    state: LazyListState,
    color: Color,
    width: Dp = 3.dp,
    startPadding: Dp = 2.dp,
    minThumbHeight: Dp = 28.dp,
    alignEnd: Boolean = false,
): Modifier = composed {
    val targetAlpha = if (state.isScrollInProgress || state.canScrollForward || state.canScrollBackward) {
        0.55f
    } else {
        0f
    }
    val alpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = tween(durationMillis = if (targetAlpha > 0f) 150 else 500),
        label = "scrollbar_alpha",
    )

    drawWithContent {
        drawContent()
        val layoutInfo = state.layoutInfo
        val totalItems = layoutInfo.totalItemsCount
        val visibleItems = layoutInfo.visibleItemsInfo
        if (alpha <= 0.01f || totalItems == 0 || visibleItems.isEmpty()) return@drawWithContent
        if (!state.canScrollForward && !state.canScrollBackward) return@drawWithContent

        val viewportHeight = size.height
        val barWidthPx = width.toPx()
        val startPadPx = startPadding.toPx()
        val minThumbPx = minThumbHeight.toPx()

        var sum = 0
        for (i in visibleItems.indices) {
            sum += visibleItems[i].size
        }
        val avgItemSize = (sum.toFloat() / visibleItems.size).coerceAtLeast(1f)
        val estimatedContentHeight = (avgItemSize * totalItems).coerceAtLeast(viewportHeight)
        val estimatedScrollOffset = (state.firstVisibleItemIndex * avgItemSize + state.firstVisibleItemScrollOffset)
            .coerceIn(0f, (estimatedContentHeight - viewportHeight).coerceAtLeast(0f))

        val maxThumbPx = viewportHeight * 0.85f
        val thumbHeight = ((viewportHeight / estimatedContentHeight) * viewportHeight)
            .coerceIn(minimumValue = minThumbPx.coerceAtMost(maximumValue = maxThumbPx), maximumValue = maxThumbPx)
        val maxScroll = (estimatedContentHeight - viewportHeight).coerceAtLeast(minimumValue = 1f)
        val scrollFraction = (estimatedScrollOffset / maxScroll).coerceIn(minimumValue = 0f, maximumValue = 1f)
        val thumbOffsetY = scrollFraction * (viewportHeight - thumbHeight)

        val xPos = if (alignEnd) size.width - barWidthPx - startPadPx else startPadPx
        drawRoundRect(
            color = color.copy(alpha = alpha),
            topLeft = Offset(x = xPos, y = thumbOffsetY),
            size = Size(width = barWidthPx, height = thumbHeight),
            cornerRadius = CornerRadius(x = barWidthPx / 2f, y = barWidthPx / 2f),
        )
    }
}

/**
 * Draws a thin vertical scrollbar thumb on the right edge inside a `verticalScroll` card
 * that moves proportionally with [state], spanning only the card's own height.
 */
fun Modifier.verticalScrollScrollbar(
    state: ScrollState,
    color: Color,
    width: Dp = 3.dp,
    endPadding: Dp = 3.dp,
    minThumbHeight: Dp = 28.dp,
): Modifier = composed {
    val targetAlpha = if (state.isScrollInProgress || state.maxValue > 0) 0.55f else 0f
    val alpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = tween(durationMillis = if (targetAlpha > 0f) 150 else 500),
        label = "scroll_card_bar_alpha",
    )

    drawWithContent {
        drawContent()
        if (alpha <= 0.01f || state.maxValue <= 0) return@drawWithContent
        val viewportHeight = size.height
        val totalHeight = viewportHeight + state.maxValue
        val barWidthPx = width.toPx()
        val endPadPx = endPadding.toPx()
        val minThumbPx = minThumbHeight.toPx()

        val maxThumbPx = viewportHeight * 0.85f
        val thumbHeight = ((viewportHeight / totalHeight) * viewportHeight)
            .coerceIn(minThumbPx.coerceAtMost(maxThumbPx), maxThumbPx)
        val scrollFraction = (state.value.toFloat() / state.maxValue.toFloat()).coerceIn(0f, 1f)
        val thumbOffsetY = scrollFraction * (viewportHeight - thumbHeight)

        drawRoundRect(
            color = color.copy(alpha = alpha),
            topLeft = Offset(x = size.width - barWidthPx - endPadPx, y = thumbOffsetY),
            size = Size(width = barWidthPx, height = thumbHeight),
            cornerRadius = CornerRadius(x = barWidthPx / 2f, y = barWidthPx / 2f),
        )
    }
}

/**
 * Compact dual Jump-to-Top / Jump-to-Bottom pill control.
 * - Top button is enabled only when [LazyListState.canScrollBackward] is true.
 * - Bottom button is enabled only when [LazyListState.canScrollForward] is true.
 * - In between, both buttons are enabled.
 * - Hidden when the list is not scrollable.
 */
@Composable
fun CommonScrollJumpControls(
    listState: LazyListState,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val canScrollUp by remember(key1 = listState) {
        derivedStateOf { listState.canScrollBackward }
    }
    val canScrollDown by remember(key1 = listState) {
        derivedStateOf { listState.canScrollForward }
    }
    if (!canScrollUp && !canScrollDown) return

    Surface(
        shape = RoundedCornerShape(size = 20.dp),
        color = palette.primary,
        shadowElevation = 4.dp,
        border = BorderStroke(
            width = 1.dp,
            color = palette.onPrimary.copy(alpha = 0.16f),
        ),
        modifier = modifier,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(width = 36.dp, height = 34.dp)
                    .clickable(enabled = canScrollUp) {
                        scope.launch {
                            listState.scrollToItem(index = 0)
                        }
                    },
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardDoubleArrowUp,
                    contentDescription = stringResource(id = R.string.apptrace_studio_logcat_jump_top),
                    tint = palette.onPrimary.copy(alpha = if (canScrollUp) 1f else 0.32f),
                    modifier = Modifier.size(size = 18.dp),
                )
            }
            HorizontalDivider(
                thickness = 1.dp,
                color = palette.onPrimary.copy(alpha = 0.22f),
                modifier = Modifier.width(width = 22.dp),
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(width = 36.dp, height = 34.dp)
                    .clickable(enabled = canScrollDown) {
                        scope.launch {
                            val lastIdx = (listState.layoutInfo.totalItemsCount - 1)
                                .coerceAtLeast(minimumValue = 0)
                            listState.scrollToItem(index = lastIdx)
                        }
                    },
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardDoubleArrowDown,
                    contentDescription = stringResource(id = R.string.apptrace_studio_logcat_jump_bottom),
                    tint = palette.onPrimary.copy(alpha = if (canScrollDown) 1f else 0.32f),
                    modifier = Modifier.size(size = 18.dp),
                )
            }
        }
    }
}

/**
 * Overload of [CommonScrollJumpControls] for `verticalScroll` containers backed by [ScrollState].
 */
@Composable
fun CommonScrollJumpControls(
    scrollState: ScrollState,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val canScrollUp by remember(key1 = scrollState) {
        derivedStateOf { scrollState.value > 0 }
    }
    val canScrollDown by remember(key1 = scrollState) {
        derivedStateOf { scrollState.value < scrollState.maxValue }
    }
    if (scrollState.maxValue <= 0) return

    Surface(
        shape = RoundedCornerShape(size = 20.dp),
        color = palette.primary,
        shadowElevation = 4.dp,
        border = BorderStroke(
            width = 1.dp,
            color = palette.onPrimary.copy(alpha = 0.16f),
        ),
        modifier = modifier,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(width = 36.dp, height = 34.dp)
                    .clickable(enabled = canScrollUp) {
                        scope.launch {
                            scrollState.scrollTo(value = 0)
                        }
                    },
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardDoubleArrowUp,
                    contentDescription = stringResource(id = R.string.apptrace_studio_logcat_jump_top),
                    tint = palette.onPrimary.copy(alpha = if (canScrollUp) 1f else 0.32f),
                    modifier = Modifier.size(size = 18.dp),
                )
            }
            HorizontalDivider(
                thickness = 1.dp,
                color = palette.onPrimary.copy(alpha = 0.22f),
                modifier = Modifier.width(width = 22.dp),
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(width = 36.dp, height = 34.dp)
                    .clickable(enabled = canScrollDown) {
                        scope.launch {
                            scrollState.scrollTo(value = scrollState.maxValue)
                        }
                    },
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardDoubleArrowDown,
                    contentDescription = stringResource(id = R.string.apptrace_studio_logcat_jump_bottom),
                    tint = palette.onPrimary.copy(alpha = if (canScrollDown) 1f else 0.32f),
                    modifier = Modifier.size(size = 18.dp),
                )
            }
        }
    }
}

/**
 * Wraps any scrollable `LazyColumn` / `LazyList` content with a right-edge scrollbar
 * and a dual Jump-to-Top / Jump-to-Bottom pill control when the list is scrollable.
 */
@Composable
fun CommonScrollJumpBox(
    listState: LazyListState,
    palette: AppTracePalette,
    modifier: Modifier = Modifier,
    fabPadding: Dp = 12.dp,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .verticalLazyScrollbar(
                state = listState,
                color = palette.primary,
                alignEnd = true,
            ),
    ) {
        content()
        CommonScrollJumpControls(
            listState = listState,
            palette = palette,
            modifier = Modifier
                .align(alignment = Alignment.CenterEnd)
                .padding(end = fabPadding),
        )
    }
}

@Preview(name = "CommonScrollJumpBox — Light", showBackground = true, widthDp = 360, heightDp = 240)
@Composable
private fun CommonScrollJumpBoxLightPreview() {
    AppTraceTheme(themeMode = AppTraceThemeMode.LIGHT) {
        CommonScrollJumpBox(
            listState = androidx.compose.foundation.lazy.rememberLazyListState(),
            palette = LocalAppTracePalette.current,
        ) {
            androidx.compose.foundation.lazy.LazyColumn {
                items(count = 20) { idx ->
                    androidx.compose.material3.Text(
                        text = "Row #$idx",
                        modifier = Modifier.padding(all = 12.dp),
                    )
                }
            }
        }
    }
}
