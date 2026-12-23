package com.apptrace.feature.inspector.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.apptrace.core.ui.R
import com.apptrace.core.ui.theme.AppTraceTheme
import com.apptrace.core.ui.theme.LocalAppTracePalette
import com.apptrace.core.ui.theme.ProvideAppTraceLanguage
import com.apptrace.feature.inspector.mvi.InspectorEffect
import com.apptrace.feature.inspector.mvi.InspectorStore
import com.apptrace.feature.inspector.mvi.InspectorUserMessage
import com.apptrace.feature.inspector.utils.EventDetailContent
import com.apptrace.feature.inspector.utils.HubTabContent
import com.apptrace.feature.inspector.utils.InspectorActivityHolder
import com.apptrace.feature.inspector.utils.MockEditorContent
import com.apptrace.feature.inspector.utils.NetworkDetailContent
import com.apptrace.feature.inspector.utils.shareExportFile

/**
 * Stateful Route for the Inspector Hub.
 * Owns [InspectorHubViewModel], collects [InspectorStore] effects, handles detail navigation,
 * and delegates pure UI rendering to [InspectorHubContent].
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
    mockEditor: MockEditorContent? = InspectorActivityHolder.mockEditor,
    viewModel: InspectorHubViewModel = viewModel(),
) {
    val state by store.state.collectAsState()
    val hubState by viewModel.state.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(key1 = store) {
        store.effects.collect { effect ->
            when (effect) {
                is InspectorEffect.ShowMessage -> Toast.makeText(
                    context,
                    when (val message = effect.message) {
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
                    Toast.LENGTH_SHORT,
                ).show()

                is InspectorEffect.CopyToClipboard -> {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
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

    ProvideAppTraceLanguage(language = state.settings.language) {
        AppTraceTheme(themeMode = state.settings.themeMode) {
            val palette = LocalAppTracePalette.current

            val selectedLog = state.selectedLog
            val selectedEvent = state.selectedEvent
            if (state.isMockEditorOpen) {
                mockEditor?.invoke(state.editingMockRule, state.mockEditorDraft, palette, store::dispatch)
                return@AppTraceTheme
            }
            if (selectedLog != null) {
                networkDetail?.invoke(
                    selectedLog,
                    state.mockRules,
                    state.settings.interfaceMode,
                    palette,
                    store::dispatch,
                )
                return@AppTraceTheme
            }
            if (selectedEvent != null) {
                eventDetail?.invoke(selectedEvent, palette, store::dispatch)
                return@AppTraceTheme
            }

            InspectorHubContent(
                state = state,
                hubState = hubState,
                title = title,
                showSettingsTab = showSettingsTab,
                palette = palette,
                feedTab = feedTab,
                mocksTab = mocksTab,
                dbTab = dbTab,
                settingsTab = settingsTab,
                onEvent = viewModel::onEvent,
                onIntent = store::dispatch,
            )
        }
    }
}
