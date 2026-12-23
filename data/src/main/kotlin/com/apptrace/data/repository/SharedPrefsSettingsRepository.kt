package com.apptrace.data.repository

import android.content.Context
import com.apptrace.core.language.AppTraceLanguage
import com.apptrace.domain.model.AppTraceSettings
import com.apptrace.domain.model.AppTraceInterfaceMode
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.BubbleDockPosition
import com.apptrace.domain.model.BubbleSize
import com.apptrace.domain.model.BubbleViewMode
import com.apptrace.domain.model.FloatingMode
import com.apptrace.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * SharedPreferences-backed [SettingsRepository] that persists all AppTrace
 * preferences (floating bubble visibility, confirm before clear, notification,
 * vibration, compact density, theme, language) across app restarts.
 */
class SharedPrefsSettingsRepository(context: Context) : SettingsRepository {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(readSettings())
    override val settings: StateFlow<AppTraceSettings> = _settings.asStateFlow()

    override fun update(transform: (AppTraceSettings) -> AppTraceSettings) {
        _settings.update { current ->
            val next = transform(current)
            saveSettings(next)
            next
        }
    }

    private fun readSettings(): AppTraceSettings {
        val langCode = prefs.getString(KEY_LANGUAGE, AppTraceLanguage.ENGLISH.code)
        val themeName = prefs.getString(KEY_THEME, AppTraceThemeMode.SYSTEM.name)
        val interfaceModeName = prefs.getString(KEY_INTERFACE_MODE, AppTraceInterfaceMode.APPTRACE.name)
        val dockName = prefs.getString(KEY_DOCK, BubbleDockPosition.BOTTOM_RIGHT.name)
        val modeName = prefs.getString(KEY_FLOATING_MODE, FloatingMode.SYSTEM_BUBBLE.name)
        val sizeName = prefs.getString(KEY_BUBBLE_SIZE, BubbleSize.LARGE.name)

        return AppTraceSettings(
            language = AppTraceLanguage.entries.firstOrNull { it.code == langCode } ?: AppTraceLanguage.ENGLISH,
            themeMode = AppTraceThemeMode.entries.firstOrNull { it.name == themeName } ?: AppTraceThemeMode.SYSTEM,
            interfaceMode = AppTraceInterfaceMode.entries.firstOrNull { it.name == interfaceModeName }
                ?: AppTraceInterfaceMode.APPTRACE,
            compactFeedEnabled = prefs.getBoolean(KEY_COMPACT_FEED_ENABLED, false),
            floatingBubbleEnabled = prefs.getBoolean(KEY_BUBBLE_ENABLED, false),
            floatingMode = FloatingMode.entries.firstOrNull { it.name == modeName } ?: FloatingMode.SYSTEM_BUBBLE,
            bubbleSize = BubbleSize.entries.firstOrNull { it.name == sizeName } ?: BubbleSize.LARGE,
            bubbleViewMode = BubbleViewMode.FULL,
            biometricLockEnabled = prefs.getBoolean(KEY_BIOMETRIC_LOCK_ENABLED, false),
            biometricGracePeriodSeconds = prefs.getInt(KEY_BIOMETRIC_GRACE_SECONDS, 120).coerceAtLeast(0),
            anrThresholdMinutes = prefs.getInt(KEY_ANR_THRESHOLD_MINUTES, 1).coerceAtLeast(1),
            logRetentionMinutes = prefs.getInt(KEY_LOG_RETENTION_MINUTES, 1_440).coerceAtLeast(1),
            persistentNotificationEnabled = prefs.getBoolean(KEY_NOTIFICATION_ENABLED, true),
            vibrateOnAlert = prefs.getBoolean(KEY_VIBRATE_ON_ALERT, true),
            confirmBeforeClear = prefs.getBoolean(KEY_CONFIRM_BEFORE_CLEAR, true),
            bubbleDockPosition = BubbleDockPosition.entries.firstOrNull { it.name == dockName }
                ?: BubbleDockPosition.BOTTOM_RIGHT,
        )
    }

    private fun saveSettings(s: AppTraceSettings) {
        prefs.edit()
            .putString(KEY_LANGUAGE, s.language.code)
            .putString(KEY_THEME, s.themeMode.name)
            .putString(KEY_INTERFACE_MODE, s.interfaceMode.name)
            .putBoolean(KEY_COMPACT_FEED_ENABLED, s.compactFeedEnabled)
            .putBoolean(KEY_BUBBLE_ENABLED, s.floatingBubbleEnabled)
            .putString(KEY_FLOATING_MODE, s.floatingMode.name)
            .putString(KEY_BUBBLE_SIZE, s.bubbleSize.name)
            .putString(KEY_BUBBLE_VIEW_MODE, s.bubbleViewMode.name)
            .putBoolean(KEY_BIOMETRIC_LOCK_ENABLED, s.biometricLockEnabled)
            .putInt(KEY_BIOMETRIC_GRACE_SECONDS, s.biometricGracePeriodSeconds)
            .putInt(KEY_ANR_THRESHOLD_MINUTES, s.anrThresholdMinutes)
            .putInt(KEY_LOG_RETENTION_MINUTES, s.logRetentionMinutes)
            .putBoolean(KEY_NOTIFICATION_ENABLED, s.persistentNotificationEnabled)
            .putBoolean(KEY_VIBRATE_ON_ALERT, s.vibrateOnAlert)
            .putBoolean(KEY_CONFIRM_BEFORE_CLEAR, s.confirmBeforeClear)
            .putString(KEY_DOCK, s.bubbleDockPosition.name)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "apptrace_settings"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_INTERFACE_MODE = "interface_mode"
        private const val KEY_COMPACT_FEED_ENABLED = "compact_feed_enabled"
        private const val KEY_BUBBLE_ENABLED = "floating_bubble_enabled"
        private const val KEY_FLOATING_MODE = "floating_mode"
        private const val KEY_BUBBLE_SIZE = "bubble_size"
        private const val KEY_BUBBLE_VIEW_MODE = "bubble_view_mode"
        private const val KEY_BIOMETRIC_LOCK_ENABLED = "biometric_lock_enabled"
        private const val KEY_BIOMETRIC_GRACE_SECONDS = "biometric_grace_seconds"
        private const val KEY_ANR_THRESHOLD_MINUTES = "anr_threshold_minutes"
        private const val KEY_LOG_RETENTION_MINUTES = "log_retention_minutes"
        private const val KEY_NOTIFICATION_ENABLED = "persistent_notification_enabled"
        private const val KEY_VIBRATE_ON_ALERT = "vibrate_on_alert"
        private const val KEY_CONFIRM_BEFORE_CLEAR = "confirm_before_clear"
        private const val KEY_DOCK = "bubble_dock_position"
    }
}
