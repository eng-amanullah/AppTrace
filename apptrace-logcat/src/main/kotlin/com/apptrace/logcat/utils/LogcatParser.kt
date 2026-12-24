package com.apptrace.logcat.utils

data class LogcatEntry(
    val id: Long,
    val timestamp: String,
    val level: String,
    val tag: String,
    val message: String,
    val raw: String,
    val pid: Int? = null,
)

object LogcatParser {
    const val MAX_LINES = 500
    val LEVELS = listOf("ALL", "D", "I", "W", "E")

    private val timeRegex = Regex(
        pattern = """^(\d{2}-\d{2}\s+\d{2}:\d{2}:\d{2}\.\d{3})\s+([VDIWEAF])/(.+?)\s*\(\s*(\d+)\):\s*(.*)$""",
    )

    private val systemNoiseExactTags = setOf(
        "Activity",
        "ActivityThread",
        "AppScoutStateMachine",
        "AssetManager",
        "AutofillManager",
        "BLASTBufferQueue",
        "Binder",
        "BpBinder",
        "BufferQueueConsumer",
        "BufferQueueProducer",
        "Choreographer",
        "CompatChangeReporter",
        "ComputilityLevel",
        "Configuration",
        "ContentCatcher",
        "ContentCatcherManager",
        "DecorView",
        "DecorViewImmersiveImpl",
        "DesktopModeFlags",
        "DisplayEventReceiver",
        "DisplayManager",
        "EGL_emulation",
        "ForceDark",
        "GraphicsEnvironment",
        "HWUI",
        "HandWritingStubImpl",
        "ImeTracker",
        "InputEventReceiver",
        "InputMethodManager",
        "InsetsAnimationCtrlImpl",
        "InsetsController",
        "InsetsSource",
        "InteractionJankMonitor",
        "Interceptor_Catcher",
        "LB",
        "MIUIInput",
        "MiInputConsumer",
        "MiuiMultiWindowUtils",
        "NativeTurboSchedManagerJni",
        "OpenGLRenderer",
        "PowerHalMgrImpl",
        "ProfileInstaller",
        "ResourceType",
        "Resources",
        "ScrollIdentify",
        "SettingTrigger",
        "Surface",
        "ViewContentFactory",
        "ViewRootImpl",
        "ViewRootImplStubImpl",
        "WindowOnBackDispatcher",
        "WmSystemUiDebug",
        "ashmem",
        "libc",
        "libEGL",
        "nativeloader",
    )

    private val systemNoisePrefixes = listOf(
        "VRI[",
        "ViewRootImpl",
        "BLASTBufferQueue",
        "BufferQueue",
        "Gralloc",
        "Adreno",
        "mali",
        "MIUI",
        "Miui",
        "PowerHal",
        "NativeTurboSched",
        "Insets",
        "DecorView",
        "ContentCatcher",
        "HandWriting",
        "WindowOnBack",
        "studio.",
    )

    private val artNoiseMessagePrefixes = listOf(
        "hiddenapi:",
        "Redefining intrinsic method",
        "Suspending all threads",
        "Background concurrent",
        "Explicit concurrent",
        "AssetManager2(",
        "Compiler allocated",
        "Late-enabling -Xcheck:jni",
        "Using CollectorType",
    )

    /**
     * Returns true for noisy Android OS / OEM framework tags emitted inside the host
     * app's own PID (e.g. `ViewRootImplStubImpl`, `MIUIInput`, `InsetsController`, `HWUI`,
     * `AppScoutStateMachine`, `studio.deploy`).
     */
    fun isSystemNoiseTag(tag: String): Boolean {
        if (tag in systemNoiseExactTags) return true
        return systemNoisePrefixes.any { prefix -> tag.startsWith(prefix = prefix) }
    }

    /**
     * Returns true for ART / VM / framework noise entries (tag or message) emitted inside
     * the host app's own PID.
     */
    fun isSystemNoise(entry: LogcatEntry): Boolean {
        if (isSystemNoiseTag(tag = entry.tag)) return true
        val msg = entry.message
        if (artNoiseMessagePrefixes.any { prefix -> msg.startsWith(prefix = prefix) }) return true
        if (msg.contains(other = "failed lock verification")) return true
        return false
    }

    fun parseLine(
        id: Long,
        line: String,
        targetPid: Int? = null,
    ): LogcatEntry? {
        val trimmed = line.trimEnd()
        if (trimmed.isEmpty() || trimmed.startsWith(prefix = "---------")) return null
        val match = timeRegex.matchEntire(input = trimmed)
        return if (match != null) {
            val parsedPid = match.groupValues[4].toIntOrNull()
            if (targetPid != null && parsedPid != targetPid) return null
            LogcatEntry(
                id = id,
                timestamp = match.groupValues[1].substringAfter(delimiter = ' '),
                level = match.groupValues[2],
                tag = match.groupValues[3].trim(),
                message = match.groupValues[5],
                raw = trimmed,
                pid = parsedPid,
            )
        } else {
            if (targetPid != null) return null
            LogcatEntry(
                id = id,
                timestamp = "",
                level = "D",
                tag = "Logcat",
                message = trimmed,
                raw = trimmed,
            )
        }
    }
}
