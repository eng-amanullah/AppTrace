package com.apptrace

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri

/**
 * Automatically initializes [AppTrace] before `Application.onCreate()` runs so
 * crash handling, ANR watching, local DB scanning, notifications, and the
 * launcher shortcut work without requiring manual `AppTrace.init(this)` boilerplate.
 *
 * Host apps that want custom [com.apptrace.core.config.AppTraceConfig] can still
 * call `AppTrace.init(context, config = ...)` in `Application.onCreate()`.
 */
class AppTraceInitProvider : ContentProvider() {

    override fun onCreate(): Boolean {
        val ctx = context ?: return false
        runCatching {
            AppTrace.init(context = ctx)
        }
        return true
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? = null

    override fun getType(uri: Uri): String? = null

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0
}
