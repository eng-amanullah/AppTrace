package com.apptrace.core.ui.utils

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import com.apptrace.core.format.AppTraceFormat
import com.apptrace.core.ui.common.AppTraceMessageBus

/**
 * Copies [text] to the system clipboard up to whatever maximum size the device's Android
 * Binder IPC supports. If Android rejects it with `TransactionTooLargeException`, catches
 * it safely and shows a multi-line message instead of crashing.
 */
fun safeCopyToClipboard(
    context: Context,
    label: String,
    text: String,
    showSuccessToast: Boolean = false,
): Boolean {
    val cm =
        context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return false
    return runCatching {
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        if (showSuccessToast) {
            AppTraceMessageBus.show(text = "Copied", isLong = false)
        }
        true
    }.onFailure {
        val sizeLabel = AppTraceFormat.bytes(size = text.length.toLong())
        AppTraceMessageBus.show(
            text = "Too large for clipboard ($sizeLabel). Android rejected this size.",
            isLong = true,
        )
    }.getOrDefault(defaultValue = false)
}

/**
 * Shares plain [text] via `ACTION_SEND` up to whatever maximum size the device's Android
 * Binder IPC supports. Catches `TransactionTooLargeException` safely instead of crashing.
 */
fun safeSharePlainText(
    context: Context,
    subject: String,
    text: String,
): Boolean {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    return runCatching {
        context.startActivity(Intent.createChooser(intent, subject))
        true
    }.onFailure {
        val sizeLabel = AppTraceFormat.bytes(size = text.length.toLong())
        AppTraceMessageBus.show(
            text = "Too large to share as plain text ($sizeLabel). Use Share as File instead.",
            isLong = true,
        )
    }.getOrDefault(defaultValue = false)
}
