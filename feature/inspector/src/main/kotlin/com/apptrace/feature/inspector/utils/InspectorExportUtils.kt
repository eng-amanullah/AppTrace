package com.apptrace.feature.inspector.utils

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.content.FileProvider
import com.apptrace.core.common.utils.sanitizeExportFileName
import com.apptrace.core.ui.R
import java.io.File

internal fun shareExportFile(
    context: Context,
    subject: String,
    fileName: String,
    mimeType: String,
    content: String,
) {
    runCatching {
        val dir = File(context.cacheDir, "apptrace_exports").apply { mkdirs() }
        val safeName = sanitizeExportFileName(
            fileName = fileName,
            mimeType = mimeType,
        )
        val file = File(dir, safeName)
        file.writeText(text = content)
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
        Toast.makeText(
            context,
            context.getString(
                R.string.apptrace_message_export_failed,
                err.message.orEmpty(),
            ),
            Toast.LENGTH_SHORT,
        ).show()
    }
}
