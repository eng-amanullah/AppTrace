package com.apptrace.domain.usecase

import com.apptrace.domain.repository.NetworkLogRepository
import com.apptrace.domain.repository.TraceEventRepository

/** Abstraction for clearing all captured HTTP logs and trace events. */
interface ClearFeedUseCase {
    operator fun invoke()
}

class ClearFeedUseCaseImpl(
    private val logRepository: NetworkLogRepository,
    private val eventRepository: TraceEventRepository,
) : ClearFeedUseCase {
    override fun invoke() {
        logRepository.clear()
        eventRepository.clear()
    }
}
