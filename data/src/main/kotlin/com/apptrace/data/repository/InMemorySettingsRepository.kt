package com.apptrace.data.repository

import com.apptrace.domain.model.AppTraceSettings
import com.apptrace.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Thread-safe in-memory implementation of [SettingsRepository]. */
class InMemorySettingsRepository(
    initial: AppTraceSettings = AppTraceSettings(),
) : SettingsRepository {
    private val _settings = MutableStateFlow(value = initial)
    override val settings: StateFlow<AppTraceSettings> = _settings.asStateFlow()

    override fun update(transform: (AppTraceSettings) -> AppTraceSettings) {
        _settings.update(function = transform)
    }
}
