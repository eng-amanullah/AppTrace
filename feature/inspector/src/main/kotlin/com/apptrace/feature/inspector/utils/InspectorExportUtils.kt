package com.apptrace.feature.inspector.utils

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.content.FileProvider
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
        val file = File(dir, fileName)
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
        Toast.makeText(context, "Export failed: ${err.message}", Toast.LENGTH_SHORT).show()
    }
}
