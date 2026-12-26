package com.apptrace.domain.repository

import com.apptrace.domain.model.DbTable

/**
 * Abstraction for discovering and snapshotting readable local databases
 * and key-value preference stores.
 */
interface LocalDbScanner {
    fun scanAll(): List<DbTable>
}
