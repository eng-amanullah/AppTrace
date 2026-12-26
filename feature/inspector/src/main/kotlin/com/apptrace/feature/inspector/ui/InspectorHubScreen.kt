package com.apptrace.feature.inspector.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import com.apptrace.core.ui.common.AppTraceMessageBus
import com.apptrace.core.ui.common.AppTraceMessageHost
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.core.ui.theme.ProvideAppTraceLanguage
import com.apptrace.feature.inspector.mvi.InspectorEffect
import com.apptrace.feature.inspector.mvi.InspectorStore
import com.apptrace.feature.inspector.mvi.InspectorUserMessage
import com.apptrace.feature.inspector.mvi.InspectorIntent
import com.apptrace.feature.inspector.navigation.EventDetailRoute
import com.apptrace.feature.inspector.navigation.InspectorRoute
import com.apptrace.feature.inspector.navigation.InspectorRouteRegistry
import com.apptrace.feature.inspector.navigation.NetworkDetailRoute
import com.apptrace.feature.inspector.utils.HubTabContent
import com.apptrace.feature.inspector.utils.InspectorActivityHolder
import com.apptrace.feature.inspector.utils.shareExportFile

/**
 * Stateful Route for the Inspector Hub.
 * Owns [InspectorHubViewModel], collects [InspectorStore] effects, handles detail navigation,
 * and delegates pure UI rendering to [InspectorHubContent].
 */
@Composable
fun InspectorHubScreen(
    store: InspectorStore,
    title: String = stringResource(id = R.string.apptrace_app_name),
    showSettingsTab: Boolean = true,
    isolateNavigation: Boolean = false,
    feedTab: HubTabContent? = InspectorActivityHolder.feedTab,
    mocksTab: HubTabContent? = InspectorActivityHolder.mocksTab,
    dbTab: HubTabContent? = InspectorActivityHolder.dbTab,
    curlTab: HubTabContent? = InspectorActivityHolder.curlTab,
    settingsTab: HubTabContent? = InspectorActivityHolder.settingsTab,
    routes: InspectorRouteRegistry = InspectorActivityHolder.routes,
    viewModel: InspectorHubViewModel = viewModel(),
) {
    val state by store.state.collectAsState()
    val hubState by viewModel.state.collectAsState()
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    // Isolated navigation state for the OS Bubble so it always starts on Activity
    // and never mirrors or mutates the full-screen AppTrace activity's tab or back stack.
    var localHubTab by remember { mutableIntStateOf(value = 0) }
    var localFeedPage by remember { mutableIntStateOf(value = 0) }
    var localDbTab by remember { mutableIntStateOf(value = 0) }
    var localRouteStack by remember { mutableStateOf<List<InspectorRoute>>(value = emptyList()) }

    val effectiveState = if (isolateNavigation) {
        state.copy(
            activeHubTab = localHubTab,
            activeFeedPageIndex = localFeedPage,
            activeDbTab = localDbTab,
            routeStack = localRouteStack,
        )
    } else {
        state
    }

    val dispatch: (InspectorIntent) -> Unit = { intent ->
        if (isolateNavigation) {
            when (intent) {
                is InspectorIntent.SelectHubTab -> localHubTab = intent.index
                is InspectorIntent.SelectFeedPage -> localFeedPage = intent.pageIndex
                is InspectorIntent.SelectDbTab -> localDbTab = intent.index
                is InspectorIntent.PushRoute -> localRouteStack = localRouteStack + intent.route
                InspectorIntent.PopRoute -> if (localRouteStack.isNotEmpty()) {
                    localRouteStack = localRouteStack.dropLast(n = 1)
                }
                is InspectorIntent.OpenNetworkDetail -> {
                    localRouteStack = localRouteStack + NetworkDetailRoute(log = intent.log)
                    store.dispatch(intent = InspectorIntent.MarkItemSeen(itemId = "log_${intent.log.id}"))
                }
                is InspectorIntent.OpenEventDetail -> {
                    localRouteStack = localRouteStack + EventDetailRoute(event = intent.event)
                    store.dispatch(intent = InspectorIntent.MarkItemSeen(itemId = "ev_${intent.event.id}"))
                }
                else -> store.dispatch(intent = intent)
            }
        } else {
            store.dispatch(intent = intent)
        }
    }

    BackHandler(enabled = effectiveState.currentRoute != null) {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        dispatch(InspectorIntent.PopRoute)
    }

    LaunchedEffect(
        key1 = effectiveState.currentRoute,
        key2 = effectiveState.activeHubTab,
        key3 = effectiveState.activeFeedPageIndex to effectiveState.activeDbTab,
    ) {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    LaunchedEffect(key1 = store) {
        store.effects.collect { effect ->
            when (effect) {
                is InspectorEffect.ShowMessage -> AppTraceMessageBus.show(
                    text = when (val message = effect.message) {
                        InspectorUserMessage.FeedCleared -> {
                            context.getString(R.string.apptrace_message_feed_cleared)
                        }

                        InspectorUserMessage.MockRuleSaved -> {
                            context.getString(R.string.apptrace_message_mock_rule_saved)
                        }

                        is InspectorUserMessage.Copied -> {
                            context.getString(
                                R.string.apptrace_message_copied_format,
                                message.label,
                            )
                        }
                    },
                    isLong = false,
                )

                is InspectorEffect.CopyToClipboard -> {
                    val copied = com.apptrace.core.ui.utils.safeCopyToClipboard(
                        context = context,
                        label = effect.label,
                        text = effect.text,
                    )
                    if (copied) {
                        AppTraceMessageBus.show(
                            text = context.getString(
                                R.string.apptrace_message_copied_format,
                                effect.label,
                            ),
                            isLong = false,
                        )
                    }
                }

                is InspectorEffect.SharePlainText -> {
                    com.apptrace.core.ui.utils.safeSharePlainText(
                        context = context,
                        subject = effect.subject,
                        text = effect.text,
                    )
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

    ProvideAppTraceLanguage(language = state.settings.language) {
        AppTraceTheme(themeMode = state.settings.themeMode) {
            val palette = LocalAppTracePalette.current

            Box(modifier = androidx.compose.ui.Modifier.fillMaxSize()) {
                val currentRoute = effectiveState.currentRoute
                if (currentRoute != null) {
                    routes.Render(
                        route = currentRoute,
                        state = effectiveState,
                        palette = palette,
                        onIntent = dispatch,
                    )
                } else {
                    InspectorHubContent(
                        state = effectiveState,
                        hubState = hubState,
                        title = title,
                        showSettingsTab = showSettingsTab,
                        palette = palette,
                        feedTab = feedTab,
                        mocksTab = mocksTab,
                        dbTab = dbTab,
                        curlTab = curlTab,
                        settingsTab = settingsTab,
                        onEvent = viewModel::onEvent,
                        onIntent = dispatch,
                    )
                }
                AppTraceMessageHost(palette = palette)
            }
        }
    }
}
