package com.apptrace.domain.repository

import com.apptrace.domain.model.TraceEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Repository contract for crashes, ANRs, and custom events. */
interface TraceEventRepository {
    val events: StateFlow<List<TraceEvent>>
    val isLoaded: StateFlow<Boolean> get() = MutableStateFlow(value = true)
    var maxEvents: Int
    fun add(event: TraceEvent)
    fun removeByIds(ids: Set<String>) = Unit
    fun clear()
}
