package com.apptrace.domain.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Kind of local storage backing a [DbTable] snapshot across Android, iOS, and Web. */
@Serializable
enum class DbStoreType {
    SQLITE,
    ROOM,
    DRIFT,
    SHARED_PREFS,
    DATA_STORE,
    HIVE,
    ISAR,
    OBJECT_BOX,
    SECURE_STORAGE,
    USER_DEFAULTS,
    CORE_DATA,
    KEYCHAIN,
    LOCAL_STORAGE,
    SESSION_STORAGE,
    INDEXED_DB,
    COOKIES,
    CACHE_STORAGE,
    CUSTOM,
}

/** Immutable snapshot of a local DB table or key-value store. */
@Serializable
data class DbTable(
    val name: String,
    val type: DbStoreType,
    val columns: List<String> = emptyList(),
    val rows: List<Map<String, String?>> = emptyList(),
    val updatedAtMillis: Long,
    val sensitive: Boolean = false,
) {
    val rowCount: Int get() = rows.size

    val effectiveColumns: List<String>
        get() = columns.ifEmpty {
            rows.flatMap { it.keys }.distinct()
        }

    fun toPrettyJson(): String = prettyJson.encodeToString(this)

    companion object {
        private val prettyJson = Json { prettyPrint = true }
    }
}
