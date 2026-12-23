package com.apptrace.feature.inspector.mvi

import com.apptrace.core.mvi.MviEffect

sealed interface InspectorEffect : MviEffect {
    data class ShowMessage(val message: InspectorUserMessage) : InspectorEffect
    data class CopyToClipboard(val label: String, val text: String) : InspectorEffect
    data class SharePlainText(val subject: String, val text: String) : InspectorEffect
    data class ShareFileContent(
        val subject: String,
        val fileName: String,
        val mimeType: String,
        val content: String,
    ) : InspectorEffect
}
