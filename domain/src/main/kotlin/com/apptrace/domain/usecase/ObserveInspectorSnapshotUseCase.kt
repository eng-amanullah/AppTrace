package com.apptrace.domain.usecase

import com.apptrace.domain.model.AppTraceSettings
import com.apptrace.domain.model.DbTable
import com.apptrace.domain.model.MockRule
import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.model.TraceEvent
import com.apptrace.domain.repository.LocalDbRepository
import com.apptrace.domain.repository.MockRuleRepository
import com.apptrace.domain.repository.NetworkLogRepository
import com.apptrace.domain.repository.SettingsRepository
import com.apptrace.domain.repository.TraceEventRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** Combined immutable snapshot of all inspector data streams. */
data class InspectorSnapshot(
    val logs: List<NetworkLog>,
    val events: List<TraceEvent>,
    val rules: List<MockRule>,
    val tables: List<DbTable>,
    val settings: AppTraceSettings,
)

/** Abstraction for observing the live unified inspector snapshot. */
interface ObserveInspectorSnapshotUseCase {
    operator fun invoke(): Flow<InspectorSnapshot>
}

class ObserveInspectorSnapshotUseCaseImpl(
    private val logRepository: NetworkLogRepository,
    private val eventRepository: TraceEventRepository,
    private val mockRuleRepository: MockRuleRepository,
    private val localDbRepository: LocalDbRepository,
    private val settingsRepository: SettingsRepository,
) : ObserveInspectorSnapshotUseCase {
    override fun invoke(): Flow<InspectorSnapshot> = combine(
        logRepository.logs,
        eventRepository.events,
        mockRuleRepository.rules,
        localDbRepository.tables,
        settingsRepository.settings,
    ) { logs, events, rules, tables, settings ->
        InspectorSnapshot(
            logs = logs,
            events = events,
            rules = rules,
            tables = tables,
            settings = settings,
        )
    }
}
