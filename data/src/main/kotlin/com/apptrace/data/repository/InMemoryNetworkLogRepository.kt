package com.apptrace.data.repository

import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.repository.NetworkLogRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Thread-safe newest-first ring buffer implementation of [NetworkLogRepository]. */
class InMemoryNetworkLogRepository(override var maxLogs: Int = 500) : NetworkLogRepository {
    private val _logs = MutableStateFlow<List<NetworkLog>>(emptyList())
    override val logs: StateFlow<List<NetworkLog>> = _logs.asStateFlow()

    override fun add(log: NetworkLog) {
        _logs.update { current ->
            (listOf(log) + current).take(maxLogs.coerceAtLeast(1))
        }
    }

    override fun clear() {
        _logs.value = emptyList()
    }
}
