package com.apptrace.feature.inspector.utils

import android.content.Context
import android.content.Intent
import com.apptrace.core.ui.common.AppTraceMessageBus
import androidx.core.content.FileProvider
import com.apptrace.core.common.utils.sanitizeExportFileName
import com.apptrace.core.ui.R
import java.io.File

private const val EXPORT_MAX_BYTES: Int = 25 * 1024 * 1024
private const val EXPORT_TTL_MILLIS: Long = 24 * 60 * 60 * 1000L

internal fun shareExportFile(
    context: Context,
    subject: String,
    fileName: String,
    mimeType: String,
    content: String,
) {
    runCatching {
        val dir = File(context.cacheDir, "apptrace_exports").apply { mkdirs() }
        cleanupOldExports(dir = dir)
        val contentBytes = content.toByteArray(charset = Charsets.UTF_8)
        require(value = contentBytes.size <= EXPORT_MAX_BYTES) {
            context.getString(
                R.string.apptrace_message_export_too_large,
                EXPORT_MAX_BYTES / (1024 * 1024),
            )
        }
        val safeName = sanitizeExportFileName(
            fileName = fileName,
            mimeType = mimeType,
        )
        val file = File(dir, safeName)
        file.writeBytes(array = contentBytes)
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
        AppTraceMessageBus.show(
            text = context.getString(
                R.string.apptrace_message_export_failed,
                err.message.orEmpty(),
            ),
            isLong = false,
        )
    }
}

private fun cleanupOldExports(dir: File) {
    val now = System.currentTimeMillis()
    dir.listFiles()?.forEach { file ->
        if (!file.isFile) return@forEach
        val age = now - file.lastModified()
        if (age > EXPORT_TTL_MILLIS) {
            file.delete()
        }
    }
}
