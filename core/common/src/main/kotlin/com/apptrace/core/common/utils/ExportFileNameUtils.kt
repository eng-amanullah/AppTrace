package com.apptrace.core.common.utils

import com.apptrace.core.common.extensions.containsIgnoreCase

import com.apptrace.core.common.extensions.safeFileSlug
import java.util.Locale

private val AllowedExportExtensions = setOf(
    "txt",
    "har",
    "json",
    "log",
    "csv",
)

fun sanitizeExportFileName(
    fileName: String,
    mimeType: String,
    fallbackBase: String = "apptrace_export",
): String {
    val extFromName = fileName.substringAfterLast(delimiter = ".", missingDelimiterValue = "")
        .lowercase(locale = Locale.US)
    val resolvedExtension = when {
        extFromName in AllowedExportExtensions -> extFromName
        mimeType.containsIgnoreCase(other = "har") -> "har"
        mimeType.containsIgnoreCase(other = "json") -> "json"
        mimeType.containsIgnoreCase(other = "text") -> "txt"
        else -> "bin"
    }

    val baseRaw = fileName.substringBeforeLast(delimiter = ".", missingDelimiterValue = fileName)
    val base = baseRaw.safeFileSlug(maxLength = 60, fallback = fallbackBase)
    return "$base.$resolvedExtension"
}
