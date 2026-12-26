package com.apptrace

import android.Manifest
import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.apptrace.core.config.AppTraceConfig
import com.apptrace.core.ui.R as CoreUiR
import com.apptrace.core.network.AppTraceOkHttpInterceptor
import com.apptrace.core.network.NetworkReplayClient
import com.apptrace.core.ui.permissions.AppTracePermissionUtils
import com.apptrace.core.common.utils.DomainUtils
import com.apptrace.core.common.utils.UrlUtils
import com.apptrace.core.service.alert.AndroidAlertFeedbackService
import com.apptrace.core.service.crash.AppTraceCrashHandler
import com.apptrace.core.service.notification.AppTraceNotificationService
import com.apptrace.core.service.watchdog.AppTraceAnrWatchdog
import com.apptrace.data.scanner.AndroidLocalDbScanner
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
import com.apptrace.domain.repository.AnrWatchdog
import com.apptrace.domain.repository.CrashHandler
import com.apptrace.domain.repository.LocalDbScanner
import com.apptrace.domain.repository.LocalDbRepository
import com.apptrace.domain.repository.MockRuleRepository
import com.apptrace.domain.repository.NetworkLogRepository
import com.apptrace.domain.repository.NotificationService
import com.apptrace.domain.repository.SettingsRepository
import com.apptrace.domain.repository.TraceEventRepository
import com.apptrace.domain.usecase.createInspectorUseCases
import com.apptrace.feature.db.ui.DatabaseTab
import com.apptrace.feature.db.ui.DbTableDetailScreen
import com.apptrace.feature.db.ui.PreferenceValueDetailScreen
import com.apptrace.feature.detail.event.ui.EventDetailScreen
import com.apptrace.feature.detail.network.ui.NetworkDetailScreen
import com.apptrace.feature.feed.ui.FeedTab
import com.apptrace.feature.inspector.AppTraceBubbleActivity
import com.apptrace.feature.inspector.AppTraceInspectorActivity
import com.apptrace.feature.lifecycle.tracker.ActivityLifecycleTracker
import com.apptrace.feature.tools.devtools.BugSnapshotBuilder
import com.apptrace.feature.recomposition.tracker.RecompositionTracker
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.mvi.InspectorStore
import com.apptrace.feature.inspector.ui.DeviceStudioScreen
import com.apptrace.feature.inspector.ui.LocalAppTraceSettings
import com.apptrace.feature.inspector.navigation.DbTableDetailRoute
import com.apptrace.feature.inspector.navigation.PreferenceValueDetailRoute
import com.apptrace.feature.inspector.navigation.DeviceStudioRoute
import com.apptrace.feature.inspector.navigation.EventDetailRoute
import com.apptrace.feature.inspector.navigation.MockEditorRoute
import com.apptrace.feature.inspector.navigation.NetworkDetailRoute
import com.apptrace.feature.inspector.utils.InspectorActivityHolder
import com.apptrace.feature.mock.ui.MockRuleEditorScreen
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
    private val useCases by lazy {
        createInspectorUseCases(
            logRepository = logRepository,
            eventRepository = eventRepository,
            mockRuleRepository = mockRuleRepository,
            localDbRepository = localDbRepository,
            settingsRepository = settingsRepository,
        )
    }

    var seenItemIdsProvider: () -> Set<String> = { emptySet() }
    var onSeenItemIdsChanged: ((Set<String>) -> Unit)? = null
    val inspectorStore: InspectorStore by lazy {
        InspectorStore(
            observeSnapshot = useCases.observeSnapshot,
            clearFeedUseCase = useCases.clearFeed,
            saveMockRuleUseCase = useCases.saveMockRule,
            toggleMockRuleUseCase = useCases.toggleMockRule,
            removeMockRuleUseCase = useCases.removeMockRule,
            clearDbTableUseCase = useCases.clearDbTable,
            updateSettingsUseCase = useCases.updateSettings,
            onPauseChanged = { paused.set(it) },
            isPausedInitial = paused.get(),
            initialSeenItemIds = seenItemIdsProvider(),
            onSeenItemIdsChanged = { ids -> onSeenItemIdsChanged?.invoke(ids) },
            onDeleteFeedItems = { logIds, eventIds ->
                logRepository.removeByIds(ids = logIds)
                eventRepository.removeByIds(ids = eventIds)
            },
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

    private var anrWatchdog: AnrWatchdog? = null
    private var crashHandler: CrashHandler? = null
    private var dbScanner: LocalDbScanner? = null
    private var application: Application? = null
    private var permissionLifecycleCallbacks: Application.ActivityLifecycleCallbacks? = null
    private val dbScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var notificationsEnabled: Boolean = false
    private val notificationPermissionRequested = AtomicBoolean(false)
    @Volatile
    private var lastTrackedScreenName: String? = null
    @Volatile
    private var lastTrackedScreenAtMs: Long = 0L

    const val NOTIFICATION_PERMISSION_REQUEST_CODE = 7102
    private const val LAUNCHER_SHORTCUT_ID = AppTraceNotificationService.BUBBLE_SHORTCUT_ID
    private const val LEGACY_LAUNCHER_SHORTCUT_ID = "apptrace_launcher_shortcut"

    /** Initializes AppTrace with optional crash handler, ANR watchdog, vibration, and live notification. */
    fun init(
        context: Context,
        config: AppTraceConfig = AppTraceConfig(),
        enableCrashHandler: Boolean = true,
        enableAnrWatchdog: Boolean = true,
        enableNotifications: Boolean = true,
    ) {
        shutdown(clearData = false)
        val appContext = context.applicationContext
        application = appContext as? Application
        this.config = config
        NetworkReplayClient.interceptorProvider = { okhttpInterceptor() }
        BugSnapshotBuilder.logsProvider = { container.logRepository.logs.value }
        BugSnapshotBuilder.eventsProvider = { container.eventRepository.events.value }
        this.notificationsEnabled = enableNotifications
        val storageDir = File(appContext.filesDir, "apptrace").apply { mkdirs() }
        val networkLogsFile = File(storageDir, "network_logs.json")
        val traceEventsFile = File(storageDir, "trace_events.json")
        val dbTablesFile = File(storageDir, "db_tables.json")
        val mockRulesFile = File(storageDir, "mock_rules.json")

        if (container.settingsRepository is InMemorySettingsRepository) {
            container.settingsRepository = SharedPrefsSettingsRepository(appContext)
        }

        val seenPrefs = appContext.getSharedPreferences("apptrace_seen_items", Context.MODE_PRIVATE)
        container.seenItemIdsProvider = {
            seenPrefs.getStringSet("ids", emptySet())?.toSet().orEmpty()
        }
        container.onSeenItemIdsChanged = { ids ->
            seenPrefs.edit().putStringSet("ids", ids).apply()
        }

        if (config.persistCapturedData) {
            (container.logRepository as? InMemoryNetworkLogRepository)
                ?.attachPersistence(file = networkLogsFile)
            (container.eventRepository as? InMemoryTraceEventRepository)
                ?.attachPersistence(file = traceEventsFile)
            (container.localDbRepository as? InMemoryLocalDbRepository)
                ?.attachPersistence(file = dbTablesFile)
            pruneExpiredLogs()
        } else {
            networkLogsFile.delete()
            File(storageDir, "network_bodies").deleteRecursively()
            traceEventsFile.delete()
            dbTablesFile.delete()
        }
        if (config.persistMockRules) {
            (container.mockRuleRepository as? InMemoryMockRuleRepository)
                ?.attachPersistence(file = mockRulesFile)
        } else {
            mockRulesFile.delete()
        }
        container.logRepository.maxLogs = config.maxLogs
        container.eventRepository.maxEvents = config.maxLogs
        container.alertFeedbackService = AndroidAlertFeedbackService(appContext)
        dbScanner = AndroidLocalDbScanner(appContext)

        InspectorActivityHolder.storeProvider = { container.inspectorStore }
        InspectorActivityHolder.domainProvider = {
            val configuredDomains = config.appDomains
            @Suppress("DEPRECATION")
            val legacyDomain = config.appDomain.trim()
            val capturedDomains = container.logRepository.logs.value
                .mapNotNull { log ->
                    UrlUtils.extractHost(url = log.url)
                        .ifBlank { null }
                }
                .toSet()
            DomainUtils.mergeEffectiveDomains(
                configuredDomains = configuredDomains,
                legacyDomain = legacyDomain,
                capturedHosts = capturedDomains,
                fallbackDomain = appContext.packageName,
            )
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
        InspectorActivityHolder.curlTab = { _, palette, _ ->
            com.apptrace.feature.curl.CurlTab(palette = palette)
        }
        InspectorActivityHolder.settingsTab = { state, palette, onIntent ->
            SettingsTab(state = state, palette = palette, onIntent = onIntent)
        }
        InspectorActivityHolder.routes.apply {
            register(NetworkDetailRoute::class) { route, state, palette, onIntent ->
                NetworkDetailScreen(
                    log = route.log,
                    mockRules = state.mockRules,
                    initialTabIndex = state.networkDetailTabs[route.log.id] ?: 0,
                    redactSensitiveHeaders = state.settings.redactSensitiveHeaders,
                    redactedHeaders = config.redactedHeaders,
                    palette = palette,
                    loadBodies = { log -> container.logRepository.loadBodies(log = log) },
                    onIntent = onIntent,
                )
            }
            register(EventDetailRoute::class) { route, state, palette, onIntent ->
                EventDetailScreen(
                    event = route.event,
                    initialTabIndex = state.eventDetailTabs[route.event.id] ?: 0,
                    palette = palette,
                    onIntent = onIntent,
                )
            }
            register(MockEditorRoute::class) { route, state, palette, onIntent ->
                MockRuleEditorScreen(
                    editingRule = route.existingRule,
                    draft = route.draft,
                    allRules = state.mockRules,
                    palette = palette,
                    onDismiss = { onIntent(InspectorIntent.PopRoute) },
                    onSave = { rule ->
                        onIntent(InspectorIntent.AddMockRule(rule = rule))
                        onIntent(InspectorIntent.PopRoute)
                    },
                    onDelete = { rule ->
                        onIntent(InspectorIntent.RemoveMockRule(id = rule.id))
                        onIntent(InspectorIntent.PopRoute)
                    },
                    onDisableRule = { id ->
                        onIntent(InspectorIntent.ToggleMockRule(id = id))
                    },
                )
            }
            register(DbTableDetailRoute::class) { route, _, palette, onIntent ->
                DbTableDetailScreen(
                    table = route.table,
                    isPreference = route.isPreference,
                    palette = palette,
                    onBack = { onIntent(InspectorIntent.PopRoute) },
                    onIntent = onIntent,
                )
            }
            register(PreferenceValueDetailRoute::class) { route, _, palette, onIntent ->
                PreferenceValueDetailScreen(
                    storeName = route.storeName,
                    prefKey = route.prefKey,
                    prefValue = route.prefValue,
                    valueType = route.valueType,
                    palette = palette,
                    onBack = { onIntent(InspectorIntent.PopRoute) },
                    onIntent = onIntent,
                )
            }
            register(DeviceStudioRoute::class) { _, state, palette, onIntent ->
                CompositionLocalProvider(LocalAppTraceSettings provides state.settings) {
                    DeviceStudioScreen(
                        palette = palette,
                        onBack = { onIntent(InspectorIntent.PopRoute) },
                        onIntent = onIntent,
                    )
                }
            }
        }

        if (enableCrashHandler) {
            crashHandler = AppTraceCrashHandler { throwable ->
                logCrash(throwable, subtitle = Thread.currentThread().name)
            }.also { it.install() }
        }

        if (enableAnrWatchdog) {
            anrWatchdog?.stop()
            anrWatchdog = AppTraceAnrWatchdog(
                thresholdMsProvider = {
                    container.settingsRepository.settings.value.anrThresholdMinutes
                        .coerceAtLeast(minimumValue = 1) * 60_000L
                },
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
                    Intent(ctx, AppTraceInspectorActivity::class.java).addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP,
                    )
                },
                bubbleInspectorIntentFactory = { ctx ->
                    Intent(ctx, AppTraceBubbleActivity::class.java)
                },
            )
            container.notificationService = service
            service.start()
        }

        registerAutoPermissionRequester(appContext = appContext)
        registerLauncherShortcut(appContext = appContext)
        ActivityLifecycleTracker.onCleared = {
            lastTrackedScreenName = null
            lastTrackedScreenAtMs = 0L
        }
        (application ?: (appContext as? Application))?.let { app ->
            ActivityLifecycleTracker.install(app = app)
        }

        refreshDbTables()
    }

    /**
     * Registers a dynamic launcher shortcut so long-pressing the host app icon
     * shows an "Open AppTrace" action (like Chucker's "Launch Chucker").
     */
    private fun registerLauncherShortcut(appContext: Context) {
        // Remove the duplicate legacy shortcut ID so only one entry appears on long-press.
        runCatching {
            ShortcutManagerCompat.removeDynamicShortcuts(
                appContext,
                listOf(LEGACY_LAUNCHER_SHORTCUT_ID),
            )
        }
        if (!config.enabled) {
            runCatching {
                ShortcutManagerCompat.removeDynamicShortcuts(
                    appContext,
                    listOf(LAUNCHER_SHORTCUT_ID),
                )
            }
            return
        }
        runCatching {
            val shortcutIntent = Intent(appContext, AppTraceInspectorActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP,
                )
            }
            val shortcut = ShortcutInfoCompat.Builder(appContext, LAUNCHER_SHORTCUT_ID)
                .setShortLabel(appContext.getString(CoreUiR.string.apptrace_shortcut_short_label))
                .setLongLabel(appContext.getString(CoreUiR.string.apptrace_shortcut_long_label))
                .setIcon(IconCompat.createWithResource(appContext, CoreUiR.drawable.ic_apptrace_logo))
                .setLongLived(true)
                .setIntent(shortcutIntent)
                .build()
            ShortcutManagerCompat.pushDynamicShortcut(appContext, shortcut)
        }
    }

    /** Deletes cached logs and events older than the user's configured retention window. */
    fun pruneExpiredLogs() {
        val retentionMinutes = container.settingsRepository.settings.value.logRetentionMinutes
            .coerceAtLeast(minimumValue = 1)
        val cutoffMillis = System.currentTimeMillis() - (retentionMinutes * 60_000L)
        (container.logRepository as? InMemoryNetworkLogRepository)
            ?.pruneOlderThan(cutoffMillis = cutoffMillis)
        (container.eventRepository as? InMemoryTraceEventRepository)
            ?.pruneOlderThan(cutoffMillis = cutoffMillis)
    }

    /**
     * Releases platform hooks and long-running services to avoid leaks when re-initializing.
     * Useful for tests and host apps that need explicit teardown.
     */
    fun shutdown(clearData: Boolean = false) {
        anrWatchdog?.stop()
        anrWatchdog = null
        crashHandler?.uninstall()
        crashHandler = null
        container.notificationService?.stop()
        container.notificationService = null
        unregisterAutoPermissionRequester()
        ActivityLifecycleTracker.uninstall()
        notificationPermissionRequested.set(false)
        application = null
        if (clearData) {
            clearAll()
        }
    }

    private fun registerAutoPermissionRequester(appContext: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (!notificationsEnabled) return
        if (!config.autoRequestNotificationPermission) return
        if (permissionLifecycleCallbacks != null) return
        val app = application ?: (appContext as? Application) ?: return
        val callbacks = object : Application.ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
            override fun onActivityStarted(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivityStopped(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit

            override fun onActivityResumed(activity: Activity) {
                if (!notificationsEnabled) return
                if (hasNotificationPermission(context = activity)) return
                if (!notificationPermissionRequested.compareAndSet(false, true)) return
                requestNotificationPermission(activity = activity)
            }
        }
        app.registerActivityLifecycleCallbacks(callbacks)
        permissionLifecycleCallbacks = callbacks
    }

    private fun unregisterAutoPermissionRequester() {
        val callbacks = permissionLifecycleCallbacks ?: return
        permissionLifecycleCallbacks = null
        application?.unregisterActivityLifecycleCallbacks(callbacks)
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
        simulationModeProvider = { container.settingsRepository.settings.value.networkSimulationMode },
        // Store raw headers in encrypted local storage so Settings → Redact Sensitive Headers
        // toggles masking live across both previous and new requests.
        redactHeadersProvider = { false },
    )

    fun logEvent(
        title: String,
        subtitle: String = "",
        meta: String = "Analytics",
        details: String? = null
    ) {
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

    fun logAnr(
        title: String,
        blockedMs: Long? = null,
        subtitle: String = "",
        stackTrace: String? = null
    ) {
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

    /** Records a recomposition count for [name] to inspect stability inside Device Studio. */
    fun trackRecomposition(name: String, tag: String = "") {
        if (!config.enabled) return
        RecompositionTracker.record(name = name, tag = tag)
        val clean = name.trim()
        if (isComposeScreenName(clean) && clean != lastTrackedScreenName) {
            val now = System.currentTimeMillis()
            val prev = lastTrackedScreenName
            val prevAt = lastTrackedScreenAtMs
            lastTrackedScreenName = clean
            lastTrackedScreenAtMs = now
            if (prev != null && prevAt > 0L) {
                com.apptrace.feature.lifecycle.tracker.ActivityLifecycleTracker.recordScreen(
                    name = prev,
                    event = "PAUSED",
                    durationMs = (now - prevAt).coerceAtLeast(0L),
                )
            }
            com.apptrace.feature.lifecycle.tracker.ActivityLifecycleTracker.recordScreen(
                name = clean,
                event = "RESUMED",
            )
        }
    }

    private fun isComposeScreenName(name: String): Boolean =
        name.endsWith("Screen") || name.endsWith("Page") || name.endsWith("Route") || name.endsWith("Tab")

    fun addMockRule(rule: MockRule) = container.mockRuleRepository.add(rule)
    fun toggleMockRule(id: String) = container.mockRuleRepository.toggle(id)
    fun removeMockRule(id: String) = container.mockRuleRepository.remove(id)
    fun registerDbTable(table: DbTable) = container.localDbRepository.upsertTable(table)
    fun clearDbTable(name: String) = container.localDbRepository.clearTableRows(name)

    fun clearAll() {
        container.logRepository.clear()
        container.eventRepository.clear()
        container.mockRuleRepository.clear()
        container.localDbRepository.clearAll()
        container.notificationService?.cancel()
    }

    /** Returns true if `POST_NOTIFICATIONS` is granted (or not required on API < 33). */
    fun hasNotificationPermission(context: Context): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun requestNotificationPermission(
        activity: Activity,
        requestCode: Int = NOTIFICATION_PERMISSION_REQUEST_CODE,
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            refreshNotification()
            return
        }
        if (hasNotificationPermission(context = activity)) {
            refreshNotification()
            return
        }
        activity.requestPermissions(
            arrayOf(Manifest.permission.POST_NOTIFICATIONS),
            requestCode and 0xFFFF,
        )
    }

    /** Re-posts or updates the live notification (call after the user grants notification permission). */
    fun refreshNotification() {
        container.notificationService?.refresh()
    }

    fun openAsBubble(context: Context, autoExpand: Boolean = true) {
        if (!hasNotificationPermission(context = context)) {
            val activity = context as? Activity
            if (activity != null) {
                requestNotificationPermission(activity = activity)
            }
            return
        }
        container.notificationService?.showBubble(autoExpand = autoExpand)
    }

    /** Launches the full-screen AppTrace Inspector Hub activity. */
    fun openInspector(context: Context) {
        context.startActivity(
            Intent(context, AppTraceInspectorActivity::class.java).addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP,
            ),
        )
    }

    /** Wraps your root Compose content with the draggable/resizable floating inspector bubble. */
    @Suppress("UNUSED_PARAMETER")
    @Composable
    fun Overlay(
        context: Context,
        title: String = stringResource(id = CoreUiR.string.apptrace_app_name),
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
                    config.autoRequestNotificationPermission &&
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

        // Render host content directly (single default OS Bubble — updated via AppTraceNotificationService)
        content()
    }
}
