package com.apptrace.feature.inspector.devtools

import java.io.File

data class AppFileEntry(
    val name: String,
    val absolutePath: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModifiedMillis: Long,
)

/**
 * Safe helper for browsing, previewing, and deleting files inside the host app's
 * private `cacheDir` and `filesDir`.
 */
object AppFileBrowser {
    fun listEntries(dir: File): List<AppFileEntry> {
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        return dir.listFiles().orEmpty()
            .sortedWith(compareByDescending<File> { it.isDirectory }.thenBy { it.name.lowercase() })
            .map { file ->
                AppFileEntry(
                    name = file.name,
                    absolutePath = file.absolutePath,
                    isDirectory = file.isDirectory,
                    sizeBytes = if (file.isDirectory) 0L else file.length(),
                    lastModifiedMillis = file.lastModified(),
                )
            }
    }

    fun readPreview(file: File, maxChars: Int = 4_000): String {
        if (!file.exists() || !file.isFile) return ""
        return runCatching {
            val content = file.readText(Charsets.UTF_8)
            if (content.length > maxChars) {
                content.take(maxChars) + "\n… (truncated, ${file.length()} bytes total)"
            } else {
                content
            }
        }.getOrElse { err -> "Unable to preview: ${err.message}" }
    }

    fun deleteEntry(file: File): Boolean = runCatching {
        if (file.isDirectory) file.deleteRecursively() else file.delete()
    }.getOrDefault(false)

    fun formatSize(bytes: Long): String = when {
        bytes >= 1_048_576L -> String.format(java.util.Locale.US, "%.1f MB", bytes / 1_048_576.0)
        bytes >= 1_024L -> String.format(java.util.Locale.US, "%.1f KB", bytes / 1_024.0)
        else -> "$bytes B"
    }
}
