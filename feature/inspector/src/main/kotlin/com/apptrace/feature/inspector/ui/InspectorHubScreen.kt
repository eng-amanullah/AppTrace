package com.apptrace.feature.inspector.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TextSnippet
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Troubleshoot
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.apptrace.core.ui.R
import com.apptrace.core.ui.common.ClearFeedConfirmSheet
import com.apptrace.core.ui.common.CommonActionSheet
import com.apptrace.core.ui.common.CommonScaffold
import com.apptrace.core.ui.common.CommonSheetAction
import com.apptrace.core.ui.theme.AppTracePalette
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.AppTraceTone
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.domain.export.HarFormatter
import com.apptrace.domain.model.MockRule
import com.apptrace.domain.model.NetworkLog
import com.apptrace.domain.model.TraceEvent
import com.apptrace.feature.inspector.mvi.InspectorEffect
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.mvi.InspectorState
import com.apptrace.feature.inspector.mvi.InspectorStore
import com.apptrace.core.ui.components.AppTraceToneBadge
import kotlinx.coroutines.launch
import java.io.File

typealias HubTabContent = @Composable (
    state: InspectorState,
    palette: AppTracePalette,
    onIntent: (InspectorIntent) -> Unit,
) -> Unit

typealias NetworkDetailContent = @Composable (
    log: NetworkLog,
    mockRules: List<MockRule>,
    palette: AppTracePalette,
    onIntent: (InspectorIntent) -> Unit,
) -> Unit

typealias EventDetailContent = @Composable (
    event: TraceEvent,
    palette: AppTracePalette,
    onIntent: (InspectorIntent) -> Unit,
) -> Unit

/**
 * Full-screen Compose Inspector Hub with 4 pluggable tab modules (`Feed`, `Mocks`, `DB`,
 * `Settings`), live domain subtitle, bottom-sheet export options, and pluggable detail navigation.
 */
