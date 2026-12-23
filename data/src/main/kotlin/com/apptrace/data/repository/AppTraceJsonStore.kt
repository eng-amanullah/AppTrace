package com.apptrace.data.repository

import android.util.Log
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Lightweight, crash-safe JSON list persistence helper backed by app-internal storage.
 * Uses atomic temp-file write + rename so a mid-write crash never corrupts cached data.
 */
internal object AppTraceJsonStore {
    private const val TAG = "AppTraceJsonStore"
    val json: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun <T> readList(file: File, serializer: KSerializer<T>): List<T> {
        if (!file.exists()) return emptyList()
        return runCatching {
            val content = file.readText()
            if (content.isBlank()) emptyList()
            else json.decodeFromString(ListSerializer(serializer), content)
        }.onFailure { err ->
            Log.w(TAG, "Failed to read ${file.name}: ${err.message}")
        }.getOrDefault(emptyList())
    }

    @Synchronized
    fun <T> writeList(file: File, serializer: KSerializer<T>, items: List<T>) {
        runCatching {
            file.parentFile?.mkdirs()
            val encoded = json.encodeToString(ListSerializer(serializer), items)
            val tmp = File(file.parentFile, "${file.name}.tmp")
            tmp.writeText(encoded)
            if (!tmp.renameTo(file)) {
                file.writeText(encoded)
                tmp.delete()
            }
        }.onFailure { err ->
            Log.w(TAG, "Failed to write ${file.name}: ${err.message}")
        }
    }
}
