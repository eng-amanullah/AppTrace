package com.apptrace.domain.usecase

import com.apptrace.domain.model.AppTraceSettings
import com.apptrace.domain.repository.SettingsRepository

/** Abstraction for updating AppTrace UI and alert settings. */
interface UpdateSettingsUseCase {
    operator fun invoke(transform: (AppTraceSettings) -> AppTraceSettings)
}

class UpdateSettingsUseCaseImpl(
    private val settingsRepository: SettingsRepository,
) : UpdateSettingsUseCase {
    override fun invoke(transform: (AppTraceSettings) -> AppTraceSettings) {
        settingsRepository.update(transform)
    }
}
