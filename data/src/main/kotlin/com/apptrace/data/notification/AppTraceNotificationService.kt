package com.apptrace.data.notification

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import androidx.core.content.ContextCompat
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.IconCompat
import androidx.core.graphics.toColorInt
import com.apptrace.core.ui.R
import com.apptrace.data.R as DataR
import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.model.TraceEvent
import com.apptrace.domain.model.TraceEventType
import com.apptrace.domain.repository.NetworkLogRepository
import com.apptrace.domain.repository.NotificationService
import com.apptrace.domain.repository.SettingsRepository
import com.apptrace.domain.repository.TraceEventRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Chucker-style ongoing summary notification for Android showing live counts of
 * HTTP calls, crashes, ANRs, and events with a **Clear** action button.
 */
class AppTraceNotificationService(
    context: Context,
    private val logRepository: NetworkLogRepository,
    private val eventRepository: TraceEventRepository,
    private val settingsRepository: SettingsRepository,
    private val openInspectorIntentFactory: (Context) -> Intent,
) : NotificationService {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var job: Job? = null
    private var receiverRegistered = false
    private var lastBubbleEnabled = false
    private val _isBubbleShowing = MutableStateFlow(false)
    override val isBubbleShowing: StateFlow<Boolean> = _isBubbleShowing.asStateFlow()

    private val clearReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                ACTION_CLEAR -> {
                    logRepository.clear()
                    eventRepository.clear()
                    cancelSummaryOnly()
                }
                ACTION_BUBBLE_DISMISSED -> {
                    _isBubbleShowing.value = false
                }
            }
        }
    }

    override fun start(onOpenInspector: (() -> Unit)?) {
        ensureChannel()
        if (!receiverRegistered) {
            val filter = IntentFilter().apply {
                addAction(ACTION_CLEAR)
                addAction(ACTION_BUBBLE_DISMISSED)
            }
            ContextCompat.registerReceiver(
                appContext,
                clearReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            receiverRegistered = true
        }
        job?.cancel()
        job = scope.launch {
            combine(
                logRepository.logs,
                eventRepository.events,
                settingsRepository.settings,
            ) { logs, events, settings -> Triple(logs, events, settings) }
                .collect { (logs, events, settings) ->
                    // Summary notification: only show when enabled and feed has data
                    if (!settings.persistentNotificationEnabled || (logs.isEmpty() && events.isEmpty())) {
                        cancelSummaryOnly()
                    } else {
                        showSummary(logs, events)
                    }

                    // OS Bubble: show/update when enabled (both on toggle-ON and on new API/event hits)
                    val hasData = logs.isNotEmpty() || events.isNotEmpty()
                    if (settings.floatingBubbleEnabled) {
                        val justEnabled = !lastBubbleEnabled
                        if (justEnabled || _isBubbleShowing.value || hasData) {
                            showBubble(autoExpand = false)
                        }
                    } else {
                        dismissBubble()
                    }
                    lastBubbleEnabled = settings.floatingBubbleEnabled
                }
        }
    }

    private fun cancelSummaryOnly() {
        runCatching { NotificationManagerCompat.from(appContext).cancel(NOTIFICATION_ID) }
    }

    override fun refresh() {
        ensureChannel()
        val logs = logRepository.logs.value
        val events = eventRepository.events.value
        val settings = settingsRepository.settings.value
        if (!settings.persistentNotificationEnabled || (logs.isEmpty() && events.isEmpty())) {
            cancelSummaryOnly()
        } else {
            showSummary(logs, events)
        }
        if (settings.floatingBubbleEnabled && _isBubbleShowing.value) {
            showBubble(autoExpand = false)
        }
    }

    private fun hasNotificationPermission(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        return NotificationManagerCompat.from(appContext).areNotificationsEnabled()
    }

    @SuppressLint("MissingPermission")
    private fun showSummary(logs: List<NetworkLog>, events: List<TraceEvent>) {
        if (!hasNotificationPermission()) {
            Log.w(TAG, "POST_NOTIFICATIONS permission not granted or notifications disabled; skipping notification.")
            return
        }
        ensureChannel()

        val crashes = events.count { it.type == TraceEventType.CRASH }
        val anrs = events.count { it.type == TraceEventType.ANR }
        val custom = events.size - crashes - anrs

        val parts = buildList {
            if (logs.isNotEmpty()) {
                add(
                    appContext.resources.getQuantityString(
                        R.plurals.apptrace_notification_part_api_count,
                        logs.size,
                        logs.size,
                    ),
                )
            }
            if (crashes > 0) {
                add(
                    appContext.resources.getQuantityString(
                        R.plurals.apptrace_notification_part_crash_count,
                        crashes,
                        crashes,
                    ),
                )
            }
            if (anrs > 0) {
                add(
                    appContext.resources.getQuantityString(
                        R.plurals.apptrace_notification_part_anr_count,
                        anrs,
                        anrs,
                    ),
                )
            }
            if (custom > 0) {
                add(
                    appContext.resources.getQuantityString(
                        R.plurals.apptrace_notification_part_events_count,
                        custom,
                        custom,
                    ),
                )
            }
        }
        val title = if (crashes > 0 || anrs > 0) {
            appContext.getString(
                R.string.apptrace_notification_title_with_parts,
                parts.joinToString(separator = " · "),
            )
        } else {
            appContext.getString(R.string.apptrace_notification_recording_http)
        }
        val totalCaptured = logs.size + events.size

        val lines = buildList {
            logs.forEach { l ->
                val status = l.statusCode?.toString() ?: if (l.error != null) {
                    appContext.getString(R.string.apptrace_status_err)
                } else {
                    appContext.getString(
                    R.string.apptrace_notification_status_pending,
                )
                }
                val dur = l.durationMs?.let {
                    appContext.getString(R.string.apptrace_notification_line_duration, it)
                }.orEmpty()
                add(l.requestTimeMillis to "$status ${l.method} ${l.path}$dur")
            }
            events.forEach { e ->
                add(
                    e.timestampMillis to appContext.getString(
                        R.string.apptrace_notification_line_event,
                        e.type.badgeLabel,
                        e.title,
                    ),
                )
            }
        }.sortedByDescending { it.first }.take(6).map { it.second }

        val flags =
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

        val openPending = PendingIntent.getActivity(
            appContext,
            1001,
            openInspectorIntentFactory(appContext),
            flags,
        )
        val clearPending = PendingIntent.getBroadcast(
            appContext,
            1002,
            Intent(ACTION_CLEAR).setPackage(appContext.packageName),
            flags,
        )

        val inbox = NotificationCompat.InboxStyle()
            .setBigContentTitle(title)
            .setSummaryText(
                parts.joinToString(separator = " · ").ifEmpty {
                    appContext.resources.getQuantityString(
                        R.plurals.apptrace_notification_summary_captured_count,
                        totalCaptured,
                        totalCaptured,
                    )
                },
            )
        lines.forEach { inbox.addLine(it) }

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(DataR.drawable.ic_apptrace_notification)
            .setContentTitle(title)
            .setContentText(lines.firstOrNull() ?: appContext.getString(R.string.apptrace_notification_tap_open))
            .setSubText(totalCaptured.toString())
            .setStyle(inbox)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openPending)
            .addAction(android.R.drawable.ic_menu_view, appContext.getString(R.string.apptrace_notification_open), openPending)
            .addAction(android.R.drawable.ic_menu_delete, appContext.getString(R.string.apptrace_notification_clear), clearPending)
            .build()

        runCatching {
            NotificationManagerCompat.from(appContext).notify(NOTIFICATION_ID, notification)
        }
    }

    @SuppressLint("MissingPermission")
    override fun showBubble(autoExpand: Boolean): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || !hasNotificationPermission()) {
            Log.w(TAG, "Bubbles unavailable (requires API 30+ and POST_NOTIFICATIONS).")
            return false
        }
        ensureChannel()

        val logs = logRepository.logs.value
        val events = eventRepository.events.value
        val crashes = events.count { it.type == TraceEventType.CRASH }
        val anrs = events.count { it.type == TraceEventType.ANR }
        val custom = events.size - crashes - anrs
        val alertCount = crashes + anrs
        val totalCount = logs.size + events.size

        val summary = buildList {
            if (logs.isNotEmpty()) {
                add(
                    appContext.resources.getQuantityString(
                        R.plurals.apptrace_notification_part_api_count,
                        logs.size,
                        logs.size,
                    ),
                )
            }
            if (custom > 0) {
                add(
                    appContext.resources.getQuantityString(
                        R.plurals.apptrace_notification_part_evt_count,
                        custom,
                        custom,
                    ),
                )
            }
            if (alertCount > 0) {
                add(
                    appContext.resources.getQuantityString(
                        R.plurals.apptrace_notification_part_alert_count,
                        alertCount,
                        alertCount,
                    ),
                )
            }
        }.joinToString(separator = " · ").ifEmpty {
            appContext.getString(R.string.apptrace_notification_tap_inspect)
        }

        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        }

        val bubbleIntent = openInspectorIntentFactory(appContext).apply {
            // Avoid conflicting launch flags inside embedded Bubble windows (documentLaunchMode="always").
            setFlags(0)
            action = Intent.ACTION_VIEW
            putExtra(EXTRA_FROM_BUBBLE, true)
        }
        val bubblePendingIntent = PendingIntent.getActivity(
            appContext,
            BUBBLE_REQUEST_CODE,
            bubbleIntent,
            flags,
        )

        val icon = IconCompat.createWithBitmap(
            createBubbleBadgeBitmap(
                count = totalCount,
                hasAlerts = alertCount > 0,
            ),
        )

        val shortcut = ShortcutInfoCompat.Builder(appContext, BUBBLE_SHORTCUT_ID)
            .setShortLabel(appContext.getString(R.string.apptrace_notification_short_label))
            .setLongLabel(appContext.getString(R.string.apptrace_notification_long_label))
            .setIcon(icon)
            .setLongLived(true)
            .setIntent(bubbleIntent)
            .build()
        runCatching { ShortcutManagerCompat.pushDynamicShortcut(appContext, shortcut) }

        val bot = Person.Builder()
            .setName(appContext.getString(R.string.apptrace_notification_short_label))
            .setIcon(icon)
            .setImportant(true)
            .build()

        val messagingStyle = NotificationCompat.MessagingStyle(bot)
            .setConversationTitle(appContext.getString(R.string.apptrace_notification_long_label))
            .addMessage(summary, System.currentTimeMillis(), bot)

        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val canAutoBubble = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            manager?.bubblePreference == NotificationManager.BUBBLE_PREFERENCE_ALL
        } else {
            false
        }

        val desiredHeight = settingsRepository.settings.value.bubbleSize.heightDp
        val bubbleMetadata = NotificationCompat.BubbleMetadata.Builder(bubblePendingIntent, icon)
            .setDesiredHeight(desiredHeight)
            .setAutoExpandBubble(autoExpand)
            // Hide the shade notification ONLY when the OS guarantees floating bubble display.
            .setSuppressNotification(canAutoBubble)
            .build()

        val deletePendingIntent = PendingIntent.getBroadcast(
            appContext,
            BUBBLE_DELETE_REQUEST_CODE,
            Intent(ACTION_BUBBLE_DISMISSED).setPackage(appContext.packageName),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(appContext, BUBBLE_CHANNEL_ID)
            .setSmallIcon(DataR.drawable.ic_apptrace_notification)
            .setContentTitle(appContext.getString(R.string.apptrace_notification_short_label))
            .setContentText(summary)
            .setNumber(totalCount)
            .setShortcutId(BUBBLE_SHORTCUT_ID)
            .setStyle(messagingStyle)
            .setBubbleMetadata(bubbleMetadata)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(bubblePendingIntent)
            .setDeleteIntent(deletePendingIntent)
            .setOnlyAlertOnce(true)
            .build()

        return runCatching {
            NotificationManagerCompat.from(appContext).notify(BUBBLE_NOTIFICATION_ID, notification)
            _isBubbleShowing.value = true
            true
        }.getOrDefault(false)
    }

    override fun dismissBubble() {
        _isBubbleShowing.value = false
        runCatching {
            NotificationManagerCompat.from(appContext).cancel(BUBBLE_NOTIFICATION_ID)
        }
    }

    override fun syncBubbleState() {
        if (!_isBubbleShowing.value) return
        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        val stillActive = runCatching {
            manager.activeNotifications.any { it.id == BUBBLE_NOTIFICATION_ID }
        }.getOrDefault(false)
        if (!stillActive) {
            _isBubbleShowing.value = false
        }
    }

    private fun createBubbleBadgeBitmap(count: Int, hasAlerts: Boolean): Bitmap {
        val size = 112
        val bitmap = createBitmap(size, size)
        val canvas = Canvas(bitmap)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (hasAlerts) "#BA1A1A".toColorInt() else "#004CCD".toColorInt()
            style = Paint.Style.FILL
        }
        canvas.drawCircle(size / 2f, size / 2f, size / 2f - 4f, bgPaint)

        val label = when {
            count <= 0 -> "AT"
            count > 99 -> "99+"
            else -> count.toString()
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = if (label.length >= 3) 34f else 44f
        }
        val textY = size / 2f - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(label, size / 2f, textY, textPaint)
        return bitmap
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            val summaryChannel = NotificationChannel(
                CHANNEL_ID,
                appContext.getString(R.string.apptrace_notification_channel_summary_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = appContext.getString(R.string.apptrace_notification_channel_summary_description)
            }
            val bubbleChannel = NotificationChannel(
                BUBBLE_CHANNEL_ID,
                appContext.getString(R.string.apptrace_notification_channel_bubble_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = appContext.getString(R.string.apptrace_notification_channel_bubble_description)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    setAllowBubbles(true)
                }
            }
            manager?.createNotificationChannel(summaryChannel)
            manager?.createNotificationChannel(bubbleChannel)
        }
    }

    override fun cancel() {
        _isBubbleShowing.value = false
        runCatching {
            val nm = NotificationManagerCompat.from(appContext)
            nm.cancel(NOTIFICATION_ID)
            nm.cancel(BUBBLE_NOTIFICATION_ID)
        }
    }

    override fun stop() {
        job?.cancel()
        job = null
        if (receiverRegistered) {
            runCatching { appContext.unregisterReceiver(clearReceiver) }
            receiverRegistered = false
        }
        cancel()
    }

    companion object {
        private const val TAG = "AppTraceNotification"
        const val NOTIFICATION_ID = 77101
        const val BUBBLE_NOTIFICATION_ID = 77103
        const val BUBBLE_REQUEST_CODE = 1003
        const val BUBBLE_DELETE_REQUEST_CODE = 1004
        const val BUBBLE_SHORTCUT_ID = "apptrace_bubble_shortcut"
        const val CHANNEL_ID = "apptrace_inspector"
        const val BUBBLE_CHANNEL_ID = "apptrace_bubbles"
        const val ACTION_CLEAR = "com.apptrace.ACTION_CLEAR_FEED"
        const val ACTION_BUBBLE_DISMISSED = "com.apptrace.ACTION_BUBBLE_DISMISSED"
        const val EXTRA_FROM_BUBBLE = "apptrace_from_bubble"
    }
}
