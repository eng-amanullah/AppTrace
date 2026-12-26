package com.apptrace.data.scanner

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import com.apptrace.domain.model.DbStoreType
import com.apptrace.domain.model.DbTable
import com.apptrace.domain.repository.LocalDbScanner
import java.io.File

/**
 * Automatically discovers and snapshots readable local **SQLite / Room** databases
 * and **SharedPreferences** XML files without requiring manual table names.
 *
 * Encrypted (e.g., SQLCipher) or unreadable stores are skipped safely.
 */
class AndroidLocalDbScanner(
    context: Context,
    private val maxRowsPerTable: Int = DEFAULT_MAX_ROWS_PER_TABLE,
    private val excludedPrefNames: Set<String> = DEFAULT_EXCLUDED_PREFS,
) : LocalDbScanner {
    private val appContext = context.applicationContext

    override fun scanAll(): List<DbTable> {
        val now = System.currentTimeMillis()
        val sqliteTables = scanSqliteDatabases(now)
        val prefTables = scanSharedPreferences(now)
        return sqliteTables + prefTables
    }

    private fun scanSqliteDatabases(timestampMillis: Long): List<DbTable> {
        val result = mutableListOf<DbTable>()
        val dbNames = runCatching { appContext.databaseList() }.getOrNull() ?: return emptyList()

        for (dbName in dbNames.sorted()) {
            if (isSqliteSidecar(dbName)) continue
            val dbFile = appContext.getDatabasePath(dbName)
            if (!dbFile.exists() || !dbFile.canRead()) continue

            runCatching {
                SQLiteDatabase.openDatabase(
                    dbFile.absolutePath,
                    null,
                    SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS,
                ).use { db ->
                    val allTables = queryTableNames(db)
                    val isRoom = allTables.contains(ROOM_MASTER_TABLE)
                    val storeType = if (isRoom) DbStoreType.ROOM else DbStoreType.SQLITE
                    val shortDbName = dbName.removeSuffix(".db")

                    for (tableName in allTables) {
                        if (tableName in IGNORED_TABLES || tableName.startsWith("sqlite_")) continue
                        val table = readSqliteTable(
                            db = db,
                            displayName = "$shortDbName.$tableName",
                            tableName = tableName,
                            storeType = storeType,
                            timestampMillis = timestampMillis,
                        )
                        if (table != null) result.add(table)
                    }
                }
            }.onFailure { err ->
                Log.w(TAG, "Skipping unreadable database '$dbName': ${err.message}")
            }
        }
        return result
    }

    private fun queryTableNames(db: SQLiteDatabase): List<String> {
        val names = mutableListOf<String>()
        db.rawQuery(
            "SELECT name FROM sqlite_master WHERE type='table' ORDER BY name",
            null,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                names.add(cursor.getString(0))
            }
        }
        return names
    }

    private fun readSqliteTable(
        db: SQLiteDatabase,
        displayName: String,
        tableName: String,
        storeType: DbStoreType,
        timestampMillis: Long,
    ): DbTable? {
        return runCatching {
            val escapedTable = tableName.replace("`", "``")
            db.rawQuery(
                "SELECT * FROM `$escapedTable` LIMIT $maxRowsPerTable",
                null,
            ).use { cursor ->
                val columns = cursor.columnNames.toList()
                val rows = ArrayList<Map<String, String?>>(cursor.count.coerceAtMost(maxRowsPerTable))
                while (cursor.moveToNext()) {
                    val row = LinkedHashMap<String, String?>(columns.size)
                    for (i in columns.indices) {
                        row[columns[i]] = readCursorValue(cursor, i)
                    }
                    rows.add(row)
                }
                DbTable(
                    name = displayName,
                    type = storeType,
                    columns = columns,
                    rows = rows,
                    updatedAtMillis = timestampMillis,
                    sensitive = isSensitiveName(displayName),
                )
            }
        }.onFailure { err ->
            Log.w(TAG, "Skipping unreadable table '$displayName': ${err.message}")
        }.getOrNull()
    }

    private fun readCursorValue(cursor: Cursor, index: Int): String? {
        return when (cursor.getType(index)) {
            Cursor.FIELD_TYPE_NULL -> null
            Cursor.FIELD_TYPE_INTEGER -> cursor.getLong(index).toString()
            Cursor.FIELD_TYPE_FLOAT -> cursor.getDouble(index).toString()
            Cursor.FIELD_TYPE_STRING -> cursor.getString(index)
            Cursor.FIELD_TYPE_BLOB -> "<blob ${cursor.getBlob(index).size} bytes>"
            else -> cursor.getString(index)
        }
    }

    private fun scanSharedPreferences(timestampMillis: Long): List<DbTable> {
        val result = mutableListOf<DbTable>()
        val prefsDir = File(appContext.applicationInfo.dataDir, "shared_prefs")
        val xmlFiles = prefsDir.listFiles { file -> file.isFile && file.extension == "xml" }
            ?.sortedBy { it.name }
            ?: return emptyList()

        for (file in xmlFiles) {
            val prefName = file.nameWithoutExtension
            if (prefName in excludedPrefNames) continue

            runCatching {
                val entries = appContext.getSharedPreferences(prefName, Context.MODE_PRIVATE).all
                if (entries.isEmpty()) return@runCatching
                val rows = entries.entries
                    .sortedBy { it.key }
                    .map { (k, v) ->
                        mapOf(
                            "key" to k,
                            "value" to v?.toString(),
                        )
                    }
                result.add(
                    DbTable(
                        name = "prefs.$prefName",
                        type = DbStoreType.SHARED_PREFS,
                        columns = listOf("key", "value"),
                        rows = rows,
                        updatedAtMillis = timestampMillis,
                        sensitive = isSensitiveName(prefName),
                    ),
                )
            }.onFailure { err ->
                Log.w(TAG, "Skipping unreadable SharedPreferences '$prefName': ${err.message}")
            }
        }
        return result
    }

    private fun isSqliteSidecar(name: String): Boolean =
        name.endsWith("-wal") || name.endsWith("-shm") || name.endsWith("-journal")

    private fun isSensitiveName(name: String): Boolean {
        val lower = name.lowercase()
        return lower.contains(other = "secure") ||
            lower.contains(other = "secret") ||
            lower.contains(other = "token") ||
            lower.contains(other = "auth") ||
            lower.contains(other = "encrypted") ||
            lower.contains(other = "key")
    }

    companion object {
        private const val TAG = "AppTraceDbScanner"
        private const val ROOM_MASTER_TABLE = "room_master_table"
        private const val DEFAULT_MAX_ROWS_PER_TABLE = 100
        private val DEFAULT_EXCLUDED_PREFS = setOf("apptrace_settings")
        private val IGNORED_TABLES = setOf(
            "android_metadata",
            "sqlite_sequence",
            "sqlite_stat1",
            ROOM_MASTER_TABLE,
        )
    }
}
