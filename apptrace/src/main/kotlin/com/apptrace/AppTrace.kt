package com.apptrace

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.apptrace.core.config.AppTraceConfig
import com.apptrace.core.network.AppTraceOkHttpInterceptor
import com.apptrace.data.notification.AppTraceNotificationService
import com.apptrace.data.platform.AndroidAlertFeedbackService
import com.apptrace.data.platform.AndroidLocalDbScanner
import com.apptrace.data.platform.AppTraceAnrWatchdog
import com.apptrace.data.platform.AppTraceCrashHandler
import com.apptrace.data.repository.InMemoryLocalDbRepository
import com.apptrace.data.repository.InMemoryMockRuleRepository
import com.apptrace.data.repository.InMemoryNetworkLogRepository
import com.apptrace.data.repository.InMemorySettingsRepository
import com.apptrace.data.repository.InMemoryTraceEventRepository
import com.apptrace.data.repository.SharedPrefsSettingsRepository
import com.apptrace.domain.model.DbTable
import com.apptrace.domain.model.MockRule
import com.apptrace.domain.model.TraceEvent
import com.apptrace.domain.model.TraceEventType
import com.apptrace.domain.repository.AlertFeedbackService
import com.apptrace.domain.repository.LocalDbRepository
import com.apptrace.domain.repository.MockRuleRepository
import com.apptrace.domain.repository.NetworkLogRepository
import com.apptrace.domain.repository.NotificationService
import com.apptrace.domain.repository.SettingsRepository
import com.apptrace.domain.repository.TraceEventRepository
import com.apptrace.domain.usecase.ClearDbTableUseCaseImpl
import com.apptrace.domain.usecase.ClearFeedUseCaseImpl
import com.apptrace.domain.usecase.ExportHarUseCase
import com.apptrace.domain.usecase.ExportHarUseCaseImpl
import com.apptrace.domain.usecase.ExportQaSummaryUseCase
import com.apptrace.domain.usecase.ExportQaSummaryUseCaseImpl
import com.apptrace.domain.usecase.ObserveInspectorSnapshotUseCaseImpl
import com.apptrace.domain.usecase.RemoveMockRuleUseCaseImpl
import com.apptrace.domain.usecase.SaveMockRuleUseCaseImpl
import com.apptrace.domain.usecase.ToggleMockRuleUseCaseImpl
import com.apptrace.domain.usecase.UpdateSettingsUseCaseImpl
import com.apptrace.feature.db.ui.DatabaseTab
import com.apptrace.feature.detail.event.ui.EventDetailScreen
import com.apptrace.feature.detail.network.ui.NetworkDetailScreen
import com.apptrace.feature.feed.ui.FeedTab
import com.apptrace.feature.inspector.mvi.InspectorStore
import com.apptrace.feature.inspector.AppTraceInspectorActivity
import com.apptrace.feature.inspector.utils.InspectorActivityHolder
import com.apptrace.feature.mock.ui.MocksTab
import com.apptrace.feature.settings.ui.SettingsTab
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.Interceptor
import java.io.File
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Dependency Injection container holding all AppTrace repositories and services.
 * Replace any dependency cleanly in tests or with Hilt/Koin.
 */
class AppTraceContainer(
    val logRepository: NetworkLogRepository = InMemoryNetworkLogRepository(),
    val eventRepository: TraceEventRepository = InMemoryTraceEventRepository(),
    val mockRuleRepository: MockRuleRepository = InMemoryMockRuleRepository(),
    val localDbRepository: LocalDbRepository = InMemoryLocalDbRepository(),
    var settingsRepository: SettingsRepository = InMemorySettingsRepository(),
    var alertFeedbackService: AlertFeedbackService? = null,
    var notificationService: NotificationService? = null,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val paused = AtomicBoolean(false)

    val exportQaSummaryUseCase: ExportQaSummaryUseCase by lazy { ExportQaSummaryUseCaseImpl() }
    val exportHarUseCase: ExportHarUseCase by lazy { ExportHarUseCaseImpl() }

    val inspectorStore: InspectorStore by lazy {
        InspectorStore(
            observeSnapshot = ObserveInspectorSnapshotUseCaseImpl(
                logRepository = logRepository,
                eventRepository = eventRepository,
                mockRuleRepository = mockRuleRepository,
                localDbRepository = localDbRepository,
                settingsRepository = settingsRepository,
            ),
            clearFeedUseCase = ClearFeedUseCaseImpl(logRepository, eventRepository),
            saveMockRuleUseCase = SaveMockRuleUseCaseImpl(mockRuleRepository),
            toggleMockRuleUseCase = ToggleMockRuleUseCaseImpl(mockRuleRepository),
            removeMockRuleUseCase = RemoveMockRuleUseCaseImpl(mockRuleRepository),
            clearDbTableUseCase = ClearDbTableUseCaseImpl(localDbRepository),
            updateSettingsUseCase = UpdateSettingsUseCaseImpl(settingsRepository),
            onPauseChanged = { paused.set(it) },
            isPausedInitial = paused.get(),
            scope = scope,
        )
    }
}

