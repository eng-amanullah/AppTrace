package com.apptrace.data.repository

import com.apptrace.domain.model.TraceEvent
import com.apptrace.domain.repository.TraceEventRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Thread-safe newest-first ring buffer implementation of [TraceEventRepository]. */
class InMemoryTraceEventRepository(override var maxEvents: Int = 500) : TraceEventRepository {
    private val _events = MutableStateFlow<List<TraceEvent>>(emptyList())
    override val events: StateFlow<List<TraceEvent>> = _events.asStateFlow()

    override fun add(event: TraceEvent) {
        _events.update { current ->
            (listOf(event) + current).take(maxEvents.coerceAtLeast(1))
        }
    }

    override fun clear() {
        _events.value = emptyList()
    }
}
