package com.apptrace.feature.inspector.ui

import androidx.compose.runtime.compositionLocalOf
import com.apptrace.domain.model.AppTraceSettings

/**
 * Provides live [AppTraceSettings] to Device Studio plugins (e.g. Lifecycle, Compose)
 * without coupling plugin signatures directly to `InspectorStore`.
 */
val LocalAppTraceSettings = compositionLocalOf { AppTraceSettings() }
