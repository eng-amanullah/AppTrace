package com.apptrace.domain.usecase

import com.apptrace.domain.export.HarFormatter
import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.model.TraceEvent

/** Abstraction for generating a human-readable QA bug report summary. */
interface ExportQaSummaryUseCase {
    operator fun invoke(logs: List<NetworkLog>, events: List<TraceEvent>): String
}

class ExportQaSummaryUseCaseImpl : ExportQaSummaryUseCase {
    override fun invoke(logs: List<NetworkLog>, events: List<TraceEvent>): String =
        HarFormatter.toQaSummary(logs, events)
}