@Composable
fun InspectorHubScreen(
    store: InspectorStore,
    title: String = "AppTrace",
    showSettingsTab: Boolean = true,
    feedTab: HubTabContent? = InspectorActivityHolder.feedTab,
    mocksTab: HubTabContent? = InspectorActivityHolder.mocksTab,
    dbTab: HubTabContent? = InspectorActivityHolder.dbTab,
    settingsTab: HubTabContent? = InspectorActivityHolder.settingsTab,
    networkDetail: NetworkDetailContent? = InspectorActivityHolder.networkDetail,
    eventDetail: EventDetailContent? = InspectorActivityHolder.eventDetail,
) {
    val state by store.state.collectAsState()
    val context = LocalContext.current
    var showExportSheet by remember { mutableStateOf(false) }
    var showClearConfirmSheet by remember { mutableStateOf(false) }

    LaunchedEffect(store) {
        store.effects.collect { effect ->
            when (effect) {
                is InspectorEffect.ShowMessage -> Toast.makeText(
                    context,
                    effect.message,
                    Toast.LENGTH_SHORT
                ).show()

                is InspectorEffect.CopyToClipboard -> {
                    val cm =
                        context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText(effect.label, effect.text))
                }

                is InspectorEffect.SharePlainText -> {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, effect.subject)
                        putExtra(Intent.EXTRA_TEXT, effect.text)
                    }
                    context.startActivity(Intent.createChooser(intent, effect.subject))
                }

                is InspectorEffect.ShareFileContent -> {
                    shareExportFile(
                        context = context,
                        subject = effect.subject,
                        fileName = effect.fileName,
                        mimeType = effect.mimeType,
                        content = effect.content,
                    )
                }
            }
        }
    }

    AppTraceTheme(themeMode = state.settings.themeMode) {
        val palette = LocalAppTracePalette.current

        val selectedLog = state.selectedLog
        val selectedEvent = state.selectedEvent
        if (selectedLog != null) {
            networkDetail?.invoke(selectedLog, state.mockRules, palette, store::dispatch)
            return@AppTraceTheme
        }
        if (selectedEvent != null) {
            eventDetail?.invoke(selectedEvent, palette, store::dispatch)
            return@AppTraceTheme
        }

        val tabCount = if (showSettingsTab) 4 else 3
        val clampedTab = state.activeHubTab.coerceIn(0, tabCount - 1)
        val hubPagerState = rememberPagerState(initialPage = clampedTab, pageCount = { tabCount })
        val scope = rememberCoroutineScope()

        LaunchedEffect(hubPagerState.settledPage) {
            if (hubPagerState.settledPage != state.activeHubTab) {
                store.dispatch(InspectorIntent.SelectHubTab(hubPagerState.settledPage))
            }
        }
        LaunchedEffect(clampedTab) {
            if (hubPagerState.settledPage != clampedTab && !hubPagerState.isScrollInProgress) {
                hubPagerState.scrollToPage(clampedTab)
            }
        }

        CommonScaffold(
            title = title,
            palette = palette,
            titleLeading = {
                Image(
                    painter = painterResource(R.drawable.ic_apptrace_logo),
                    contentDescription = title,
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(7.dp)),
                )
            },
            titleBadge = {
                AppTraceToneBadge(
                    label = if (state.isPaused) stringResource(R.string.apptrace_paused) else stringResource(
                        R.string.apptrace_live
                    ),
                    tone = if (state.isPaused) AppTraceTone.WARNING else AppTraceTone.SUCCESS,
                    palette = palette,
                )
            },
            actions = {
                val canShareSession = state.logs.isNotEmpty() || state.events.isNotEmpty()
                IconButton(
                    onClick = { showExportSheet = true },
                    enabled = canShareSession,
                ) {
                    Icon(
                        Icons.Rounded.Share,
                        contentDescription = "Export",
                        tint = palette.onSurfaceVariant.copy(alpha = if (canShareSession) 1f else 0.35f),
                    )
                }
                IconButton(onClick = { store.dispatch(InspectorIntent.TogglePause(!state.isPaused)) }) {
                    Icon(
                        if (state.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        contentDescription = "Pause or resume",
                        tint = palette.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = {
                        if (state.settings.confirmBeforeClear) {
                            showClearConfirmSheet = true
                        } else {
                            store.dispatch(InspectorIntent.ClearFeed)
                        }
                    },
                    enabled = canShareSession,
                ) {
                    Icon(
                        Icons.Rounded.DeleteSweep,
                        contentDescription = "Clear",
                        tint = palette.onSurfaceVariant.copy(alpha = if (canShareSession) 1f else 0.35f),
                    )
                }
            },
            bottomBar = {
                NavigationBar(containerColor = palette.surface) {
                    NavigationBarItem(
                        selected = hubPagerState.currentPage == 0,
                        onClick = {
                            store.dispatch(InspectorIntent.SelectHubTab(0))
                            scope.launch { hubPagerState.scrollToPage(0) }
                        },
                        icon = { Icon(Icons.Rounded.Troubleshoot, contentDescription = null) },
                        label = { Text(stringResource(R.string.apptrace_tab_feed)) },
                    )
                    NavigationBarItem(
                        selected = hubPagerState.currentPage == 1,
                        onClick = {
                            store.dispatch(InspectorIntent.SelectHubTab(1))
                            scope.launch { hubPagerState.scrollToPage(1) }
                        },
                        icon = { Icon(Icons.Rounded.DataObject, contentDescription = null) },
                        label = { Text(stringResource(R.string.apptrace_tab_mocks)) },
                    )
                    NavigationBarItem(
                        selected = hubPagerState.currentPage == 2,
                        onClick = {
                            store.dispatch(InspectorIntent.SelectHubTab(2))
                            scope.launch { hubPagerState.scrollToPage(2) }
                        },
                        icon = { Icon(Icons.Rounded.Storage, contentDescription = null) },
                        label = { Text(stringResource(R.string.apptrace_tab_db)) },
                    )
                    if (showSettingsTab) {
                        NavigationBarItem(
                            selected = hubPagerState.currentPage == 3,
                            onClick = {
                                store.dispatch(InspectorIntent.SelectHubTab(3))
                                scope.launch { hubPagerState.scrollToPage(3) }
                            },
                            icon = { Icon(Icons.Rounded.Tune, contentDescription = null) },
                            label = { Text(stringResource(R.string.apptrace_tab_settings)) },
                        )
                    }
                }
            },
        ) { innerPadding ->
            HorizontalPager(
                state = hubPagerState,
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.background)
                    .padding(innerPadding),
            ) { page ->
                when (page) {
                    0 -> feedTab?.invoke(state, palette, store::dispatch)
                    1 -> mocksTab?.invoke(state, palette, store::dispatch)
                    2 -> dbTab?.invoke(state, palette, store::dispatch)
                    else -> settingsTab?.invoke(state, palette, store::dispatch)
                }
            }
        }

        if (showClearConfirmSheet) {
            ClearFeedConfirmSheet(
                apiCount = state.logs.size,
                eventCount = state.events.size,
                palette = palette,
                onDismiss = { showClearConfirmSheet = false },
                onConfirmClear = { dontAskAgain ->
                    if (dontAskAgain) {
                        store.dispatch(InspectorIntent.UpdateSettings { it.copy(confirmBeforeClear = false) })
                    }
                    store.dispatch(InspectorIntent.ClearFeed)
                    showClearConfirmSheet = false
                },
            )
        }

        if (showExportSheet) {
            CommonActionSheet(
                title = "Export Session",
                subtitle = "${state.logs.size} API calls · ${state.events.size} events",
                palette = palette,
                onDismissRequest = { showExportSheet = false },
                actions = listOf(
                    CommonSheetAction(
                        title = "Share as text",
                        subtitle = "QA summary of failed requests, crashes, and ANRs",
                        icon = Icons.AutoMirrored.Rounded.TextSnippet,
                        tint = palette.primary,
                        onClick = {
                            val summary = HarFormatter.toQaSummary(state.logs, state.events)
                            store.dispatch(
                                InspectorIntent.ShareText(
                                    "AppTrace QA Summary",
                                    summary
                                )
                            )
                        },
                    ),
                    CommonSheetAction(
                        title = "Share as file",
                        subtitle = "Export full session summary as .txt file",
                        icon = Icons.Rounded.Description,
                        tint = palette.success,
                        onClick = {
                            val text = buildString {
                                appendLine(HarFormatter.toQaSummary(state.logs, state.events))
                                appendLine("\n\n=== Captured Requests ===")
                                state.logs.forEach {
                                    appendLine("\n----------------------------------------")
                                    appendLine(it.toShareText())
                                }
                            }
                            store.dispatch(
                                InspectorIntent.ShareFile(
                                    subject = "AppTrace Session Log",
                                    fileName = "apptrace_session_${System.currentTimeMillis()}.txt",
                                    mimeType = "text/plain",
                                    content = text,
                                ),
                            )
                        },
                    ),
                    CommonSheetAction(
                        title = "Share as .har file",
                        subtitle = if (state.logs.isEmpty()) "No HTTP traffic captured yet" else "Export all HTTP traffic in HAR 1.2 format",
                        icon = Icons.Rounded.DataObject,
                        tint = palette.warning,
                        enabled = state.logs.isNotEmpty(),
                        onClick = {
                            val har = HarFormatter.toHar(state.logs)
                            store.dispatch(
                                InspectorIntent.ShareFile(
                                    subject = "AppTrace HAR Archive",
                                    fileName = "apptrace_session_${System.currentTimeMillis()}.har",
                                    mimeType = "application/json",
                                    content = har,
                                ),
                            )
                        },
                    ),
                ),
            )
        }
    }
}

