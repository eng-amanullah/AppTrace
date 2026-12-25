package com.apptrace.data.repository

import android.util.Log
import com.apptrace.domain.model.NetworkLog
import java.io.File

/**
 * Stores large HTTP request/response bodies in individual files under `network_bodies/`
 * so the main `network_logs.json` index stays tiny (metadata only) and loads instantly
 * alongside `trace_events.json`.
 */
internal object NetworkBodyStore {
    private const val TAG = "NetworkBodyStore"
    private const val DIR_NAME = "network_bodies"
    private val safeIdRegex = Regex("[^a-zA-Z0-9._-]")

    fun dirFor(indexFile: File): File = File(indexFile.parentFile, DIR_NAME)

    private fun bodyFile(dir: File, id: String, isRequest: Boolean): File {
        val safeId = id.replace(safeIdRegex, "_")
        val ext = if (isRequest) "req" else "res"
        return File(dir, "$safeId.$ext")
    }

    fun writeBodies(dir: File, log: NetworkLog) {
        val req = log.requestBody
        val res = log.responseBody
        if (req.isNullOrEmpty() && res.isNullOrEmpty()) return
        runCatching {
            dir.mkdirs()
            if (!req.isNullOrEmpty()) {
                writeAtomically(file = bodyFile(dir, log.id, isRequest = true), content = req)
            }
            if (!res.isNullOrEmpty()) {
                writeAtomically(file = bodyFile(dir, log.id, isRequest = false), content = res)
            }
        }.onFailure { err ->
            Log.w(TAG, "Failed to write bodies for ${log.id}: ${err.message}")
        }
    }

    fun readBody(dir: File, id: String, isRequest: Boolean): String? {
        val file = bodyFile(dir, id, isRequest = isRequest)
        if (!file.exists()) return null
        return runCatching { file.readText() }
            .onFailure { err ->
                Log.w(TAG, "Failed to read body ${file.name}: ${err.message}")
            }
            .getOrNull()
    }

    fun deleteBodies(dir: File, ids: Collection<String>) {
        if (!dir.exists() || ids.isEmpty()) return
        ids.forEach { id ->
            runCatching { bodyFile(dir, id, isRequest = true).delete() }
            runCatching { bodyFile(dir, id, isRequest = false).delete() }
        }
    }

    fun clearAll(dir: File) {
        if (!dir.exists()) return
        runCatching {
            dir.listFiles()?.forEach { it.delete() }
        }.onFailure { err ->
            Log.w(TAG, "Failed to clear ${dir.name}: ${err.message}")
        }
    }

    fun stripBodies(log: NetworkLog): NetworkLog {
        if (log.requestBody == null && log.responseBody == null) return log
        return log.copy(requestBody = null, responseBody = null)
    }

    private fun writeAtomically(file: File, content: String) {
        val tmp = File(file.parentFile, "${file.name}.tmp")
        tmp.writeText(content)
        if (!tmp.renameTo(file)) {
            file.writeText(content)
            tmp.delete()
        }
    }
}
