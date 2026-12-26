package com.apptrace.feature.inspector.mvi

import com.apptrace.core.mvi.MviStore
import com.apptrace.feature.inspector.navigation.EventDetailRoute
import com.apptrace.feature.inspector.navigation.NetworkDetailRoute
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
    private val onPauseChanged: (paused: Boolean) -> Unit,
    private val isPausedInitial: Boolean = false,
    initialSeenItemIds: Set<String> = emptySet(),
    private val onSeenItemIdsChanged: ((Set<String>) -> Unit)? = null,
    private val onDeleteFeedItems: ((Set<String>, Set<String>) -> Unit)? = null,
    scope: CoroutineScope,
) : MviStore<InspectorIntent, InspectorState, InspectorEffect>(
    initialState = InspectorState(
        isPaused = isPausedInitial,
        seenItemIds = initialSeenItemIds,
    ),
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
                        isFeedLoading = snap.isFeedLoading,
                        isMocksLoading = snap.isMocksLoading,
                        isDbLoading = snap.isDbLoading,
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
            is InspectorIntent.SelectDbTab -> reduce {
                copy(activeDbTab = intent.index.coerceIn(minimumValue = 0, maximumValue = 1))
            }
            is InspectorIntent.SelectNetworkDetailTab -> reduce {
                copy(
                    networkDetailTabs = networkDetailTabs + (intent.logId to intent.tabIndex.coerceIn(minimumValue = 0, maximumValue = 3)),
                )
            }
            is InspectorIntent.SelectEventDetailTab -> reduce {
                copy(
                    eventDetailTabs = eventDetailTabs + (intent.eventId to intent.tabIndex.coerceIn(minimumValue = 0, maximumValue = 2)),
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
                onSeenItemIdsChanged?.invoke(emptySet())
                emitEffect(
                    effect = InspectorEffect.ShowMessage(message = InspectorUserMessage.FeedCleared),
                )
            }
            is InspectorIntent.DeleteFeedItems -> {
                onDeleteFeedItems?.invoke(intent.logIds, intent.eventIds)
                val removedKeys = intent.logIds.map { "log_$it" }.toSet() +
                    intent.eventIds.map { "ev_$it" }.toSet()
                if (removedKeys.isNotEmpty()) {
                    val updatedSeen = state.value.seenItemIds - removedKeys
                    reduce { copy(seenItemIds = updatedSeen) }
                    onSeenItemIdsChanged?.invoke(updatedSeen)
                }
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
            is InspectorIntent.OpenNetworkDetail -> {
                val updatedSeen = state.value.seenItemIds + "log_${intent.log.id}"
                reduce {
                    copy(
                        routeStack = routeStack + NetworkDetailRoute(log = intent.log),
                        seenItemIds = updatedSeen,
                    )
                }
                onSeenItemIdsChanged?.invoke(updatedSeen)
            }
            is InspectorIntent.OpenEventDetail -> {
                val updatedSeen = state.value.seenItemIds + "ev_${intent.event.id}"
                reduce {
                    copy(
                        routeStack = routeStack + EventDetailRoute(event = intent.event),
                        seenItemIds = updatedSeen,
                    )
                }
                onSeenItemIdsChanged?.invoke(updatedSeen)
            }
            is InspectorIntent.MarkItemSeen -> {
                if (intent.itemId !in state.value.seenItemIds) {
                    val updatedSeen = state.value.seenItemIds + intent.itemId
                    reduce { copy(seenItemIds = updatedSeen) }
                    onSeenItemIdsChanged?.invoke(updatedSeen)
                }
            }
            is InspectorIntent.PushRoute -> reduce {
                copy(routeStack = routeStack + intent.route)
            }
            InspectorIntent.PopRoute -> reduce {
                val popped = routeStack.lastOrNull()
                val nextNetworkTabs = if (popped is NetworkDetailRoute) {
                    networkDetailTabs - popped.log.id
                } else {
                    networkDetailTabs
                }
                val nextEventTabs = if (popped is EventDetailRoute) {
                    eventDetailTabs - popped.event.id
                } else {
                    eventDetailTabs
                }
                copy(
                    routeStack = routeStack.dropLast(n = 1),
                    networkDetailTabs = nextNetworkTabs,
                    eventDetailTabs = nextEventTabs,
                )
            }
            is InspectorIntent.CopyText -> {
                emitEffect(
                    effect = InspectorEffect.CopyToClipboard(
                        label = intent.label,
                        text = intent.text,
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