private fun shareExportFile(
    context: Context,
    subject: String,
    fileName: String,
    mimeType: String,
    content: String,
) {
    runCatching {
        val dir = File(context.cacheDir, "apptrace_exports").apply { mkdirs() }
        val file = File(dir, fileName)
        file.writeText(content)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.apptrace.fileprovider",
            file,
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, subject))
    }.onFailure { err ->
        Toast.makeText(context, "Export failed: ${err.message}", Toast.LENGTH_SHORT).show()
    }
}

/**
 * Host activity launched from the persistent notification or `AppTrace.openInspector(context)`.
 */
class AppTraceInspectorActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val store = InspectorActivityHolder.storeProvider?.invoke()
        val fromBubble = intent?.getBooleanExtra("apptrace_from_bubble", false) == true
        setContent {
            if (store != null) {
                val state by store.state.collectAsState()
                AppTraceTheme(themeMode = state.settings.themeMode) {
                    val palette = LocalAppTracePalette.current
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(palette.background),
                    ) {
                        InspectorHubScreen(
                            store = store,
                            showSettingsTab = !fromBubble,
                        )
                    }
                }
            }
        }
    }
}

/** Lightweight DI bridge keeping `:feature` decoupled from `:apptrace` and individual tab modules. */
object InspectorActivityHolder {
    var storeProvider: (() -> InspectorStore)? = null
    var domainProvider: (() -> String)? = null
    var feedTab: HubTabContent? = null
    var mocksTab: HubTabContent? = null
    var dbTab: HubTabContent? = null
    var settingsTab: HubTabContent? = null
    var networkDetail: NetworkDetailContent? = null
    var eventDetail: EventDetailContent? = null
}

@Preview(name = "Inspector Hub — Light", showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun InspectorHubScreenLightPreview() {
    val store = remember { PreviewSampleData.createFakeStore(com.apptrace.domain.model.AppTraceThemeMode.LIGHT) }
    InspectorHubScreen(store = store)
}

@Preview(name = "Inspector Hub — Dark", showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun InspectorHubScreenDarkPreview() {
    val store = remember { PreviewSampleData.createFakeStore(com.apptrace.domain.model.AppTraceThemeMode.DARK) }
    InspectorHubScreen(store = store)
}
