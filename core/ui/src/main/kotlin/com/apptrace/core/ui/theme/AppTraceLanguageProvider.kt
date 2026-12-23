package com.apptrace.core.ui.theme

import android.content.ContextWrapper
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.apptrace.core.language.AppTraceLanguage
import java.util.Locale

/**
 * Provides localized [Resources] and [Configuration] for the selected [AppTraceLanguage]
 * inside AppTrace UI without mutating the host app's locale or breaking Activity context lookups.
 */
@Composable
fun ProvideAppTraceLanguage(
    language: AppTraceLanguage,
    content: @Composable () -> Unit,
) {
    val baseContext = LocalContext.current
    val baseConfiguration = LocalConfiguration.current
    val locale = remember(key1 = language) {
        Locale.forLanguageTag(language.code)
    }
    val localizedConfig = remember(key1 = baseConfiguration, key2 = locale) {
        Configuration(baseConfiguration).apply {
            setLayoutDirection(locale)
            setLocales(LocaleList(locale))
        }
    }
    val localizedResources = remember(key1 = baseContext, key2 = localizedConfig) {
        baseContext.createConfigurationContext(localizedConfig).resources
    }
    val localizedContext = remember(key1 = baseContext, key2 = localizedResources) {
        object : ContextWrapper(baseContext) {
            override fun getResources(): Resources = localizedResources
            override fun getAssets(): AssetManager = localizedResources.assets
        }
    }

    CompositionLocalProvider(
        LocalConfiguration provides localizedConfig,
        LocalContext provides localizedContext,
        content = content,
    )
}
