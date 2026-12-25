package com.apptrace.feature.inspector.devtools

import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Build
import java.util.Locale

data class DeviceEnvSnapshot(
    val entries: List<Pair<String, String>>,
) {
    fun toReportText(): String = buildString {
        appendLine("## AppTrace Device Report")
        entries.forEach { (k, v) ->
            appendLine("- **$k:** $v")
        }
    }.trimEnd()
}

/**
 * Collects host app, device, OS, display, locale, and JVM memory info for
 * quick on-device inspection and bug-report copy/paste.
 */
object DeviceInfoCollector {
    fun collect(context: Context): DeviceEnvSnapshot {
        val pkg = context.packageName
        val pkgInfo = runCatching { context.packageManager.getPackageInfo(pkg, 0) }.getOrNull()
        val versionName = pkgInfo?.versionName ?: "unknown"
        val versionCode = if (pkgInfo == null) {
            "unknown"
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pkgInfo.longVersionCode.toString()
        } else {
            @Suppress("DEPRECATION")
            pkgInfo.versionCode.toString()
        }
        val isDebuggable = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        val dm = context.resources.displayMetrics
        val widthDp = if (dm.density > 0f) (dm.widthPixels / dm.density).toInt() else 0
        val heightDp = if (dm.density > 0f) (dm.heightPixels / dm.density).toInt() else 0
        val rt = Runtime.getRuntime()
        val usedMb = (rt.totalMemory() - rt.freeMemory()) / (1024L * 1024L)
        val maxMb = rt.maxMemory() / (1024L * 1024L)

        return DeviceEnvSnapshot(
            entries = listOf(
                "Package" to pkg,
                "Version" to "$versionName ($versionCode)",
                "Debuggable" to isDebuggable.toString(),
                "Device" to "${Build.MANUFACTURER} ${Build.MODEL}",
                "Android" to "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
                "Screen" to "${dm.widthPixels}x${dm.heightPixels}px (${widthDp}x${heightDp}dp, ${dm.densityDpi}dpi)",
                "Locale" to Locale.getDefault().toLanguageTag(),
                "JVM Heap" to "${usedMb} MB / ${maxMb} MB",
            ),
        )
    }

    /** Formats a validated deeplink URI string or returns `null` when blank/invalid. */
    fun normalizeDeeplink(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || !trimmed.contains("://")) return null
        return trimmed
    }
}
