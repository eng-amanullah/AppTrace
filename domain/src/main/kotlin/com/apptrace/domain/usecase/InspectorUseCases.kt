package com.apptrace.domain.usecase

import com.apptrace.domain.repository.LocalDbRepository
import com.apptrace.domain.repository.MockRuleRepository
import com.apptrace.domain.repository.NetworkLogRepository
import com.apptrace.domain.repository.SettingsRepository
import com.apptrace.domain.repository.TraceEventRepository

/**
 * Aggregates inspector-related domain operations behind interfaces so composition roots
 * can inject or replace behavior without wiring each use case independently.
 */
data class InspectorUseCases(
    val observeSnapshot: ObserveInspectorSnapshotUseCase,
    val clearFeed: ClearFeedUseCase,
    val saveMockRule: SaveMockRuleUseCase,
    val toggleMockRule: ToggleMockRuleUseCase,
    val removeMockRule: RemoveMockRuleUseCase,
    val clearDbTable: ClearDbTableUseCase,
    val updateSettings: UpdateSettingsUseCase,
)

fun createInspectorUseCases(
    logRepository: NetworkLogRepository,
    eventRepository: TraceEventRepository,
    mockRuleRepository: MockRuleRepository,
    localDbRepository: LocalDbRepository,
    settingsRepository: SettingsRepository,
): InspectorUseCases = InspectorUseCases(
    observeSnapshot = ObserveInspectorSnapshotUseCaseImpl(
        logRepository = logRepository,
        eventRepository = eventRepository,
        mockRuleRepository = mockRuleRepository,
        localDbRepository = localDbRepository,
        settingsRepository = settingsRepository,
    ),
    clearFeed = ClearFeedUseCaseImpl(
        logRepository = logRepository,
        eventRepository = eventRepository,
    ),
    saveMockRule = SaveMockRuleUseCaseImpl(mockRuleRepository = mockRuleRepository),
    toggleMockRule = ToggleMockRuleUseCaseImpl(mockRuleRepository = mockRuleRepository),
    removeMockRule = RemoveMockRuleUseCaseImpl(mockRuleRepository = mockRuleRepository),
    clearDbTable = ClearDbTableUseCaseImpl(localDbRepository = localDbRepository),
    updateSettings = UpdateSettingsUseCaseImpl(settingsRepository = settingsRepository),
)
