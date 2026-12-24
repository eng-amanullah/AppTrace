package com.apptrace

import android.app.Activity
import android.content.Context
import androidx.compose.runtime.Composable
import com.apptrace.core.config.AppTraceConfig
import com.apptrace.domain.model.DbTable
import com.apptrace.domain.model.MockRule
import okhttp3.Interceptor

/**
 * No-op implementation of [AppTrace] for release builds.
 * Pair `debugImplementation(project(":apptrace"))` with
 * `releaseImplementation(project(":apptrace-no-op"))` so zero inspector UI,
 * permissions, crash/ANR hooks, or tracking ship in release APKs.
 */
object AppTrace {
    var config: AppTraceConfig = AppTraceConfig(enabled = false)
        private set

    const val NOTIFICATION_PERMISSION_REQUEST_CODE = 77102

    fun init(
        context: Context,
        config: AppTraceConfig = AppTraceConfig(enabled = false),
        enableCrashHandler: Boolean = false,
        enableAnrWatchdog: Boolean = false,
        enableNotifications: Boolean = false,
    ) {
        this.config = config.copy(enabled = false)
    }

    /** Pass-through OkHttp [Interceptor] that forwards requests untouched. */
    fun okhttpInterceptor(): Interceptor = Interceptor { chain ->
        chain.proceed(chain.request())
    }

    fun logEvent(
        title: String,
        subtitle: String = "",
        meta: String = "Analytics",
        details: String? = null,
    ) = Unit

    fun logCrash(
        throwable: Throwable,
        subtitle: String = "",
        meta: String = "Uncaught Exception",
    ) = Unit

    fun logAnr(
        title: String,
        blockedMs: Long? = null,
        subtitle: String = "",
        stackTrace: String? = null,
    ) = Unit

    fun trackRecomposition(name: String, tag: String = "") = Unit

    fun addMockRule(rule: MockRule) = Unit
    fun toggleMockRule(id: String) = Unit
    fun removeMockRule(id: String) = Unit

    fun registerDbTable(table: DbTable) = Unit
    fun refreshDbTables() = Unit
    fun clearDbTable(name: String) = Unit

    fun pruneExpiredLogs() = Unit

    fun clearAll() = Unit
    fun shutdown(clearData: Boolean = false) = Unit

    fun hasNotificationPermission(context: Context): Boolean = false

    fun requestNotificationPermission(
        activity: Activity,
        requestCode: Int = NOTIFICATION_PERMISSION_REQUEST_CODE,
    ) = Unit

    fun refreshNotification() = Unit

    fun openAsBubble(context: Context, autoExpand: Boolean = true) = Unit

    fun openInspector(context: Context) = Unit

    @Composable
    fun Overlay(
        context: Context,
        title: String = "AppTrace",
        content: @Composable () -> Unit,
    ) {
        content()
    }
}
