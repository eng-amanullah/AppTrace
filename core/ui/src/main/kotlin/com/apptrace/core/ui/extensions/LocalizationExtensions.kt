package com.apptrace.core.ui.extensions

import androidx.annotation.StringRes
import com.apptrace.core.language.AppTraceLanguage
import com.apptrace.core.ui.R
import com.apptrace.domain.model.AppTraceInterfaceMode
import com.apptrace.domain.model.AppTraceThemeMode
import com.apptrace.domain.model.BubbleSize
import com.apptrace.domain.model.DbStoreType

@StringRes
fun AppTraceLanguage.labelResId(): Int = when (this) {
    AppTraceLanguage.ENGLISH -> R.string.apptrace_language_english
    AppTraceLanguage.BANGLA -> R.string.apptrace_language_bangla
}

@StringRes
fun AppTraceThemeMode.labelResId(): Int = when (this) {
    AppTraceThemeMode.SYSTEM -> R.string.apptrace_theme_system
    AppTraceThemeMode.LIGHT -> R.string.apptrace_theme_light
    AppTraceThemeMode.DARK -> R.string.apptrace_theme_dark
}

@StringRes
fun AppTraceInterfaceMode.labelResId(): Int = when (this) {
    AppTraceInterfaceMode.APPTRACE -> R.string.apptrace_interface_apptrace
    AppTraceInterfaceMode.CHUCKER_CLASSIC -> R.string.apptrace_interface_chucker_classic
}

@StringRes
fun BubbleSize.labelResId(): Int = when (this) {
    BubbleSize.SMALL -> R.string.apptrace_size_small
    BubbleSize.MEDIUM -> R.string.apptrace_size_medium
    BubbleSize.LARGE -> R.string.apptrace_size_large
}

@StringRes
fun DbStoreType.labelResId(): Int = when (this) {
    DbStoreType.SQLITE -> R.string.apptrace_db_type_sqlite
    DbStoreType.ROOM -> R.string.apptrace_db_type_room
    DbStoreType.DRIFT -> R.string.apptrace_db_type_drift
    DbStoreType.SHARED_PREFS -> R.string.apptrace_db_type_shared_prefs
    DbStoreType.DATA_STORE -> R.string.apptrace_db_type_data_store
    DbStoreType.HIVE -> R.string.apptrace_db_type_hive
    DbStoreType.ISAR -> R.string.apptrace_db_type_isar
    DbStoreType.OBJECT_BOX -> R.string.apptrace_db_type_object_box
    DbStoreType.SECURE_STORAGE -> R.string.apptrace_db_type_secure_storage
    DbStoreType.USER_DEFAULTS -> R.string.apptrace_db_type_user_defaults
    DbStoreType.CORE_DATA -> R.string.apptrace_db_type_core_data
    DbStoreType.KEYCHAIN -> R.string.apptrace_db_type_keychain
    DbStoreType.LOCAL_STORAGE -> R.string.apptrace_db_type_local_storage
    DbStoreType.SESSION_STORAGE -> R.string.apptrace_db_type_session_storage
    DbStoreType.INDEXED_DB -> R.string.apptrace_db_type_indexed_db
    DbStoreType.COOKIES -> R.string.apptrace_db_type_cookies
    DbStoreType.CACHE_STORAGE -> R.string.apptrace_db_type_cache_storage
    DbStoreType.CUSTOM -> R.string.apptrace_db_type_custom
}
