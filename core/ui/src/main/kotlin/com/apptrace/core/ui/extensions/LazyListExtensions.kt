package com.apptrace.core.ui.extensions

import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.lazy.LazyListState

/**
 * Smoothly scrolls this [LazyListState] so the item at [index] is centered in the viewport
 * when visible, or scrolls it into view otherwise.
 */
suspend fun LazyListState.animateScrollToCenter(index: Int) {
    val info = layoutInfo
    val itemInfo = info.visibleItemsInfo.firstOrNull { it.index == index }
    if (itemInfo != null) {
        val viewportCenter = info.viewportSize.width / 2
        val itemCenter = itemInfo.offset + itemInfo.size / 2
        animateScrollBy(value = (itemCenter - viewportCenter).toFloat())
    } else {
        animateScrollToItem(index = index)
    }
}
