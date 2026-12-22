package com.apptrace.domain.repository

import com.apptrace.domain.model.AppTraceSettings
import kotlinx.coroutines.flow.StateFlow

/** Repository contract for Inspector Hub UI settings. */
interface SettingsRepository {
    val settings: StateFlow<AppTraceSettings>
    fun update(transform: (AppTraceSettings) -> AppTraceSettings)
}
