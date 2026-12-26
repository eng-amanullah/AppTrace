package com.apptrace.domain.model

import com.apptrace.core.common.constants.AppTraceConstants
import com.apptrace.core.language.AppTraceLanguage
import kotlinx.serialization.Serializable

@Serializable
enum class BubbleDockPosition {
    BOTTOM_RIGHT,
    BOTTOM_LEFT,
    RIGHT_EDGE,
}

@Serializable
enum class AppTraceThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

@Serializable
enum class FloatingMode {
    IN_APP_OVERLAY,
    SYSTEM_BUBBLE,
}

@Serializable
enum class BubbleSize(val heightDp: Int) {
    SMALL(heightDp = 480),
    MEDIUM(heightDp = 600),
    LARGE(heightDp = 760),
}

@Serializable
enum class BubbleViewMode {
    COMPACT,
    FULL,
}

/** Simulated network condition applied by `AppTraceOkHttpInterceptor`. */
@Serializable
enum class NetworkSimulationMode(
    val label: String,
    val latencyMs: Long = 0L,
    val failOffline: Boolean = false,
    val failStatusCode: Int? = null,
) {
    NONE(label = "Off"),
    FAST_4G(label = "4G", latencyMs = 250L),
    SLOW_3G(label = "Slow 3G", latencyMs = 1_500L),
    HIGH_LATENCY(label = "3s Lag", latencyMs = 3_000L),
    SERVER_500(label = "HTTP 500", failStatusCode = 500),
    OFFLINE(label = "Offline", failOffline = true),
}

/** Persistent UI settings for the AppTrace Inspector Hub. */
@Serializable
data class AppTraceSettings(
    val language: AppTraceLanguage = AppTraceLanguage.ENGLISH,
    val themeMode: AppTraceThemeMode = AppTraceThemeMode.SYSTEM,
    val compactFeedEnabled: Boolean = false,
    val floatingBubbleEnabled: Boolean = false,
    val autoCloseBubbleOnTaskRemoved: Boolean = false,
    val floatingMode: FloatingMode = FloatingMode.SYSTEM_BUBBLE,
    val bubbleSize: BubbleSize = BubbleSize.LARGE,
    val bubbleViewMode: BubbleViewMode = BubbleViewMode.COMPACT,
    val biometricLockEnabled: Boolean = false,
    val biometricGracePeriodSeconds: Int = 120,
    val anrThresholdMinutes: Int = 3,
    val logRetentionMinutes: Int = AppTraceConstants.DEFAULT_LOG_RETENTION_MINUTES,
    val persistentNotificationEnabled: Boolean = true,
    val vibrateOnAlert: Boolean = true,
    val confirmBeforeClear: Boolean = true,
    val redactSensitiveHeaders: Boolean = true,
    val groupHttpItemsEnabled: Boolean = false,
    val groupEventItemsEnabled: Boolean = false,
    val groupCrashItemsEnabled: Boolean = false,
    val groupAnrItemsEnabled: Boolean = false,
    val groupMockItemsEnabled: Boolean = true,
    val groupLifecycleItemsEnabled: Boolean = false,
    val groupRecompositionItemsEnabled: Boolean = false,
    val groupLeaksItemsEnabled: Boolean = false,
    val groupLogcatItemsEnabled: Boolean = false,
    val bubbleDockPosition: BubbleDockPosition = BubbleDockPosition.BOTTOM_RIGHT,
    val networkSimulationMode: NetworkSimulationMode = NetworkSimulationMode.NONE,
)
