package com.apptrace.feature.feed.ui

import androidx.lifecycle.ViewModel
import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.common.extensions.equalsIgnoreCase
import com.apptrace.feature.feed.contract.FeedEvent
import com.apptrace.feature.feed.contract.FeedState
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.mvi.InspectorState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * ViewModel holding pagination and action/filtering logic for [com.apptrace.feature.feed.FeedTab].
 */
class FeedViewModel(
    private val pageSize: Int = DEFAULT_PAGE_SIZE,
) : ViewModel() {
    private val _state = MutableStateFlow(value = FeedState())
    val state: StateFlow<FeedState> = _state.asStateFlow()

    fun onEvent(event: FeedEvent) {
        when (event) {
            is FeedEvent.LoadMore -> loadMore(
                pageIndex = event.pageIndex,
                totalCount = event.totalCount,
            )

            is FeedEvent.ResetPagination -> resetPagination(
                pageIndex = event.pageIndex,
            )

            is FeedEvent.OpenNetwork -> event.onIntent(
                InspectorIntent.OpenNetworkDetail(log = event.log),
            )

            is FeedEvent.OpenEvent -> event.onIntent(
                InspectorIntent.OpenEventDetail(event = event.event),
            )
        }
    }

    fun methodCount(
        state: InspectorState,
        method: String,
    ): Int =
        if (method == "ALL") state.logs.size
        else state.logs.count { it.method.equalsIgnoreCase(other = method) }

    fun loadMore(
        pageIndex: Int,
        totalCount: Int,
    ) {
        _state.update { current ->
            val currentVisible = current.pageVisibleCounts[pageIndex] ?: pageSize
            val next = (currentVisible + pageSize).coerceAtMost(maximumValue = totalCount)
            current.copy(pageVisibleCounts = current.pageVisibleCounts + (pageIndex to next))
        }
    }

    fun resetPagination(pageIndex: Int) {
        _state.update { current ->
            if (current.pageVisibleCounts[pageIndex] == pageSize) current
            else current.copy(pageVisibleCounts = current.pageVisibleCounts + (pageIndex to pageSize))
        }
    }

    companion object {
        const val DEFAULT_PAGE_SIZE = AppTraceConstants.DEFAULT_PAGE_SIZE
    }
}
