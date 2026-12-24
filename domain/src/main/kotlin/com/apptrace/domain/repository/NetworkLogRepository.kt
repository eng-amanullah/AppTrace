package com.apptrace.domain.repository

import com.apptrace.domain.model.NetworkLog
import kotlinx.coroutines.flow.StateFlow

/** Repository contract for captured HTTP transactions. */
interface NetworkLogRepository {
    val logs: StateFlow<List<NetworkLog>>
    var maxLogs: Int
    fun add(log: NetworkLog)
    fun removeByIds(ids: Set<String>) = Unit
    fun clear()
}
