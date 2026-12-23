package com.apptrace.feature.inspector.mvi

import com.apptrace.core.mvi.MviStore
import com.apptrace.domain.usecase.ClearDbTableUseCase
import com.apptrace.domain.usecase.ClearFeedUseCase
import com.apptrace.domain.usecase.ObserveInspectorSnapshotUseCase
import com.apptrace.domain.usecase.RemoveMockRuleUseCase
import com.apptrace.domain.usecase.SaveMockRuleUseCase
import com.apptrace.domain.usecase.ToggleMockRuleUseCase
import com.apptrace.domain.usecase.UpdateSettingsUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Clean MVI Store powering both the full Inspector Hub and the floating mini-inspector.
 */
class InspectorStore(
    observeSnapshot: ObserveInspectorSnapshotUseCase,
    private val clearFeedUseCase: ClearFeedUseCase,
    private val saveMockRuleUseCase: SaveMockRuleUseCase,
    private val toggleMockRuleUseCase: ToggleMockRuleUseCase,
    private val removeMockRuleUseCase: RemoveMockRuleUseCase,
    private val clearDbTableUseCase: ClearDbTableUseCase,
    private val updateSettingsUseCase: UpdateSettingsUseCase,
    private val onPauseChanged: (Boolean) -> Unit,
    private val isPausedInitial: Boolean = false,
    scope: CoroutineScope,
) : MviStore<InspectorIntent, InspectorState, InspectorEffect>(
    initialState = InspectorState(isPaused = isPausedInitial),
) {
    init {
        scope.launch {
            observeSnapshot().collect { snap ->
                reduce {
                    copy(
                        logs = snap.logs,
                        events = snap.events,
                        mockRules = snap.rules,
                        dbTables = snap.tables,
                        settings = snap.settings,
                    )
                }
            }
        }
    }

    override fun dispatch(intent: InspectorIntent) {
        when (intent) {
            is InspectorIntent.SelectHubTab -> reduce {
                copy(activeHubTab = intent.index)
            }
            is InspectorIntent.SelectFeedPage -> reduce {
                copy(
                    activeFeedPageIndex = intent.pageIndex.coerceIn(
                        minimumValue = 0,
                        maximumValue = InspectorState.FEED_PAGES.lastIndex,
                    ),
                )
            }
            is InspectorIntent.SelectHttpMethod -> reduce {
                copy(activeHttpMethod = intent.method)
            }
            is InspectorIntent.UpdateFeedSearch -> reduce {
                copy(feedSearch = intent.query)
            }
            is InspectorIntent.UpdateDbSearch -> reduce {
                copy(dbSearch = intent.query)
            }
            is InspectorIntent.ToggleDbReveal -> reduce {
                val next = if (intent.tableName in revealedTables) {
                    revealedTables - intent.tableName
                } else {
                    revealedTables + intent.tableName
                }
                copy(revealedTables = next)
            }
            is InspectorIntent.TogglePause -> {
                onPauseChanged(intent.paused)
                reduce { copy(isPaused = intent.paused) }
            }
            InspectorIntent.ClearFeed -> {
                clearFeedUseCase()
                reduce { copy(seenItemIds = emptySet()) }
                emitEffect(
                    effect = InspectorEffect.ShowMessage(message = InspectorUserMessage.FeedCleared),
                )
            }
            is InspectorIntent.AddMockRule -> {
                saveMockRuleUseCase(intent.rule)
                emitEffect(
                    effect = InspectorEffect.ShowMessage(message = InspectorUserMessage.MockRuleSaved),
                )
            }
            is InspectorIntent.ToggleMockRule -> toggleMockRuleUseCase(intent.id)
            is InspectorIntent.RemoveMockRule -> removeMockRuleUseCase(intent.id)
            is InspectorIntent.ClearDbTable -> clearDbTableUseCase(intent.name)
            is InspectorIntent.UpdateSettings -> updateSettingsUseCase(intent.transform)
            is InspectorIntent.OpenNetworkDetail -> reduce {
                copy(
                    selectedLog = intent.log,
                    selectedEvent = null,
                    seenItemIds = seenItemIds + "log_${intent.log.id}",
                )
            }
            is InspectorIntent.OpenEventDetail -> reduce {
                copy(
                    selectedEvent = intent.event,
                    selectedLog = null,
                    seenItemIds = seenItemIds + "ev_${intent.event.id}",
                )
            }
            InspectorIntent.CloseDetail -> reduce {
                copy(selectedLog = null, selectedEvent = null)
            }
            is InspectorIntent.OpenMockEditor -> reduce {
                copy(isMockEditorOpen = true, editingMockRule = intent.rule, mockEditorDraft = intent.draft)
            }
            InspectorIntent.CloseMockEditor -> reduce {
                copy(isMockEditorOpen = false, editingMockRule = null, mockEditorDraft = null)
            }
            is InspectorIntent.CopyText -> {
                emitEffect(
                    effect = InspectorEffect.CopyToClipboard(
                        label = intent.label,
                        text = intent.text,
                    ),
                )
                emitEffect(
                    effect = InspectorEffect.ShowMessage(
                        message = InspectorUserMessage.Copied(label = intent.label),
                    ),
                )
            }
            is InspectorIntent.ShareText -> emitEffect(
                effect = InspectorEffect.SharePlainText(
                    subject = intent.subject,
                    text = intent.text,
                ),
            )
            is InspectorIntent.ShareFile -> emitEffect(
                effect = InspectorEffect.ShareFileContent(
                    subject = intent.subject,
                    fileName = intent.fileName,
                    mimeType = intent.mimeType,
                    content = intent.content,
                ),
            )
        }
    }
}
