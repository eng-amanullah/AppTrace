package com.apptrace.data.repository

import android.content.Context
import com.apptrace.core.language.AppTraceLanguage
import com.apptrace.domain.model.AppTraceSettings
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
import androidx.core.content.edit

/**
 * SharedPreferences-backed [SettingsRepository] that persists all AppTrace
 * preferences (floating bubble visibility, confirm before clear, notification,
 * vibration, compact density, theme, language) across app restarts.
 */
class SharedPrefsSettingsRepository(context: Context) : SettingsRepository {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(value = readSettings())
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
        val dockName = prefs.getString(KEY_DOCK, BubbleDockPosition.BOTTOM_RIGHT.name)
        val modeName = prefs.getString(KEY_FLOATING_MODE, FloatingMode.SYSTEM_BUBBLE.name)
        val sizeName = prefs.getString(KEY_BUBBLE_SIZE, BubbleSize.LARGE.name)

        return AppTraceSettings(
            language = AppTraceLanguage.entries.firstOrNull { it.code == langCode } ?: AppTraceLanguage.ENGLISH,
            themeMode = AppTraceThemeMode.entries.firstOrNull { it.name == themeName } ?: AppTraceThemeMode.SYSTEM,
            compactFeedEnabled = prefs.getBoolean(KEY_COMPACT_FEED_ENABLED, false),
            floatingBubbleEnabled = prefs.getBoolean(KEY_BUBBLE_ENABLED, false),
            autoCloseBubbleOnTaskRemoved = prefs.getBoolean(KEY_AUTO_CLOSE_BUBBLE_ON_TASK_REMOVED, false),
            floatingMode = FloatingMode.entries.firstOrNull { it.name == modeName } ?: FloatingMode.SYSTEM_BUBBLE,
            bubbleSize = BubbleSize.entries.firstOrNull { it.name == sizeName } ?: BubbleSize.LARGE,
            bubbleViewMode = BubbleViewMode.FULL,
            biometricLockEnabled = prefs.getBoolean(KEY_BIOMETRIC_LOCK_ENABLED, false),
            biometricGracePeriodSeconds = prefs.getInt(KEY_BIOMETRIC_GRACE_SECONDS, 120).coerceAtLeast(minimumValue = 0),
            anrThresholdMinutes = prefs.getInt(KEY_ANR_THRESHOLD_MINUTES, 3).coerceAtLeast(minimumValue = 1),
            logRetentionMinutes = prefs.getInt(KEY_LOG_RETENTION_MINUTES, 1_440).coerceAtLeast(minimumValue = 1),
            persistentNotificationEnabled = prefs.getBoolean(KEY_NOTIFICATION_ENABLED, true),
            vibrateOnAlert = prefs.getBoolean(KEY_VIBRATE_ON_ALERT, true),
            confirmBeforeClear = prefs.getBoolean(KEY_CONFIRM_BEFORE_CLEAR, true),
            redactSensitiveHeaders = prefs.getBoolean(KEY_REDACT_SENSITIVE_HEADERS, true),
            groupHttpItemsEnabled = prefs.getBoolean(KEY_GROUP_HTTP_ITEMS, false),
            groupEventItemsEnabled = prefs.getBoolean(KEY_GROUP_EVENT_ITEMS, false),
            groupCrashItemsEnabled = prefs.getBoolean(KEY_GROUP_CRASH_ITEMS, false),
            groupAnrItemsEnabled = prefs.getBoolean(KEY_GROUP_ANR_ITEMS, false),
            groupMockItemsEnabled = prefs.getBoolean(KEY_GROUP_MOCK_ITEMS, true),
            groupLifecycleItemsEnabled = prefs.getBoolean(KEY_GROUP_LIFECYCLE_ITEMS, false),
            groupRecompositionItemsEnabled = prefs.getBoolean(KEY_GROUP_RECOMPOSITION_ITEMS, false),
            groupLeaksItemsEnabled = prefs.getBoolean(KEY_GROUP_LEAKS_ITEMS, false),
            groupLogcatItemsEnabled = prefs.getBoolean(KEY_GROUP_LOGCAT_ITEMS, false),
            bubbleDockPosition = BubbleDockPosition.entries.firstOrNull { it.name == dockName }
                ?: BubbleDockPosition.BOTTOM_RIGHT,
        )
    }

    private fun saveSettings(s: AppTraceSettings) {
        prefs.edit {
            putString(KEY_LANGUAGE, s.language.code)
                .putString(KEY_THEME, s.themeMode.name)
                .putBoolean(KEY_COMPACT_FEED_ENABLED, s.compactFeedEnabled)
                .putBoolean(KEY_BUBBLE_ENABLED, s.floatingBubbleEnabled)
                .putBoolean(KEY_AUTO_CLOSE_BUBBLE_ON_TASK_REMOVED, s.autoCloseBubbleOnTaskRemoved)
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
                .putBoolean(KEY_REDACT_SENSITIVE_HEADERS, s.redactSensitiveHeaders)
                .putBoolean(KEY_GROUP_HTTP_ITEMS, s.groupHttpItemsEnabled)
                .putBoolean(KEY_GROUP_EVENT_ITEMS, s.groupEventItemsEnabled)
                .putBoolean(KEY_GROUP_CRASH_ITEMS, s.groupCrashItemsEnabled)
                .putBoolean(KEY_GROUP_ANR_ITEMS, s.groupAnrItemsEnabled)
                .putBoolean(KEY_GROUP_MOCK_ITEMS, s.groupMockItemsEnabled)
                .putBoolean(KEY_GROUP_LIFECYCLE_ITEMS, s.groupLifecycleItemsEnabled)
                .putBoolean(KEY_GROUP_RECOMPOSITION_ITEMS, s.groupRecompositionItemsEnabled)
                .putBoolean(KEY_GROUP_LEAKS_ITEMS, s.groupLeaksItemsEnabled)
                .putBoolean(KEY_GROUP_LOGCAT_ITEMS, s.groupLogcatItemsEnabled)
                .putString(KEY_DOCK, s.bubbleDockPosition.name)
        }
    }

    companion object {
        private const val PREFS_NAME = "apptrace_settings"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_COMPACT_FEED_ENABLED = "compact_feed_enabled"
        private const val KEY_BUBBLE_ENABLED = "floating_bubble_enabled"
        private const val KEY_AUTO_CLOSE_BUBBLE_ON_TASK_REMOVED = "auto_close_bubble_on_task_removed"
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
        private const val KEY_REDACT_SENSITIVE_HEADERS = "redact_sensitive_headers"
        private const val KEY_GROUP_HTTP_ITEMS = "group_http_items_enabled"
        private const val KEY_GROUP_EVENT_ITEMS = "group_event_items_enabled"
        private const val KEY_GROUP_CRASH_ITEMS = "group_crash_items_enabled"
        private const val KEY_GROUP_ANR_ITEMS = "group_anr_items_enabled"
        private const val KEY_GROUP_MOCK_ITEMS = "group_mock_items_enabled"
        private const val KEY_GROUP_LIFECYCLE_ITEMS = "group_lifecycle_items_enabled"
        private const val KEY_GROUP_RECOMPOSITION_ITEMS = "group_recomposition_items_enabled"
        private const val KEY_GROUP_LEAKS_ITEMS = "group_leaks_items_enabled"
        private const val KEY_GROUP_LOGCAT_ITEMS = "group_logcat_items_enabled"
        private const val KEY_DOCK = "bubble_dock_position"
    }
}
