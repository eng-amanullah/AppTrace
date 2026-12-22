package com.apptrace.core.format

import com.apptrace.core.common.extensions.safeFileSlug
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Shared formatting helpers for duration, byte sizes, timestamps, and export filenames. */
object AppTraceFormat {
    fun duration(durationMs: Long?): String {
        if (durationMs == null) return "—"
        return if (durationMs < 1000) "${durationMs} ms"
        else String.format(Locale.US, "%.2f s", durationMs / 1000.0)
    }

    fun bytes(size: Long?): String {
        if (size == null || size <= 0) return "0 B"
        return when {
            size < 1024 -> "$size B"
            size < 1024 * 1024 -> String.format(Locale.US, "%.1f KB", size / 1024.0)
            else -> String.format(Locale.US, "%.2f MB", size / (1024.0 * 1024.0))
        }
    }

    fun time(epochMillis: Long): String {
        val fmt = SimpleDateFormat("HH:mm:ss", Locale.US)
        return fmt.format(Date(epochMillis))
    }

    fun fullDateTime(epochMillis: Long): String {
        val fmt = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss z", Locale.US)
        return fmt.format(Date(epochMillis))
    }

    fun safeFilename(prefix: String, extension: String): String {
        val clean = prefix.safeFileSlug()
        return "apptrace_${clean}_${System.currentTimeMillis()}.$extension"
    }
}