/**
 * Public entry point for AppTrace Android — mirrors the Flutter `AppTrace` API.
 */
object AppTrace {
    var container: AppTraceContainer = AppTraceContainer()
        private set

    var config: AppTraceConfig = AppTraceConfig()
        private set

    private var anrWatchdog: AppTraceAnrWatchdog? = null
    private var dbScanner: AndroidLocalDbScanner? = null
    private val dbScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var notificationsEnabled: Boolean = false
    private val notificationPermissionRequested = AtomicBoolean(false)

    const val NOTIFICATION_PERMISSION_REQUEST_CODE = 77102

    /** Initializes AppTrace with optional crash handler, ANR watchdog, vibration, and live notification. */
    fun init(
        context: Context,
        config: AppTraceConfig = AppTraceConfig(),
        enableCrashHandler: Boolean = true,
        enableAnrWatchdog: Boolean = true,
        enableNotifications: Boolean = true,
    ) {
        val appContext = context.applicationContext
        this.config = config
        this.notificationsEnabled = enableNotifications
        val storageDir = File(appContext.filesDir, "apptrace").apply { mkdirs() }
        // Feed & DB start fresh when the host app restarts; only Mock rules persist until deleted.
        File(storageDir, "network_logs.json").delete()
        File(storageDir, "trace_events.json").delete()
        File(storageDir, "db_tables.json").delete()
        (container.mockRuleRepository as? InMemoryMockRuleRepository)
            ?.attachPersistence(File(storageDir, "mock_rules.json"))

        if (container.settingsRepository is InMemorySettingsRepository) {
            container.settingsRepository = SharedPrefsSettingsRepository(appContext)
        }
        container.logRepository.maxLogs = config.maxLogs
        container.eventRepository.maxEvents = config.maxLogs
        container.alertFeedbackService = AndroidAlertFeedbackService(appContext)
        dbScanner = AndroidLocalDbScanner(appContext)

        InspectorActivityHolder.storeProvider = { container.inspectorStore }
        InspectorActivityHolder.domainProvider = {
            config.appDomain.ifBlank { appContext.packageName }
        }
        InspectorActivityHolder.onRefreshDb = { refreshDbTables() }
        InspectorActivityHolder.feedTab = { state, palette, onIntent ->
            FeedTab(state = state, palette = palette, onIntent = onIntent)
        }
        InspectorActivityHolder.mocksTab = { state, palette, onIntent ->
            MocksTab(state = state, palette = palette, onIntent = onIntent)
        }
        InspectorActivityHolder.dbTab = { state, palette, onIntent ->
            DatabaseTab(state = state, palette = palette, onIntent = onIntent)
        }
        InspectorActivityHolder.settingsTab = { state, palette, onIntent ->
            SettingsTab(state = state, palette = palette, onIntent = onIntent)
        }
        InspectorActivityHolder.networkDetail = { log, mockRules, palette, onIntent ->
            NetworkDetailScreen(log = log, mockRules = mockRules, palette = palette, onIntent = onIntent)
        }
        InspectorActivityHolder.eventDetail = { event, palette, onIntent ->
            EventDetailScreen(event = event, palette = palette, onIntent = onIntent)
        }

        if (enableCrashHandler) {
            AppTraceCrashHandler { throwable ->
                logCrash(throwable, subtitle = Thread.currentThread().name)
            }.install()
        }

        if (enableAnrWatchdog) {
            anrWatchdog?.stop()
            anrWatchdog = AppTraceAnrWatchdog(
                thresholdMsProvider = { this.config.anrThresholdMs },
                onAnr = { blockedMs, stack ->
                    logAnr(
                        title = "Main Thread Blocked (${blockedMs} ms)",
                        blockedMs = blockedMs,
                        stackTrace = stack,
                    )
                },
            ).apply { start() }
        }

        if (enableNotifications) {
            val service = AppTraceNotificationService(
                context = appContext,
                logRepository = container.logRepository,
                eventRepository = container.eventRepository,
                settingsRepository = container.settingsRepository,
                openInspectorIntentFactory = { ctx ->
                    Intent(ctx, AppTraceInspectorActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                },
            )
            container.notificationService = service
            service.start()
        }

        refreshDbTables()
    }

    /**
     * Automatically scans readable local SQLite/Room databases and SharedPreferences
     * on a background thread and updates the DB Inspector without needing table names.
     */
    fun refreshDbTables() {
        val scanner = dbScanner ?: return
        dbScope.launch {
            scanner.scanAll().forEach { table ->
                container.localDbRepository.upsertTable(table)
            }
        }
    }

    /** Returns an OkHttp [Interceptor] that captures traffic and serves active mock rules. */
    fun okhttpInterceptor(): Interceptor = AppTraceOkHttpInterceptor(
        logRepository = container.logRepository,
        mockRuleRepository = container.mockRuleRepository,
        configProvider = { config },
        isPausedProvider = { container.paused.get() },
    )

    fun logEvent(title: String, subtitle: String = "", meta: String = "Analytics", details: String? = null) {
        if (!config.enabled || container.paused.get()) return
        container.eventRepository.add(
            TraceEvent(
                id = UUID.randomUUID().toString(),
                type = TraceEventType.EVENT,
                title = title,
                subtitle = subtitle,
                meta = meta,
                timestampMillis = System.currentTimeMillis(),
                details = details,
            ),
        )
    }

    fun logCrash(throwable: Throwable, subtitle: String = "", meta: String = "Uncaught Exception") {
        if (!config.enabled || container.paused.get()) return
        container.eventRepository.add(
            TraceEvent(
                id = UUID.randomUUID().toString(),
                type = TraceEventType.CRASH,
                title = throwable.toString(),
                subtitle = subtitle,
                meta = meta,
                timestampMillis = System.currentTimeMillis(),
                details = throwable.message,
                stackTrace = throwable.stackTraceToString(),
            ),
        )
        triggerAlertVibration()
    }

    fun logAnr(title: String, blockedMs: Long? = null, subtitle: String = "", stackTrace: String? = null) {
        if (!config.enabled || container.paused.get()) return
        container.eventRepository.add(
            TraceEvent(
                id = UUID.randomUUID().toString(),
                type = TraceEventType.ANR,
                title = title,
                subtitle = subtitle,
                meta = "Main Thread Watchdog",
                timestampMillis = System.currentTimeMillis(),
                blockedMs = blockedMs,
                stackTrace = stackTrace,
            ),
        )
        triggerAlertVibration()
    }

    private fun triggerAlertVibration() {
        if (!config.vibrateOnCrashOrAnr) return
        if (!container.settingsRepository.settings.value.vibrateOnAlert) return
        container.alertFeedbackService?.vibrateForAlert()
    }

    fun addMockRule(rule: MockRule) = container.mockRuleRepository.add(rule)
    fun toggleMockRule(id: String) = container.mockRuleRepository.toggle(id)
    fun removeMockRule(id: String) = container.mockRuleRepository.remove(id)

    fun registerDbTable(table: DbTable) = container.localDbRepository.upsertTable(table)
    fun clearDbTable(name: String) = container.localDbRepository.clearTableRows(name)

    fun clearAll() {
        container.logRepository.clear()
        container.eventRepository.clear()
    }

    /** Returns true if `POST_NOTIFICATIONS` is granted (or not required on API < 33). */
    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    /**
     * Requests `POST_NOTIFICATIONS` permission on Android 13+ (API 33+) if not yet granted.
     * For Compose apps wrapped in [Overlay], this is requested automatically.
     */
    fun requestNotificationPermission(
        activity: Activity,
        requestCode: Int = NOTIFICATION_PERMISSION_REQUEST_CODE,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission(activity)) {
            ActivityCompat.requestPermissions(
                activity,
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                requestCode,
            )
        }
    }

