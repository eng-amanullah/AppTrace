package com.apptrace.data.repository

import android.util.Log
import com.apptrace.data.security.AppTraceCrypto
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
            val content = AppTraceCrypto.readTextDecrypted(file)
            if (content.isBlank()) emptyList()
            else json.decodeFromString(deserializer = ListSerializer(elementSerializer = serializer), string = content)
        }.onFailure { err ->
            Log.w(TAG, "Failed to read ${file.name}: ${err.message}")
        }.getOrDefault(defaultValue = emptyList())
    }

    @Synchronized
    fun <T> writeList(file: File, serializer: KSerializer<T>, items: List<T>) {
        runCatching {
            file.parentFile?.mkdirs()
            val encoded = json.encodeToString(serializer = ListSerializer(elementSerializer = serializer), value = items)
            AppTraceCrypto.writeTextEncryptedAtomically(file = file, content = encoded)
        }.onFailure { err ->
            Log.w(TAG, "Failed to write ${file.name}: ${err.message}")
        }
    }
}
