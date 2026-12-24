package com.apptrace.logcat.utils

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.atomic.AtomicLong

/**
 * Process-scoped in-memory buffer for the active Device Studio Logcat session.
 * Survives tab switches and app minimization; cleared only when the user taps Clear
 * or leaves Device Studio via Back.
 */
object LogcatBuffer {
    private val scope = CoroutineScope(context = SupervisorJob() + Dispatchers.IO)
    private val nextId = AtomicLong(1L)
    private val _entries = MutableStateFlow<List<LogcatEntry>>(value = emptyList())
    val entries: StateFlow<List<LogcatEntry>> = _entries.asStateFlow()

    private var activePid: Int? = null
    private var readerJob: Job? = null
    private var process: Process? = null

    fun start(pid: Int) {
        if (readerJob?.isActive == true && activePid == pid) return
        stop()
        activePid = pid
        readerJob = scope.launch {
            runCatching {
                val proc = ProcessBuilder(
                    "logcat",
                    "-v",
                    "time",
                    "-T",
                    "500",
                    "--pid=$pid",
                ).redirectErrorStream(true).start()
                process = proc
                BufferedReader(InputStreamReader(proc.inputStream)).use { reader ->
                    while (isActive) {
                        val line = reader.readLine() ?: break
                        val parsed = LogcatParser.parseLine(
                            id = nextId.getAndIncrement(),
                            line = line,
                            targetPid = pid,
                        )
                        if (parsed != null && !LogcatParser.isSystemNoise(entry = parsed)) {
                            val current = _entries.value
                            val updated = buildList(
                                capacity = (current.size + 1).coerceAtMost(LogcatParser.MAX_LINES),
                            ) {
                                add(parsed)
                                val takeCount = (LogcatParser.MAX_LINES - 1).coerceAtMost(current.size)
                                for (i in 0 until takeCount) {
                                    add(current[i])
                                }
                            }
                            _entries.value = updated
                        }
                    }
                }
            }
        }
    }

    fun clear() {
        _entries.value = emptyList()
    }

    fun stopAndClear() {
        stop()
        clear()
    }

    private fun stop() {
        readerJob?.cancel()
        readerJob = null
        activePid = null
        runCatching { process?.destroy() }
        process = null
    }
}