    /** Re-posts or updates the live notification (call after the user grants notification permission). */
    fun refreshNotification() {
        container.notificationService?.refresh()
    }

    /**
     * Opens AppTrace as an Android 11+ OS Bubble; falls back immediately to
     * [openInspector] if bubbles are unsupported or disabled by the system.
     */
    fun openAsBubble(context: Context, autoExpand: Boolean = true) {
        val posted = container.notificationService?.showBubble(autoExpand = autoExpand) == true
        if (!posted) {
            openInspector(context)
        }
    }

    /** Launches the full-screen AppTrace Inspector Hub activity. */
    fun openInspector(context: Context) {
        context.startActivity(
            Intent(context, AppTraceInspectorActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        )
    }

    /** Wraps your root Compose content with the draggable/resizable floating inspector bubble. */
    @Composable
    fun Overlay(
        context: Context,
        title: String = "AppTrace",
        content: @Composable () -> Unit,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission(),
            ) { granted ->
                if (granted) {
                    refreshNotification()
                }
            }

            LaunchedEffect(key1 = notificationsEnabled) {
                if (
                    notificationsEnabled &&
                    container.settingsRepository.settings.value.persistentNotificationEnabled &&
                    !hasNotificationPermission(context) &&
                    notificationPermissionRequested.compareAndSet(false, true)
                ) {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }

        // If the user already selected OS Bubble mode, launch the bubble directly (collapsed)
        // instead of showing the in-app FAB.
        val currentState by container.inspectorStore.state.collectAsState()
        val currentSettings = currentState.settings
        LaunchedEffect(key1 = currentSettings.floatingBubbleEnabled) {
            if (currentSettings.floatingBubbleEnabled && hasNotificationPermission(context)) {
                val service = container.notificationService
                if (service != null && !service.isBubbleShowing.value) {
                    service.showBubble(autoExpand = false)
                }
            } else {
                container.notificationService?.dismissBubble()
            }
        }

        // Render host content directly (OS Bubble only — no in-app floating card/FAB)
        content()
    }
}
