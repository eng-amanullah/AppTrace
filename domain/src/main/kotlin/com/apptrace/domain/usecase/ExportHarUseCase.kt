package com.apptrace.domain.usecase

import com.apptrace.domain.export.HarFormatter
import com.apptrace.domain.model.NetworkLog

/** Abstraction for exporting HTTP transactions in HAR 1.2 JSON format. */
interface ExportHarUseCase {
    operator fun invoke(logs: List<NetworkLog>): String
}

class ExportHarUseCaseImpl : ExportHarUseCase {
    override fun invoke(logs: List<NetworkLog>): String =
        HarFormatter.toHar(logs)
}
