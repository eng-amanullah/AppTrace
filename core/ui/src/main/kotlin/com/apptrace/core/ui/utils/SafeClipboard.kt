package com.apptrace.core.ui.utils

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import com.apptrace.core.format.AppTraceFormat
import com.apptrace.core.ui.common.AppTraceMessageBus

private const val MAX_BINDER_SAFE_CHARS = 250_000

/**
 * Copies [text] to the system clipboard without risking `TransactionTooLargeException`
 * on payloads that approach Android's ~1 MB Binder IPC limit.
 *
 * Returns `true` if copied successfully, `false` otherwise (a full multi-line message is shown).
 */
fun safeCopyToClipboard(
    context: Context,
    label: String,
    text: String,
    showSuccessToast: Boolean = false,
): Boolean {
    if (text.length > MAX_BINDER_SAFE_CHARS) {
        val sizeLabel = AppTraceFormat.bytes(size = text.length.toLong())
        AppTraceMessageBus.show(
            text = "Too large for clipboard ($sizeLabel). Android limits clipboard to ~1 MB.",
            isLong = true,
        )
        return false
    }
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return false
    return runCatching {
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        if (showSuccessToast) {
            AppTraceMessageBus.show(text = "Copied", isLong = false)
        }
        true
    }.onFailure {
        AppTraceMessageBus.show(
            text = "Too large for clipboard. Android limits clipboard to ~1 MB.",
            isLong = true,
        )
    }.getOrDefault(false)
}

/**
 * Shares plain [text] via `ACTION_SEND` without risking `TransactionTooLargeException`
 * on large payloads.
 *
 * Returns `true` if the chooser launched successfully, `false` otherwise.
 */
fun safeSharePlainText(
    context: Context,
    subject: String,
    text: String,
): Boolean {
    if (text.length > MAX_BINDER_SAFE_CHARS) {
        val sizeLabel = AppTraceFormat.bytes(size = text.length.toLong())
        AppTraceMessageBus.show(
            text = "Too large to share as plain text ($sizeLabel). Use Share as File instead.",
            isLong = true,
        )
        return false
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    return runCatching {
        context.startActivity(Intent.createChooser(intent, subject))
        true
    }.onFailure {
        AppTraceMessageBus.show(
            text = "Unable to share: payload exceeds Android size limit.",
            isLong = true,
        )
    }.getOrDefault(false)
}
