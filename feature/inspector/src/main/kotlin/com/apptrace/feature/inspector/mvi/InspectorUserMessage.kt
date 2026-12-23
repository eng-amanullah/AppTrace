package com.apptrace.feature.inspector.mvi

sealed interface InspectorUserMessage {
    data object FeedCleared : InspectorUserMessage
    data object MockRuleSaved : InspectorUserMessage
    data class Copied(val label: String) : InspectorUserMessage
}
